package com.duvarkagidi.canli.desktop

import com.sun.jna.Callback
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import com.duvarkagidi.canli.scene.SceneRenderer
import com.duvarkagidi.canli.scene.SceneState
import org.jetbrains.skiko.SkiaLayer
import org.jetbrains.skiko.SkikoRenderDelegate
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import javax.swing.JFrame
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * macOS'ta her ekran için masaüstü seviyesinde kenarlıksız JFrame açar.
 *
 * Mimari:
 * - start() EDT'den çağrılır; JFrame'leri oluşturur ve visible yapar.
 * - Her JFrame için bir background thread spawn edilir.
 * - Background thread, dispatch_async_f ile NSWindow konfigürasyonunu AppKit main
 *   thread'ine gönderir ve CountDownLatch ile bekler (EDT kilitlenmez).
 * - build.gradle.kts'teki -XstartOnFirstThread sayesinde JVM main() == AppKit main
 *   thread'i; CFRunLoopRun() orada çalışır ve dispatch'leri işler.
 * - ObjC exception JVM'i kapatır; DesktopSettings.markLiveStarting ile crash guard.
 */
object MacLiveWallpaper {

    private val screenWins = mutableListOf<ScreenWin>()
    private val _frameCount = AtomicInteger(0)
    private val winCounter = AtomicInteger(0)

    @Volatile var isRunning = false; private set
    @Volatile var lastLevel = Int.MIN_VALUE; private set
    val frameCount: Int get() = _frameCount.get()
    var lastError: String? = null; private set

    /** true → --live-test modunda ilk kare çizilince stdout'a KARE1 yazar. */
    var logFirstFrame = false

    /** Ekran uykuda veya kilitliyken false; timer bu bayrağı kontrol eder. */
    @Volatile var renderingEnabled = true; private set
    @Volatile private var monitorActive = false
    @Volatile private var monitorGeneration = 0
    private var monitorThread: Thread? = null
    /** Dock yüksekliği — 2 sn'de bir güncellenir, her karede JNI çağrısı yapılmaz. */
    @Volatile var cachedNavBar: Int = 0; private set
    /** false → DesktopBackCache oluşturulmaz (--no-cache karşılaştırma testi için). */
    var enableBackCache = true
    /** SceneRenderer.perfInterval; start() çağrısından önce ayarlanmalı. */
    var perfInterval = 300
    /** true → öndeki uygulamaya göre canlı arka plan duraklatılır; false yapılınca hemen devam eder. */
    @Volatile var pauseWhenActive = true
        set(value) { field = value; if (!value) frontmostPaused = false }
    /** true → başka uygulama öndeyken rendering 1 kare/dk'ya düşürülür. */
    @Volatile var frontmostPaused = false; private set
    /** Son ölçülen öndeki uygulamanın bundle ID'si (frontmostCb tarafından güncellenir). */
    @Volatile var lastFrontmostBundle: String? = null; private set

    private val myPid = ProcessHandle.current().pid()
    @Volatile private var frontmostPending = false
    @Volatile private var frontmostCbAdded = false

    private val frontmostCb: DispatchWorkFn = object : DispatchWorkFn {
        override fun invoke(ctx: Pointer?) {
            try {
                if (!pauseWhenActive) { frontmostPaused = false; return }
                val workspace = msgP(cls("NSWorkspace"), sel("sharedWorkspace"))
                    ?: run { frontmostPaused = false; return }
                val frontApp = msgP(workspace, sel("frontmostApplication"))
                    ?: run { frontmostPaused = false; return }
                val pid = msgI(frontApp, sel("processIdentifier"))
                val bundleNS = msgP(frontApp, sel("bundleIdentifier"))
                val bundle = bundleNS?.let { msgP(it, sel("UTF8String"))?.getString(0, "UTF-8") }
                lastFrontmostBundle = bundle
                frontmostPaused = pid.toLong() != myPid &&
                    bundle != "com.apple.finder" &&
                    !bundle.isNullOrEmpty()
            } catch (_: Exception) {
                frontmostPaused = false
            } finally {
                frontmostPending = false
            }
        }
    }

    /** Skiko render API'si (METAL, OPENGL, vb.); ilk ScreenWin'den okunur. */
    val renderApi: String get() = screenWins.firstOrNull()?.layer?.renderApi?.toString() ?: "N/A"

    fun startMonitor() {
        if (!frontmostCbAdded) { activeCallbacks.add(frontmostCb); frontmostCbAdded = true }
        // Önceki thread varsa durdur (hızlı aç/kapat: yeni nesil = eski thread kendisi çıkar)
        val prevThread = monitorThread
        monitorActive = false
        prevThread?.interrupt()
        val myGen = ++monitorGeneration
        monitorActive = true
        monitorThread = Thread({
            var navBarTs = 0L
            while (monitorActive && monitorGeneration == myGen) {
                val active = isSessionActive() && !isDisplayAsleep()
                // stopMonitor sonrası eski thread renderingEnabled'ı false yapmasın
                if (monitorGeneration == myGen) renderingEnabled = active
                // occlusionState'i AppKit main thread'inde oku; pencere başına tek callback nesnesi
                for (sw in synchronized(screenWins) { screenWins.toList() }) {
                    if (sw.occlusionPending) continue
                    if (synchronized(sw) { sw.nativeWin } == null) continue
                    sw.occlusionPending = true
                    dispatchAsyncF.invokeVoid(arrayOf(mainQueuePtr, null, sw.occlusionCb))
                }
                // Öndeki uygulama kontrolü — döngü başına bir dispatch, callback nesnesi tekrar kullanılır
                if (!frontmostPending && pauseWhenActive) {
                    frontmostPending = true
                    dispatchAsyncF.invokeVoid(arrayOf(mainQueuePtr, null, frontmostCb))
                }
                val now = System.currentTimeMillis()
                if (now - navBarTs >= 2000L) {
                    cachedNavBar = DesktopSettings.wallpaperNavBar()
                    navBarTs = now
                }
                try { Thread.sleep(300) } catch (_: InterruptedException) { break }
            }
        }, "render-monitor").apply { isDaemon = true; start() }
    }

    fun stopMonitor() {
        monitorActive = false
        monitorThread?.interrupt()
        renderingEnabled = true  // program penceresi donuk kalmasın
        frontmostPaused = false  // duraklatma sıfırlansın
        monitorThread = null
    }

    @Volatile private var sessionCacheMs = 0L
    @Volatile private var sessionCached = true

    /** CGSession sözlüğünden bir CFBoolean anahtarı okur; sözlük geçici CFString'i CFRelease eder. */
    private fun cgSessionBool(dict: Pointer, key: String): Boolean? {
        val k = cfStrCreate.invokePointer(arrayOf(null, key, 0)) ?: return null
        return try {
            val v = cfDictGetValue.invokePointer(arrayOf(dict, k)) ?: return null
            cfBoolGet.invokeInt(arrayOf(v)) != 0
        } finally { cfRelease.invokeVoid(arrayOf(k)) }
    }

    /**
     * Ekran kilitliyse veya başka kullanıcı konsoldaysa false döner.
     * CGSessionCopyCurrentDictionary kullanır; null veya anahtar yoksa aktif say.
     * Sonuç 900 ms önbelleğe alınır.
     */
    private fun isSessionActive(): Boolean {
        val now = System.currentTimeMillis()
        if (now - sessionCacheMs < 900L) return sessionCached
        sessionCacheMs = now
        val result = try {
            val dict = cgSessionDict.invokePointer(emptyArray())
            if (dict == null) {
                true
            } else {
                try {
                    val locked = cgSessionBool(dict, "CGSSessionScreenIsLocked") ?: false
                    val onConsole = cgSessionBool(dict, "kCGSSessionOnConsoleKey") ?: true
                    !locked && onConsole
                } finally { cfRelease.invokeVoid(arrayOf(dict)) }
            }
        } catch (_: Exception) { true }
        sessionCached = result
        return result
    }

    private fun isDisplayAsleep(): Boolean = try {
        val mainId = cgMainDisplayID.invokeInt(emptyArray())
        cgDisplayIsAsleep.invokeInt(arrayOf(mainId)) != 0
    } catch (_: Exception) { false }

    // ── Dispatch / JNA (lazy — macOS dışında hiç yüklenmez) ─────────────────

    private const val CG_DESKTOP_WINDOW_LEVEL_KEY = 2  // kCGDesktopWindowLevelKey
    // NSWindowCollectionBehavior: canJoinAllSpaces(1) | stationary(16) | ignoresCycle(64)
    private const val BEHAVIOR = 1L or 16L or 64L

    /** JNA Callback arayüzü — dispatch_async_f'nin work parametresi. */
    interface DispatchWorkFn : Callback { fun invoke(ctx: Pointer?) }

    /** GC'den korumak için aktif callback'leri burada tutuyoruz. */
    private val activeCallbacks: MutableList<DispatchWorkFn> =
        Collections.synchronizedList(mutableListOf())

    private val sysLib by lazy { NativeLibrary.getInstance("System") }
    private val cgLib  by lazy { NativeLibrary.getInstance("CoreGraphics") }
    private val cfLib  by lazy { NativeLibrary.getInstance("CoreFoundation") }
    private val objcLib by lazy { NativeLibrary.getInstance("objc") }

    // _dispatch_main_q: AppKit main thread'in GCD kuyruğu (struct; getGlobalVariableAddress = adres = kuyruk ptr)
    private val mainQueuePtr: Pointer by lazy { sysLib.getGlobalVariableAddress("_dispatch_main_q") }
    private val dispatchAsyncF by lazy { sysLib.getFunction("dispatch_async_f") }
    private val cgLevelForKey     by lazy { cgLib.getFunction("CGWindowLevelForKey") }
    private val cgMainDisplayID   by lazy { cgLib.getFunction("CGMainDisplayID") }
    private val cgDisplayIsAsleep by lazy { cgLib.getFunction("CGDisplayIsAsleep") }
    private val cgSessionDict     by lazy { cgLib.getFunction("CGSessionCopyCurrentDictionary") }
    private val cfDictGetValue    by lazy { cfLib.getFunction("CFDictionaryGetValue") }
    private val cfStrCreate       by lazy { cfLib.getFunction("CFStringCreateWithCString") }
    private val cfBoolGet         by lazy { cfLib.getFunction("CFBooleanGetValue") }
    private val cfRelease         by lazy { cfLib.getFunction("CFRelease") }
    private val objcSend         by lazy { objcLib.getFunction("objc_msgSend") }
    private val objcGetCls     by lazy { objcLib.getFunction("objc_getClass") }
    private val selReg         by lazy { objcLib.getFunction("sel_registerName") }

    private fun cls(n: String): Pointer? = objcGetCls.invokePointer(arrayOf(n))
    private fun sel(n: String): Pointer? = selReg.invokePointer(arrayOf(n))
    private fun msgP(r: Pointer?, s: Pointer?): Pointer? = objcSend.invokePointer(arrayOf(r, s))
    private fun msgP(r: Pointer?, s: Pointer?, a: Long): Pointer? = objcSend.invokePointer(arrayOf(r, s, a))
    private fun msgL(r: Pointer?, s: Pointer?): Long = objcSend.invokeLong(arrayOf(r, s))
    private fun msgI(r: Pointer?, s: Pointer?): Int = objcSend.invokeInt(arrayOf(r, s))
    private fun msgIP(r: Pointer?, s: Pointer?, a: Pointer?): Int = objcSend.invokeInt(arrayOf(r, s, a))
    private fun msgVL(r: Pointer?, s: Pointer?, a: Long) = objcSend.invokeVoid(arrayOf(r, s, a))
    private fun msgVI(r: Pointer?, s: Pointer?, a: Int)  = objcSend.invokeVoid(arrayOf(r, s, a))

    // ── Genel API ────────────────────────────────────────────────────────────

    /** EDT'den çağrılmalı. start()'tan sonra NSWindow config async tamamlanır. */
    fun start(state: SceneState, fps: Int): Boolean {
        require(SwingUtilities.isEventDispatchThread()) { "start() EDT'den çağrılmalı" }
        if (!isMac) { lastError = "macOS değil"; return false }
        stop()
        lastError = null
        _frameCount.set(0)
        lastLevel = Int.MIN_VALUE

        val screens = GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices
        for ((i, dev) in screens.withIndex()) {
            val sw = ScreenWin(i, dev.defaultConfiguration.bounds, state, fps)
            try { sw.create() } catch (e: Exception) {
                lastError = "Ekran $i kurulamadı: ${e.message}"; stop(); return false
            }
            screenWins.add(sw)
        }
        isRunning = screenWins.isNotEmpty()
        if (!isRunning) lastError = "Ekran bulunamadı"
        return isRunning
    }

    /** Açık canlı arka plan pencerelerinin FPS'ini yeniden açmadan günceller (EDT'den çağrılmalı). */
    fun setFps(fps: Int) {
        val delay = 1000 / fps.coerceIn(5, 60)
        synchronized(screenWins) { screenWins.toList() }.forEach { sw ->
            sw.timer.delay = delay
            sw.timer.initialDelay = delay
        }
    }

    fun stop() {
        val copy = synchronized(screenWins) { screenWins.toList().also { screenWins.clear() } }
        val doDispose = { copy.forEach { it.dispose() }; isRunning = false }
        if (SwingUtilities.isEventDispatchThread()) doDispose()
        else SwingUtilities.invokeLater(doDispose)
    }

    // ── dispatch_async_f → AppKit main thread ───────────────────────────────

    /**
     * block'u AppKit main thread'de çalıştırır.
     * BACKGROUND thread'den çağrılmalı (EDT değil!).
     * -XstartOnFirstThread + CFRunLoopRun() sayesinde dispatch işlenir.
     */
    private fun runOnMainThread(block: () -> Unit) {
        check(!SwingUtilities.isEventDispatchThread()) { "runOnMainThread EDT'den çağrılamaz" }
        val latch = CountDownLatch(1)
        val err = java.util.concurrent.atomic.AtomicReference<Throwable?>(null)

        val cb = object : DispatchWorkFn {
            override fun invoke(ctx: Pointer?) {
                try { block() }
                catch (t: Throwable) { err.set(t) }
                finally { activeCallbacks.remove(this); latch.countDown() }
            }
        }
        activeCallbacks.add(cb)                                   // GC koruması
        dispatchAsyncF.invokeVoid(arrayOf(mainQueuePtr, null, cb))

        if (!latch.await(10, TimeUnit.SECONDS)) {
            activeCallbacks.remove(cb)
            throw RuntimeException("AppKit main thread 10s içinde yanıt vermedi — CFRunLoopRun çalışıyor mu?")
        }
        err.get()?.let { throw RuntimeException("AppKit main thread'de hata: ${it.message}", it) }
    }

    // ── NSWindow konfigürasyonu ──────────────────────────────────────────────

    private fun applyNSWindowConfig(title: String): Pointer {
        val isMain = msgI(cls("NSThread"), sel("isMainThread"))
        println("[MacLiveWallpaper] applyNSWindowConfig isMainThread=$isMain title='$title'")

        val desktopLevel = cgLevelForKey.invokeInt(arrayOf(CG_DESKTOP_WINDOW_LEVEL_KEY))
        val nsApp = msgP(cls("NSApplication"), sel("sharedApplication"))
            ?: error("NSApplication.sharedApplication döndürmedi")
        val winArray = msgP(nsApp, sel("windows"))
            ?: error("NSApp.windows döndürmedi")
        val count = msgL(winArray, sel("count"))

        for (i in 0 until count) {
            val win = msgP(winArray, sel("objectAtIndex:"), i) ?: continue
            val titleNS = msgP(win, sel("title")) ?: continue
            val utf8 = msgP(titleNS, sel("UTF8String")) ?: continue
            if (utf8.getString(0, "UTF-8") != title) continue

            msgP(win, sel("retain"))  // ownership; dispose() release gönderir
            msgVL(win, sel("setLevel:"), desktopLevel.toLong())
            msgVI(win, sel("setIgnoresMouseEvents:"), 1)   // YES=1
            msgVL(win, sel("setCollectionBehavior:"), BEHAVIOR)

            val readLevel = msgI(win, sel("level"))
            lastLevel = readLevel
            println("[MacLiveWallpaper] '$title' seviye=$readLevel (hedef=$desktopLevel) behavior=$BEHAVIOR")
            return win
        }
        error("NSWindow '$title' bulunamadı ($count pencere tarandı)")
    }

    // ── Ekran penceresi ──────────────────────────────────────────────────────

    private class ScreenWin(
        val index: Int,
        val bounds: Rectangle,
        val state: SceneState,
        fps: Int
    ) {
        val title = "CanliManzara-LiveWallpaper-$index-${winCounter.getAndIncrement()}"
        val frame = JFrame(title)
        val layer = SkiaLayer()
        val renderer = SceneRenderer(state).also { it.perfInterval = perfInterval }
        private var lastW = 0; private var lastH = 0
        /** İlk 60 kare çizilmeden frontmostPaused devreye girmesin. Boyut değişince sıfırlanır. */
        @Volatile private var warmupFrames = 0
        /** Animasyon saati (ms): her karede en fazla 100ms ilerler; duraklatmada sıçramayı önler. */
        private var animMs = 0L
        private var lastNanoTime = 0L
        /** applyNSWindowConfig tamamlanınca set edilir; monitor thread synchronized blok içinde okur. */
        @Volatile var nativeWin: Pointer? = null
        /** dispose() çağrıldıktan sonra true; config thread ve occlusionCb bunu kontrol eder. */
        @Volatile var disposed = false
        /** monitor thread tarafından güncellenir; true = tamamen örtülü → çizme. */
        @Volatile var isOccluded = false
        /** occlusionState dispatch'i bekleniyorken true; tekrar dispatch'i önler. */
        @Volatile var occlusionPending = false

        /** Pencere başına tek occlusionState callback'i — her turda yeniden oluşturulmaz. */
        val occlusionCb: DispatchWorkFn = object : DispatchWorkFn {
            override fun invoke(ctx: Pointer?) {
                try {
                    val w = synchronized(this@ScreenWin) { nativeWin }
                    if (w != null) isOccluded = (msgL(w, sel("occlusionState")) and 2L) == 0L
                } catch (_: Exception) {
                } finally {
                    occlusionPending = false
                    // dispose sonra başka dispatch gelmez; GC koruması artık gerekmez
                    if (synchronized(this@ScreenWin) { disposed }) activeCallbacks.remove(this)
                }
            }
        }

        val timer = Timer(1000 / fps.coerceIn(5, 60)) {
            if (!renderingEnabled || isOccluded) return@Timer
            if (frontmostPaused && warmupFrames >= 60) return@Timer
            layer.needRender()
        }

        /** Duraklatmada son kare ekranda kalsın diye dakikada bir kare çizer. */
        val keepaliveTimer = Timer(60_000) {
            if (!renderingEnabled || isOccluded) return@Timer
            if (frontmostPaused) layer.needRender()
        }

        fun create() {
            val skyBg = java.awt.Color(8, 15, 32)   // ilk kareye kadar gri görünmesin
            frame.background = skyBg
            frame.contentPane.background = skyBg
            layer.background = skyBg
            frame.isUndecorated = true
            frame.focusableWindowState = false
            frame.defaultCloseOperation = JFrame.DO_NOTHING_ON_CLOSE

            renderer.backCache = if (enableBackCache) DesktopBackCache() else null
            renderer.frontCache = if (enableBackCache) DesktopBackCache() else null
            layer.renderDelegate = SkikoRenderDelegate { canvas, w, h, nanoTime ->
                if (w != lastW || h != lastH) {
                    lastW = w; lastH = h; renderer.setSize(w, h)
                    warmupFrames = 0  // boyut değişince warmup yeniden başlar
                    lastNanoTime = 0L
                }
                state.navBarHeightPx = cachedNavBar  // monitor thread 2 sn'de bir günceller
                val deltaNs = if (lastNanoTime > 0L) (nanoTime - lastNanoTime).coerceAtMost(100_000_000L) else 0L
                animMs += deltaNs / 1_000_000L
                lastNanoTime = nanoTime
                renderer.draw(android.graphics.Canvas(canvas), animMs)
                val fc = _frameCount.incrementAndGet()
                if (fc == 1 && logFirstFrame) println("[live-test] KARE1")
                if (warmupFrames < 60) warmupFrames++
            }
            layer.preferredSize = Dimension(bounds.width, bounds.height)
            frame.contentPane.add(layer)
            frame.pack()
            frame.setLocation(bounds.x, bounds.y)
            frame.isVisible = true

            // NSWindow konfigürasyonu: background thread → dispatch → AppKit main thread
            Thread({
                val ref = AtomicReference<Pointer?>(null)
                try {
                    runOnMainThread { ref.set(applyNSWindowConfig(title)) }
                } catch (e: Exception) {
                    lastError = "NSWindow config başarısız (ekran $index): ${e.message}"
                    println("[MacLiveWallpaper] HATA: ${e.message}")
                    return@Thread
                }
                val win = ref.get()
                val shouldRelease = synchronized(this) {
                    if (disposed) true else { nativeWin = win; false }
                }
                if (shouldRelease && win != null) {
                    // dispose config'den önce bitti: retain'i geri ver, hata değil
                    val cb = object : DispatchWorkFn {
                        override fun invoke(ctx: Pointer?) {
                            try { msgP(win, sel("release")) } catch (_: Exception) {}
                            finally { activeCallbacks.remove(this) }
                        }
                    }
                    activeCallbacks.add(cb)
                    dispatchAsyncF.invokeVoid(arrayOf(mainQueuePtr, null, cb))
                }
            }, "nswin-cfg-$index").apply { isDaemon = true }.start()

            activeCallbacks.add(occlusionCb)
            timer.start()
            keepaliveTimer.start()
        }

        fun dispose() {
            timer.stop()
            keepaliveTimer.stop()
            val winToRelease = synchronized(this) {
                disposed = true
                val w = nativeWin
                nativeWin = null
                w
            }
            if (winToRelease != null) {
                // retain'i geri ver; EDT'yi bekleme
                val cb = object : DispatchWorkFn {
                    override fun invoke(ctx: Pointer?) {
                        try { msgP(winToRelease, sel("release")) } catch (_: Exception) {}
                        finally { activeCallbacks.remove(this) }
                    }
                }
                activeCallbacks.add(cb)
                dispatchAsyncF.invokeVoid(arrayOf(mainQueuePtr, null, cb))
            }
            // Bekleyen dispatch yoksa occlusionCb'yi hemen çıkar; varsa callback kendi çıkarır
            if (!occlusionPending) activeCallbacks.remove(occlusionCb)
            frame.isVisible = false
            frame.dispose()
        }
    }
}
