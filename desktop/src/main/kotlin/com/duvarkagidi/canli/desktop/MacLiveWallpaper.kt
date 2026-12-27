package com.duvarkagidi.canli.desktop

import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import com.duvarkagidi.canli.scene.SceneRenderer
import com.duvarkagidi.canli.scene.SceneState
import org.jetbrains.skiko.SkiaLayer
import org.jetbrains.skiko.SkikoRenderDelegate
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.util.concurrent.atomic.AtomicInteger
import javax.swing.JFrame
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * macOS'ta her ekran için masaüstü seviyesinde kenarlıksız JFrame açar.
 * JNA ile NSWindow seviyesi CGWindowLevelForKey(kCGDesktopWindowLevelKey) yapılır;
 * ignoresMouseEvents ve collectionBehavior da ayarlanır.
 *
 * start() / stop() EDT'den çağrılmalıdır.
 * NSWindow çağrıları da EDT'den yapılır; macOS+AWT'de EDT == AppKit main thread.
 */
object MacLiveWallpaper {

    private val screenWins = mutableListOf<ScreenWin>()
    private val _frameCount = AtomicInteger(0)

    @Volatile var isRunning = false; private set
    @Volatile var lastLevel = Int.MIN_VALUE; private set
    val frameCount: Int get() = _frameCount.get()
    var lastError: String? = null; private set

    // ── JNA (lazy — macOS dışında hiç yüklenmez) ────────────────────────────

    private const val CG_DESKTOP_WINDOW_LEVEL_KEY = 2   // kCGDesktopWindowLevelKey
    private const val BEHAVIOR = 1L or 16L or 64L       // canJoinAllSpaces | stationary | ignoresCycle

    private val objcSend by lazy { NativeLibrary.getInstance("objc").getFunction("objc_msgSend") }
    private val objcGetCls by lazy { NativeLibrary.getInstance("objc").getFunction("objc_getClass") }
    private val selReg by lazy { NativeLibrary.getInstance("objc").getFunction("sel_registerName") }
    private val cgLevelForKey by lazy { NativeLibrary.getInstance("CoreGraphics").getFunction("CGWindowLevelForKey") }

    private fun cls(name: String): Pointer? = objcGetCls.invokePointer(arrayOf(name))
    private fun sel(name: String): Pointer? = selReg.invokePointer(arrayOf(name))
    private fun msgP(r: Pointer?, s: Pointer?): Pointer? = objcSend.invokePointer(arrayOf(r, s))
    private fun msgP(r: Pointer?, s: Pointer?, a: Long): Pointer? = objcSend.invokePointer(arrayOf(r, s, a))
    private fun msgL(r: Pointer?, s: Pointer?): Long = objcSend.invokeLong(arrayOf(r, s))
    private fun msgI(r: Pointer?, s: Pointer?): Int = objcSend.invokeInt(arrayOf(r, s))
    private fun msgVL(r: Pointer?, s: Pointer?, a: Long) = objcSend.invokeVoid(arrayOf(r, s, a))
    private fun msgVI(r: Pointer?, s: Pointer?, a: Int) = objcSend.invokeVoid(arrayOf(r, s, a))

    // ── Genel API ────────────────────────────────────────────────────────────

    /** EDT'den çağrılmalı. Başarılıysa true; hata varsa lastError dolar. */
    fun start(state: SceneState, fps: Int): Boolean {
        require(SwingUtilities.isEventDispatchThread()) { "start() EDT'den çağrılmalı" }
        if (!isMac) { lastError = "macOS değil"; return false }
        stop()
        lastError = null
        _frameCount.set(0)

        val screens = GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices
        for ((i, dev) in screens.withIndex()) {
            val sw = ScreenWin(i, dev.defaultConfiguration.bounds, state, fps)
            try {
                sw.create()
            } catch (e: Exception) {
                lastError = "Ekran $i kurulamadı: ${e.message}"
                stop()
                return false
            }
            screenWins.add(sw)
        }
        isRunning = screenWins.isNotEmpty()
        if (!isRunning) lastError = "Ekran bulunamadı"
        return isRunning
    }

    /** Herhangi bir thread'den çağrılabilir. */
    fun stop() {
        val copy = synchronized(screenWins) { screenWins.toList().also { screenWins.clear() } }
        val doDispose = { copy.forEach { it.dispose() }; isRunning = false }
        if (SwingUtilities.isEventDispatchThread()) doDispose()
        else SwingUtilities.invokeLater(doDispose)
    }

    // ── NSWindow konfigürasyonu ──────────────────────────────────────────────

    /**
     * NSApp.windows içinden [title] başlıklı pencereyi bulur, seviye + davranış ayarlar.
     * EDT'de çağrılmalı (macOS'ta EDT = AppKit main thread).
     */
    private fun applyNSWindowConfig(title: String) {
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
            msgVI(win, sel("setIgnoresMouseEvents:"), 1)   // YES = 1
            msgVL(win, sel("setCollectionBehavior:"), BEHAVIOR)

            val readLevel = msgI(win, sel("level"))
            lastLevel = readLevel
            println("[MacLiveWallpaper] '$title' seviye=$readLevel (hedef=$desktopLevel) collectionBehavior=$BEHAVIOR")
            return
        }
        error("NSWindow '$title' bulunamadı (${count} pencere tarandı)")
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
        val renderer = SceneRenderer(state)
        private var lastW = 0; private var lastH = 0
        val timer = Timer(1000 / fps.coerceIn(5, 60)) { layer.needRender() }

        fun create() {
            frame.isUndecorated = true
            frame.focusableWindowState = false
            frame.defaultCloseOperation = JFrame.DO_NOTHING_ON_CLOSE

            layer.renderDelegate = SkikoRenderDelegate { canvas, w, h, nanoTime ->
                if (w != lastW || h != lastH) { lastW = w; lastH = h; renderer.setSize(w, h) }
                renderer.draw(android.graphics.Canvas(canvas), nanoTime / 1_000_000L)
                _frameCount.incrementAndGet()
            }
            layer.preferredSize = Dimension(bounds.width, bounds.height)
            frame.contentPane.add(layer)
            frame.pack()
            frame.setLocation(bounds.x, bounds.y)
            frame.isVisible = true

            // Native peer hazır olduktan sonra NSWindow konfigürasyonu (EDT'de)
            SwingUtilities.invokeLater { applyNSWindowConfig(title) }
            timer.start()
        }

        fun dispose() {
            timer.stop()
            frame.isVisible = false
            frame.dispose()
        }
    }
}
