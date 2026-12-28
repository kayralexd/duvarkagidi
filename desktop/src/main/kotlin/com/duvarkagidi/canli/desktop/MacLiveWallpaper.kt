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

    @Volatile var isRunning = false; private set
    @Volatile var lastLevel = Int.MIN_VALUE; private set
    val frameCount: Int get() = _frameCount.get()
    var lastError: String? = null; private set

    /** Ekran uykuda veya kilitliyken false; timer bu bayrağı kontrol eder. */
    @Volatile var renderingEnabled = true; private set
    @Volatile private var monitorActive = false
    /** Dock yüksekliği — 2 sn'de bir güncellenir, her karede JNI çağrısı yapılmaz. */
    @Volatile var cachedNavBar: Int = 0; private set
    /** false → DesktopBackCache oluşturulmaz (--no-cache karşılaştırma testi için). */
    var enableBackCache = true
    /** SceneRenderer.perfInterval; start() çağrısından önce ayarlanmalı. */
    var perfInterval = 300

    fun startMonitor() {
        if (monitorActive) return
        monitorActive = true
        Thread({
            var navBarTs = 0L
            while (monitorActive) {
                renderingEnabled = isSessionActive() && !isDisplayAsleep()
                // Her ekranın NSWindow görünürlüğünü güncelle
                for (sw in synchronized(screenWins) { screenWins.toList() }) {
                    val win = sw.nativeWin ?: continue
                    sw.isOccluded = try {
                        // NSWindowOcclusionStateVisible = 1 << 1 = 2; sıfırsa tam kapalı
                        (msgL(win, sel("occlusionState")) and 2L) == 0L
                    } catch (_: Exception) { false }
                }
                // wallpaperNavBar() system call pahalı; 2 sn'de bir yenile
                val now = System.currentTimeMillis()
                if (now - navBarTs >= 2000L) {
                    cachedNavBar = DesktopSettings.wallpaperNavBar()
                    navBarTs = now
                }
                Thread.sleep(100)
            }
        }, "render-monitor").apply { isDaemon = true }.start()
    }

    fun stopMonitor() { monitorActive = false }

    private fun isSessionActive(): Boolean = try {
        val ws = msgP(cls("NSWorkspace"), sel("sharedWorkspace")) ?: return true
        val selActive = sel("isSessionActive") ?: return true
        // CI/VM ortamında NSWorkspace bu selektörü desteklemeyebilir; desteklemiyorsa aktif say
        if (msgIP(ws, sel("respondsToSelector:"), selActive) == 0) return true
        msgI(ws, selActive) != 0
    } catch (_: Exception) { true }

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
    private val objcLib by lazy { NativeLibrary.getInstance("objc") }

    // _dispatch_main_q: AppKit main thread'in GCD kuyruğu (struct; getGlobalVariableAddress = adres = kuyruk ptr)
    private val mainQueuePtr: Pointer by lazy { sysLib.getGlobalVariableAddress("_dispatch_main_q") }
    private val dispatchAsyncF by lazy { sysLib.getFunction("dispatch_async_f") }
    private val cgLevelForKey    by lazy { cgLib.getFunction("CGWindowLevelForKey") }
    private val cgMainDisplayID  by lazy { cgLib.getFunction("CGMainDisplayID") }
    private val cgDisplayIsAsleep by lazy { cgLib.getFunction("CGDisplayIsAsleep") }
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
        val title = "CanliManzara-LiveWallpaper-$index"
        val frame = JFrame(title)
        val layer = SkiaLayer()
        val renderer = SceneRenderer(state).also { it.perfInterval = perfInterval }
        private var lastW = 0; private var lastH = 0
        /** applyNSWindowConfig tamamlanınca set edilir; monitor thread okur. */
        @Volatile var nativeWin: Pointer? = null
        /** monitor thread tarafından güncellenir; true = tamamen örtülü → çizme. */
        @Volatile var isOccluded = false

        val timer = Timer(1000 / fps.coerceIn(5, 60)) {
            if (!renderingEnabled || isOccluded) return@Timer
            layer.needRender()
        }

        fun create() {
            frame.isUndecorated = true
            frame.focusableWindowState = false
            frame.defaultCloseOperation = JFrame.DO_NOTHING_ON_CLOSE

            renderer.backCache = if (enableBackCache) DesktopBackCache() else null
            layer.renderDelegate = SkikoRenderDelegate { canvas, w, h, nanoTime ->
                if (w != lastW || h != lastH) { lastW = w; lastH = h; renderer.setSize(w, h) }
                state.navBarHeightPx = cachedNavBar  // monitor thread 2 sn'de bir günceller
                renderer.draw(android.graphics.Canvas(canvas), nanoTime / 1_000_000L)
                _frameCount.incrementAndGet()
            }
            layer.preferredSize = Dimension(bounds.width, bounds.height)
            frame.contentPane.add(layer)
            frame.pack()
            frame.setLocation(bounds.x, bounds.y)
            frame.isVisible = true

            // NSWindow konfigürasyonu: background thread → dispatch → AppKit main thread
            Thread({
                try {
                    val ref = AtomicReference<Pointer?>(null)
                    runOnMainThread { ref.set(applyNSWindowConfig(title)) }
                    nativeWin = ref.get()
                } catch (e: Exception) {
                    lastError = "NSWindow config başarısız (ekran $index): ${e.message}"
                    println("[MacLiveWallpaper] HATA: ${e.message}")
                }
            }, "nswin-cfg-$index").apply { isDaemon = true }.start()

            timer.start()
        }

        fun dispose() {
            timer.stop()
            frame.isVisible = false
            frame.dispose()
        }
    }
}
