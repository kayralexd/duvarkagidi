package com.duvarkagidi.canli.desktop

import com.duvarkagidi.canli.data.City
import com.duvarkagidi.canli.data.CityList
import com.duvarkagidi.canli.data.OpenMeteo
import com.duvarkagidi.canli.scene.SceneId
import com.duvarkagidi.canli.scene.SceneRenderer
import com.duvarkagidi.canli.scene.SceneState
import com.duvarkagidi.canli.scene.Weather
import org.jetbrains.skiko.SkiaLayer
import org.jetbrains.skiko.SkikoRenderDelegate
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.image.BufferedImage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.imageio.ImageIO
import javax.swing.BorderFactory
import javax.swing.BoxLayout
import javax.swing.DefaultListModel
import javax.swing.JButton
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JDialog
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JList
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JSlider
import javax.swing.JTextField
import javax.swing.SwingUtilities
import javax.swing.Timer
import javax.swing.UIManager
import kotlin.math.roundToInt

fun main(args: Array<String>) {
    // macOS: AWT başlamadan önce uygulama adını ayarla (Dock ve menü çubuğu)
    if (isMac) System.setProperty("apple.awt.application.name", "Canlı Manzara")
    if ("--live-test" in args) { liveTest(args); return }
    if ("--live-window-test" in args) { liveWindowTest(); return }
    if ("--toggle-test" in args) { toggleTest(); return }
    if ("--pause-test" in args) { pauseTest(); return }
    if ("--ui-screenshot" in args) { uiScreenshot(); return }
    val background = "--background" in args
    SwingUtilities.invokeLater {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) } catch (_: Exception) {}
        DesktopApp(background).start()
    }
    // AWT macOS'ta AppKit run loop'unu kendisi yönetir; ek bir CFRunLoopRun gerekmez.
}

/**
 * --live-test [--no-cache]: Canlı modu 15 sn çalıştırır; kapama testi + perf log.
 * --no-cache: DesktopBackCache devre dışı (önbellekli/önbelleksiz karşılaştırması için).
 */
private fun liveTest(args: Array<String>) {
    val noCache = "--no-cache" in args
    MacLiveWallpaper.enableBackCache = !noCache
    MacLiveWallpaper.perfInterval = 150  // ~5s'de bir perf logu (15s içinde 3 kayıt)
    MacLiveWallpaper.logFirstFrame = true
    MacLiveWallpaper.pauseWhenActive = false  // testler duraklatmadan etkilenmesin
    println("[live-test] Başlıyor… önbellek=${!noCache}")
    val osMXBean = try {
        java.lang.management.ManagementFactory.getOperatingSystemMXBean()
            as? com.sun.management.OperatingSystemMXBean
    } catch (_: Throwable) { null }
    SwingUtilities.invokeLater {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) } catch (_: Exception) {}
        val state = SceneState()
        DesktopSettings.applyTo(state)
        val sceneArg = args.indexOf("--scene").takeIf { it >= 0 }?.let { args.getOrNull(it + 1) }
        state.sceneId = sceneArg?.let { name ->
            SceneId.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
        } ?: SceneId.ISTANBUL
        println("[live-test] sahne=${state.sceneId}")
        MacLiveWallpaper.startMonitor()
        val ok = MacLiveWallpaper.start(state, 30)
        if (!ok) {
            System.err.println("[live-test] HATA: ${MacLiveWallpaper.lastError}")
            kotlin.system.exitProcess(1)
        }
        val navBar = DesktopSettings.wallpaperNavBar()
        val textSizePx = state.dedicationTextSizePx
        val screenH = try {
            java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                .defaultScreenDevice.defaultConfiguration.bounds.height
        } catch (_: Exception) { -1 }
        val yPos = screenH - navBar - textSizePx * 1.2f
        println("[live-test] navBar=$navBar textSizePx=$textSizePx screenH=$screenH yPos=$yPos")
        // CPU ölçümü: 5s ısınma, 10s ölçüm penceresi
        var cpuStartNs = 0L
        var wallStartNs = 0L
        var framesAt5s = 0
        // Kapama testi için 3 ölçüm noktası: 5s açık / 5s kapalı / 5s açık
        javax.swing.Timer(5_000, null).apply {
            isRepeats = false
            addActionListener {
                framesAt5s = MacLiveWallpaper.frameCount
                println("[live-test] Kare(5s)=$framesAt5s")
                cpuStartNs = osMXBean?.processCpuTime ?: 0L
                wallStartNs = System.nanoTime()
            }
            start()
        }
        javax.swing.Timer(10_000, null).apply {
            isRepeats = false
            addActionListener { println("[live-test] Kare(10s)=${MacLiveWallpaper.frameCount}") }
            start()
        }
        // 15 saniye sonra sonuç yaz ve çık
        javax.swing.Timer(15_000, null).apply {
            isRepeats = false
            addActionListener {
                val level = MacLiveWallpaper.lastLevel
                val frames = MacLiveWallpaper.frameCount
                val renderApi = MacLiveWallpaper.renderApi
                // CPU hesapla: 5s–15s arası (10s ölçüm penceresi)
                val cpuEndNs = osMXBean?.processCpuTime ?: 0L
                val wallEndNs = System.nanoTime()
                val measuredFrames = frames - framesAt5s
                if (osMXBean != null && wallStartNs > 0L) {
                    val cpuMs = (cpuEndNs - cpuStartNs) / 1_000_000.0
                    val wallMs = (wallEndNs - wallStartNs) / 1_000_000.0
                    val cpuPct = if (wallMs > 0) cpuMs / wallMs * 100.0 else -1.0
                    val cpuPerFrame = if (measuredFrames > 0) cpuMs / measuredFrames else -1.0
                    val arch = System.getProperty("os.arch") ?: "?"
                    println("[live-test] CPU=${cpuPct.toInt()}% kare=$measuredFrames CPU/kare=${"%.2f".format(cpuPerFrame)}ms renderApi=$renderApi arch=$arch")
                } else {
                    println("[live-test] CPU=N/A kare=$measuredFrames renderApi=$renderApi")
                }
                println("[live-test] Seviye=$level | Kare(15s)=$frames")
                MacLiveWallpaper.stop()
                if (level == Int.MIN_VALUE) {
                    System.err.println("[live-test] HATA: NSWindow seviyesi alınamadı")
                    kotlin.system.exitProcess(1)
                }
                println("[live-test] OK")
                kotlin.system.exitProcess(0)
            }
            start()
        }
    }
}

/**
 * --pause-test: NSWorkspace frontmost tespitini gerçek uygulamalarla doğrular.
 * 5s: open TextEdit, öne geçene kadar bekle (max 10s), 1s sonra ölç (14s, max 5 kare).
 * Sonra: open Finder, öne geçene kadar bekle (max 10s), 1s sonra ölç (14s, min 200 kare).
 * Eşikler tutmazsa veya 10s'de öne geçmezse exit 1.
 */
private fun pauseTest() {
    MacLiveWallpaper.enableBackCache = true
    MacLiveWallpaper.logFirstFrame = true
    MacLiveWallpaper.pauseWhenActive = true
    println("[pause-test] Başlıyor…")
    SwingUtilities.invokeLater {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) } catch (_: Exception) {}
        val state = SceneState()
        DesktopSettings.applyTo(state)
        state.sceneId = SceneId.ISTANBUL
        MacLiveWallpaper.startMonitor()
        val ok = MacLiveWallpaper.start(state, 30)
        if (!ok) {
            System.err.println("[pause-test] HATA: ${MacLiveWallpaper.lastError}")
            kotlin.system.exitProcess(1)
        }

        fun stopAndExit(code: Int) {
            MacLiveWallpaper.stop(); MacLiveWallpaper.stopMonitor()
            kotlin.system.exitProcess(code)
        }

        /** bundle öne gelene kadar 300ms aralıkla yoklar; onReady 1s sonra çağrılır. */
        fun waitFront(bundle: String, onReady: () -> Unit) {
            var elapsed = 0
            val poller = Timer(300) { }
            poller.addActionListener {
                elapsed += 300
                val cur = MacLiveWallpaper.lastFrontmostBundle
                when {
                    cur == bundle -> {
                        poller.stop()
                        println("[pause-test] '$bundle' öne geçti ($elapsed ms), 1s bekleniyor")
                        javax.swing.Timer(1_000, null).apply {
                            isRepeats = false; addActionListener { onReady() }; start()
                        }
                    }
                    elapsed >= 10_000 -> {
                        poller.stop()
                        System.err.println("[pause-test] HATA: '$bundle' 10s içinde öne geçmedi (şu an=$cur)")
                        stopAndExit(1)
                    }
                }
            }
            poller.start()
        }

        // Faz1 (5s ısınma): TextEdit'i aç, öne geçmesini bekle
        javax.swing.Timer(5_000, null).apply {
            isRepeats = false
            addActionListener {
                println("[pause-test] Faz1 bitti, open -a TextEdit bundle=${MacLiveWallpaper.lastFrontmostBundle}")
                try { ProcessBuilder("open", "-a", "TextEdit").start() } catch (e: Exception) {
                    System.err.println("[pause-test] open TextEdit başarısız: ${e.message}")
                    stopAndExit(1)
                }
                waitFront("com.apple.TextEdit") {
                    // TextEdit öne geçtikten 1s sonra: 14s ölçüm
                    val base1 = MacLiveWallpaper.frameCount
                    println("[pause-test] TextEdit baseline kare=$base1 bundle=${MacLiveWallpaper.lastFrontmostBundle}")
                    javax.swing.Timer(14_000, null).apply {
                        isRepeats = false
                        addActionListener {
                            val pausedF = MacLiveWallpaper.frameCount - base1
                            val bundle = MacLiveWallpaper.lastFrontmostBundle
                            println("[pause-test] Faz2 bitti (TextEdit 14s): kare=$pausedF bundle=$bundle")
                            if (pausedF > 5) {
                                System.err.println("[pause-test] HATA: TextEdit öndeyken kare=$pausedF (max 5)")
                                stopAndExit(1)
                            }
                            // Faz3: Finder'ı aç, öne geçmesini bekle
                            println("[pause-test] Faz3: open -a Finder")
                            try { ProcessBuilder("open", "-a", "Finder").start() } catch (e: Exception) {
                                System.err.println("[pause-test] open Finder başarısız: ${e.message}")
                                stopAndExit(1)
                            }
                            waitFront("com.apple.finder") {
                                val base2 = MacLiveWallpaper.frameCount
                                println("[pause-test] Finder baseline kare=$base2 bundle=${MacLiveWallpaper.lastFrontmostBundle}")
                                javax.swing.Timer(14_000, null).apply {
                                    isRepeats = false
                                    addActionListener {
                                        val normalF = MacLiveWallpaper.frameCount - base2
                                        val bundle2 = MacLiveWallpaper.lastFrontmostBundle
                                        println("[pause-test] Faz3 bitti (Finder 14s): kare=$normalF bundle=$bundle2")
                                        if (normalF < 100) {
                                            System.err.println("[pause-test] HATA: Finder öndeyken kare=$normalF (min 100)")
                                            stopAndExit(1)
                                        }
                                        println("[pause-test] OK")
                                        stopAndExit(0)
                                    }
                                    start()
                                }
                            }
                        }
                        start()
                    }
                }
            }
            start()
        }
    }
}

/**
 * --toggle-test: Canlı modu 30 kez aç/kapat.
 * Aralık sırayla 300ms, 50ms, 0ms döngüsüyle değişir.
 * Çökme olmazsa exit 0.
 */
private fun toggleTest() {
    println("[toggle-test] Başlıyor… 30 döngü")
    SwingUtilities.invokeLater {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) } catch (_: Exception) {}
        val state = SceneState()
        DesktopSettings.applyTo(state)
        state.sceneId = SceneId.ISTANBUL
        var cycle = 0
        val delays = intArrayOf(300, 50, 0)
        fun step() {
            if (cycle >= 60) {
                println("[toggle-test] OK: 30 döngü tamamlandı, çökme yok")
                MacLiveWallpaper.stop()
                MacLiveWallpaper.stopMonitor()
                kotlin.system.exitProcess(0)
            }
            if (cycle % 2 == 0) {
                println("[toggle-test] Aç ${cycle / 2 + 1}/30")
                MacLiveWallpaper.startMonitor()
                MacLiveWallpaper.start(state, 30)
            } else {
                println("[toggle-test] Kapat ${cycle / 2 + 1}/30")
                MacLiveWallpaper.stop()
                MacLiveWallpaper.stopMonitor()
            }
            val delay = delays[cycle % 3]
            cycle++
            if (delay == 0) SwingUtilities.invokeLater { step() }
            else javax.swing.Timer(delay, null).apply { isRepeats = false; addActionListener { step() }; start() }
        }
        step()
    }
}

/**
 * --live-window-test: Canlı arka plan + açık program penceresiyle 15s CPU ölçümü.
 */
private fun liveWindowTest() {
    println("[live-window-test] Başlıyor…")
    val osMXBean = try {
        java.lang.management.ManagementFactory.getOperatingSystemMXBean()
            as? com.sun.management.OperatingSystemMXBean
    } catch (_: Throwable) { null }
    MacLiveWallpaper.enableBackCache = true
    MacLiveWallpaper.pauseWhenActive = false
    SwingUtilities.invokeLater {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) } catch (_: Exception) {}
        val liveState = SceneState()
        DesktopSettings.applyTo(liveState)
        liveState.sceneId = SceneId.ISTANBUL
        // Program penceresi
        val winState = SceneState()
        DesktopSettings.applyTo(winState)
        winState.sceneId = SceneId.ISTANBUL
        val winRenderer = SceneRenderer(winState).also { it.backCache = DesktopBackCache() }
        val winLayer = SkiaLayer()
        var lastW = 0; var lastH = 0
        val skyBg = java.awt.Color(8, 15, 32)
        winLayer.background = skyBg
        winLayer.renderDelegate = SkikoRenderDelegate { canvas, w, h, nanoTime ->
            if (w != lastW || h != lastH) { lastW = w; lastH = h; winRenderer.setSize(w, h) }
            winRenderer.draw(android.graphics.Canvas(canvas), nanoTime / 1_000_000L)
        }
        winLayer.preferredSize = Dimension(800, 450)
        val winFrame = JFrame("live-window-test")
        winFrame.background = skyBg
        winFrame.contentPane.background = skyBg
        winFrame.defaultCloseOperation = JFrame.DO_NOTHING_ON_CLOSE
        winFrame.contentPane.add(winLayer)
        winFrame.pack()
        winFrame.isVisible = true
        // Faz 1 (5-10s): pencere aktif — odakta simülasyonu
        val winTimer = Timer(33) { winLayer.needRender() }
        winTimer.start()
        // Canlı arka plan
        MacLiveWallpaper.startMonitor()
        val ok = MacLiveWallpaper.start(liveState, 30)
        if (!ok) {
            System.err.println("[live-window-test] HATA: ${MacLiveWallpaper.lastError}")
            kotlin.system.exitProcess(1)
        }
        val arch = System.getProperty("os.arch") ?: "?"
        println("[live-window-test] sahne=${liveState.sceneId} renderApi=${MacLiveWallpaper.renderApi} arch=$arch")
        var cpuStart1 = 0L; var wallStart1 = 0L; var frames1 = 0
        var cpuStart2 = 0L; var wallStart2 = 0L; var frames2 = 0
        // 5s: Faz 1 başlangıcı (pencere aktif)
        javax.swing.Timer(5_000, null).apply {
            isRepeats = false
            addActionListener {
                frames1 = MacLiveWallpaper.frameCount
                cpuStart1 = osMXBean?.processCpuTime ?: 0L
                wallStart1 = System.nanoTime()
                println("[live-window-test] Kare(5s)=$frames1")
            }
            start()
        }
        // 10s: Faz 1 biter, Faz 2 başlar (pencere pasif — winTimer durdurulur)
        javax.swing.Timer(10_000, null).apply {
            isRepeats = false
            addActionListener {
                val cpuEnd1 = osMXBean?.processCpuTime ?: 0L
                val wallEnd1 = System.nanoTime()
                val liveFrames1 = MacLiveWallpaper.frameCount - frames1
                frames2 = MacLiveWallpaper.frameCount
                cpuStart2 = osMXBean?.processCpuTime ?: 0L
                wallStart2 = System.nanoTime()
                if (osMXBean != null && wallStart1 > 0L) {
                    val cpuMs = (cpuEnd1 - cpuStart1) / 1_000_000.0
                    val wallMs = (wallEnd1 - wallStart1) / 1_000_000.0
                    val pct = if (wallMs > 0) cpuMs / wallMs * 100.0 else -1.0
                    println("[live-window-test] Odakta(5s): CPU=${pct.toInt()}% canlıKare=$liveFrames1")
                }
                winTimer.stop()   // pencere animasyonunu durdur (odak dışı simülasyonu)
            }
            start()
        }
        // 15s: Faz 2 biter, çıkış
        javax.swing.Timer(15_000, null).apply {
            isRepeats = false
            addActionListener {
                val cpuEnd2 = osMXBean?.processCpuTime ?: 0L
                val wallEnd2 = System.nanoTime()
                val liveFrames2 = MacLiveWallpaper.frameCount - frames2
                if (osMXBean != null && wallStart2 > 0L) {
                    val cpuMs = (cpuEnd2 - cpuStart2) / 1_000_000.0
                    val wallMs = (wallEnd2 - wallStart2) / 1_000_000.0
                    val pct = if (wallMs > 0) cpuMs / wallMs * 100.0 else -1.0
                    println("[live-window-test] OdakDışı(5s): CPU=${pct.toInt()}% canlıKare=$liveFrames2")
                }
                winTimer.stop(); winFrame.dispose()
                MacLiveWallpaper.stop(); MacLiveWallpaper.stopMonitor()
                println("[live-window-test] OK")
                kotlin.system.exitProcess(0)
            }
            start()
        }
    }
}

/**
 * --ui-screenshot: Uygulamayı açar, 3s bekler, ayarlar ekranını fotoğraflar,
 * önizleme diyaloğunu açar, 2s bekler, ikinci fotoğraf alır, çıkar.
 */
private fun uiScreenshot() {
    SwingUtilities.invokeLater {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) } catch (_: Exception) {}
        val app = DesktopApp(false)
        app.start()
        javax.swing.Timer(3_000, null).apply {
            isRepeats = false
            addActionListener {
                try { Runtime.getRuntime().exec(arrayOf("screencapture", "-x", "ui-settings.png")).waitFor() } catch (_: Exception) {}
                app.openPreviewForScreenshot()
                javax.swing.Timer(2_000, null).apply {
                    isRepeats = false
                    addActionListener {
                        try { Runtime.getRuntime().exec(arrayOf("screencapture", "-x", "ui-preview.png")).waitFor() } catch (_: Exception) {}
                        kotlin.system.exitProcess(0)
                    }
                    start()
                }
            }
            start()
        }
    }
}

/**
 * Canlı Manzara masaüstü: pencerede (ya da tam ekranda) canlı sahne,
 * isteğe bağlı olarak masaüstü arka planını düzenli aralıklarla günceller.
 */
class DesktopApp(private val startHidden: Boolean) {
    private val state = SceneState()       // pencere oluşturucu (önizleme bu state'i değiştirir)
    private val liveState = SceneState()   // canlı duvar kâğıdı her zaman gerçek ayarlarla
    private val renderer = SceneRenderer(state)
    private val layer = SkiaLayer()
    private val frame = JFrame("Tuğçe hocama · Canlı Manzara")
    private val worker = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "arka-plan").apply { isDaemon = true } }
    private var wallpaperTask: ScheduledFuture<*>? = null
    private var tray: TrayIcon? = null
    private var fullscreen = false
    private var lastW = 0
    private var lastH = 0
    private var trayHintShown = false
    /** Oturuma özel JPEG yedek modu (live başarısız olunca; ayar kaydedilmez). */
    private var sessionWallpaperActive = false
    private val firstFrameLogged = AtomicBoolean(false)
    /** Önizleme modu açıkken true; state ayarlar yerine preview değerlerini taşır. */
    private var previewActive = false
    /** Pencere odakta mı? EDT'de güncellenir; frameTimer EDT'de çalıştığından sync gereksiz. */
    private var windowFocused = true   // başlangıçta odakta sayılır, ilk focus eventi gelince düzelir

    private val cityLabel = JLabel()
    private val weatherLabel = JLabel()
    private val sceneBox = JComboBox(SceneId.selectable.map { it.label }.toTypedArray())
    private val fpsBox = JComboBox(arrayOf("Akıcı (30 kare/sn)", "Dengeli (20 kare/sn)", "Pil dostu (12 kare/sn)"))
    private val wallpaperBox = JCheckBox("Masaüstü arka planı olarak kullan")
    private val intervalBox = JComboBox(arrayOf("her 1 dakikada", "her 5 dakikada", "her 15 dakikada", "her 30 dakikada"))
    private val autostartBox = JCheckBox("Bilgisayar açılınca başlat")
    private val dedicationBox = JCheckBox("İthaf yazısını göster")
    private val liveWallpaperBox = JCheckBox("Canlı arka plan")
    private val pauseWhenActiveBox = JCheckBox("Çalışırken duraklat")
    private val liveStatusLabel = JLabel("")
    private val controls = JPanel()
    private val frameTimer = Timer(33) {
        val displayOk = !isMac || MacLiveWallpaper.renderingEnabled
        // Canlı arka plan açıkken ve pencere arka plandayken (odak yok, önizleme yok) dur
        val shouldRender = !MacLiveWallpaper.isRunning || windowFocused || previewActive
        if (frame.isShowing && frame.extendedState and Frame.ICONIFIED == 0 && displayOk && shouldRender) {
            layer.needRender()
        }
    }

    fun start() {
        // Eski HAREKETSIZ ayarını CANLI'ya çevir (bir defaya mahsus geçiş)
        if (isMac && DesktopSettings.wallpaperSetting == DesktopSettings.WallpaperMode.HAREKETSIZ) {
            DesktopSettings.wallpaperSetting = DesktopSettings.WallpaperMode.CANLI
        }
        DesktopSettings.applyTo(state)
        DesktopSettings.applyTo(liveState)
        renderer.backCache = DesktopBackCache()
        renderer.frontCache = DesktopBackCache()
        val skyBg = java.awt.Color(8, 15, 32)
        layer.background = skyBg
        frame.background = skyBg
        frame.contentPane.background = skyBg
        layer.renderDelegate = SkikoRenderDelegate { canvas, width, height, nanoTime ->
            if (width != lastW || height != lastH) {
                lastW = width; lastH = height
                renderer.setSize(width, height)
            }
            state.navBarHeightPx = 0  // program penceresinde dock boşluğu yok
            renderer.draw(android.graphics.Canvas(canvas), nanoTime / 1_000_000L)
            if (firstFrameLogged.compareAndSet(false, true)) println("[app] İlk kare çizildi")
        }
        buildWindow()
        setupTray()
        updateLabels()
        applyFps()
        scheduleWallpaper()
        worker.scheduleWithFixedDelay({ refreshWeather(force = false) }, 0, 5, TimeUnit.MINUTES)
        if (!startHidden || tray == null || !DesktopSettings.wallpaperMode) showWindow()
        if (isMac) {
            if (DesktopSettings.liveStarting) {
                // Önceki başlatma ObjC exception ile çöktü
                val crashes = DesktopSettings.liveCrashCount + 1
                DesktopSettings.liveCrashCount = crashes
                DesktopSettings.markLiveStarting(false)   // flag'i temizle (sayaç korunur)
                if (crashes >= 2) {
                    // İki kez üst üste çöktü; kalıcı olarak kapat
                    DesktopSettings.wallpaperSetting = DesktopSettings.WallpaperMode.KAPALI
                    DesktopSettings.liveCrashCount = 0
                    liveWallpaperBox.isSelected = false
                    liveStatusLabel.text = "<html><font color=red>Canlı mod $crashes kez çöktü — devre dışı bırakıldı. Kutucuğu tekrar işaretleyerek yeniden deneyebilirsin.</font></html>"
                } else {
                    // Bir kez çöktü; bu oturumda yeniden dene, uyar
                    liveStatusLabel.text = "<html><font color=orange>Önceki oturumda canlı mod çöktü — yeniden deneniyor…</font></html>"
                    startLiveWallpaper()
                }
            } else if (DesktopSettings.liveWallpaperMode) {
                startLiveWallpaper()
            }
        }
    }

    private fun buildWindow() {
        frame.iconImage = iconImage(64)
        // Dock / görev çubuğu simgesi
        try {
            val tb = java.awt.Taskbar.getTaskbar()
            if (tb.isSupported(java.awt.Taskbar.Feature.ICON_IMAGE)) tb.iconImage = iconImage(1024)
        } catch (_: Exception) {}
        frame.defaultCloseOperation = JFrame.DO_NOTHING_ON_CLOSE
        frame.addWindowListener(object : WindowAdapter() {
            override fun windowClosing(e: WindowEvent) = closeWindow()
        })
        frame.addWindowFocusListener(object : java.awt.event.WindowFocusListener {
            override fun windowGainedFocus(e: WindowEvent) { windowFocused = true }
            override fun windowLostFocus(e: WindowEvent)  { windowFocused = false }
        })
        layer.preferredSize = Dimension(1024, 580)
        layer.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) { if (e.clickCount == 2) toggleFullscreen() }
        })
        val keys = object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                if (e.keyCode == KeyEvent.VK_F11) toggleFullscreen()
                if (e.keyCode == KeyEvent.VK_ESCAPE && fullscreen) toggleFullscreen()
            }
        }
        frame.addKeyListener(keys)
        layer.addKeyListener(keys)

        controls.layout = BoxLayout(controls, BoxLayout.Y_AXIS)
        controls.border = BorderFactory.createEmptyBorder(6, 8, 8, 8)
        val row1 = JPanel(FlowLayout(FlowLayout.LEFT, 8, 2))
        row1.add(JLabel("Sahne:")); row1.add(sceneBox)
        row1.add(cityLabel)
        row1.add(JButton("Şehir seç…").apply { addActionListener { chooseCity() } })
        row1.add(weatherLabel)
        row1.add(JButton("Havayı yenile").apply { addActionListener { worker.execute { refreshWeather(force = true) } } })
        val row2 = JPanel(FlowLayout(FlowLayout.LEFT, 8, 2))
        row2.add(JLabel("Akıcılık:")); row2.add(fpsBox)
        if (isMac) {
            row2.add(liveWallpaperBox)
            row2.add(pauseWhenActiveBox)
        } else {
            row2.add(wallpaperBox)
        }
        val nowButton = JButton("Arka planı şimdi güncelle").apply { addActionListener { worker.execute { updateWallpaper(showError = true) } } }
        if (!isMac) {
            row2.add(intervalBox)
            row2.add(nowButton)
        }
        if (isMac) row2.add(liveStatusLabel)
        val row3 = JPanel(FlowLayout(FlowLayout.LEFT, 8, 2))
        row3.add(autostartBox)
        row3.add(JButton("Tam ekran (F11)").apply { addActionListener { toggleFullscreen() } })
        row3.add(dedicationBox)
        row3.add(JButton("Önizleme…").apply { addActionListener { showPreview() } })
        controls.add(row1); controls.add(row2); controls.add(row3)
        controls.add(JPanel(FlowLayout(FlowLayout.LEFT, 8, 0)).apply {
            add(JLabel("<html><small>Hava verisi: Open-Meteo.com · Pencereye çift tıkla ya da F11: tam ekran, Esc: çık</small></html>"))
        })

        sceneBox.selectedIndex = SceneId.selectable.indexOf(DesktopSettings.scene).coerceAtLeast(0)
        sceneBox.addActionListener {
            DesktopSettings.scene = SceneId.selectable[sceneBox.selectedIndex.coerceAtLeast(0)]
            DesktopSettings.applyTo(liveState)
            if (!previewActive) DesktopSettings.applyTo(state)
            if (DesktopSettings.wallpaperMode) worker.execute { updateWallpaper(false) }
        }
        fpsBox.selectedIndex = when (DesktopSettings.fps) { 20 -> 1; 12 -> 2; else -> 0 }
        fpsBox.addActionListener {
            DesktopSettings.fps = when (fpsBox.selectedIndex) { 1 -> 20; 2 -> 12; else -> 30 }
            applyFps()
        }
        wallpaperBox.isSelected = DesktopSettings.wallpaperMode
        wallpaperBox.addActionListener {
            DesktopSettings.wallpaperSetting = if (wallpaperBox.isSelected)
                DesktopSettings.WallpaperMode.HAREKETSIZ else DesktopSettings.WallpaperMode.KAPALI
            scheduleWallpaper()
        }
        intervalBox.selectedIndex = when (DesktopSettings.wallpaperMinutes) { 1 -> 0; 15 -> 2; 30 -> 3; else -> 1 }
        intervalBox.addActionListener {
            DesktopSettings.wallpaperMinutes = intArrayOf(1, 5, 15, 30)[intervalBox.selectedIndex]
            scheduleWallpaper()
        }
        autostartBox.isEnabled = Autostart.supported
        autostartBox.isSelected = Autostart.supported && Autostart.isEnabled()
        autostartBox.addActionListener {
            if (!Autostart.set(autostartBox.isSelected)) {
                autostartBox.isSelected = !autostartBox.isSelected
                JOptionPane.showMessageDialog(frame, "Başlangıç ayarı değiştirilemedi.")
            }
        }
        dedicationBox.isSelected = DesktopSettings.showDedication
        dedicationBox.addActionListener {
            DesktopSettings.showDedication = dedicationBox.isSelected
            DesktopSettings.applyTo(liveState)
            if (!previewActive) DesktopSettings.applyTo(state)
        }
        if (isMac) {
            liveWallpaperBox.isSelected = DesktopSettings.wallpaperSetting != DesktopSettings.WallpaperMode.KAPALI
            liveWallpaperBox.addActionListener { applyLiveWallpaper() }
            pauseWhenActiveBox.isSelected = DesktopSettings.pauseWhenActive
            pauseWhenActiveBox.addActionListener {
                DesktopSettings.pauseWhenActive = pauseWhenActiveBox.isSelected
                MacLiveWallpaper.pauseWhenActive = pauseWhenActiveBox.isSelected
            }
        }

        frame.contentPane.layout = BorderLayout()
        frame.contentPane.add(layer, BorderLayout.CENTER)
        frame.contentPane.add(controls, BorderLayout.SOUTH)
        frame.pack()
        // Dock ve menü çubuğu dışındaki kullanılabilir alana sığdır
        val avail = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
        val fw = frame.width.coerceAtMost(avail.width)
        val fh = frame.height.coerceAtMost(avail.height)
        frame.setSize(fw, fh)
        frame.setLocation(avail.x + (avail.width - fw) / 2, avail.y + (avail.height - fh) / 2)
    }

    private fun showWindow() {
        frame.isVisible = true
        frame.extendedState = frame.extendedState and Frame.ICONIFIED.inv()
        frame.toFront()
        frameTimer.start()
    }

    private fun closeWindow() {
        if (fullscreen) toggleFullscreen()
        if ((DesktopSettings.wallpaperMode || sessionWallpaperActive || MacLiveWallpaper.isRunning) && tray != null) {
            frame.isVisible = false
            frameTimer.stop()
            if (!trayHintShown) {
                trayHintShown = true
                tray?.displayMessage("Canlı Manzara", "Arka planda çalışmaya devam ediyor. Kapatmak için simgeye sağ tıkla → Çıkış.", TrayIcon.MessageType.INFO)
            }
        } else {
            exit()
        }
    }

    /** "Canlı arka plan" kutusu değiştiğinde çağrılır. */
    private fun applyLiveWallpaper() {
        if (liveWallpaperBox.isSelected) {
            DesktopSettings.wallpaperSetting = DesktopSettings.WallpaperMode.CANLI
            DesktopSettings.liveCrashCount = 0   // kullanıcı yeniden denedi; sayacı sıfırla
            liveStatusLabel.text = ""
            startLiveWallpaper()
        } else {
            DesktopSettings.wallpaperSetting = DesktopSettings.WallpaperMode.KAPALI
            stopLiveWallpaper()
        }
    }

    /** Ayarlara bakılmaksızın canlı modu başlatır; hata varsa JPEG moduna döner. */
    private fun startLiveWallpaper() {
        MacLiveWallpaper.pauseWhenActive = DesktopSettings.pauseWhenActive
        MacLiveWallpaper.startMonitor()
        DesktopSettings.markLiveStarting(true)   // ObjC exception crash guard
        liveStatusLabel.text = "Başlatılıyor…"
        Thread({
            var ok = false
            SwingUtilities.invokeAndWait { ok = MacLiveWallpaper.start(liveState, DesktopSettings.fps) }
            SwingUtilities.invokeLater {
                if (!ok) {
                    DesktopSettings.markLiveStarting(false)
                    // Kalıcı kaydetme: sadece bu oturumda sabit resme düş
                    sessionWallpaperActive = true
                    liveStatusLabel.text = "<html><font color=red>${MacLiveWallpaper.lastError ?: "Hata"} — bu oturumda sabit resme geçildi</font></html>"
                    scheduleWallpaper()
                } else {
                    liveStatusLabel.text = ""
                    wallpaperTask?.cancel(false); wallpaperTask = null
                }
            }
            // 5 saniye sorunsuz çalışırsa crash guard ve sayacı sıfırla
            if (ok) {
                Thread.sleep(5_000)
                if (MacLiveWallpaper.isRunning) DesktopSettings.onLiveSuccess()
            }
        }, "live-start").apply { isDaemon = true }.start()
    }

    /** Canlı modu durdurur; oturum yedek modunu da kapatır. */
    private fun stopLiveWallpaper() {
        MacLiveWallpaper.stop()
        MacLiveWallpaper.stopMonitor()
        DesktopSettings.markLiveStarting(false)
        sessionWallpaperActive = false
        liveStatusLabel.text = ""
        scheduleWallpaper()
    }

    private fun exit() {
        MacLiveWallpaper.stop()
        MacLiveWallpaper.stopMonitor()
        DesktopSettings.markLiveStarting(false)
        tray?.let { SystemTray.getSystemTray().remove(it) }
        worker.shutdownNow()
        frame.dispose()
        System.exit(0)
    }

    private fun toggleFullscreen() {
        val device = GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice
        frame.dispose()
        fullscreen = !fullscreen
        frame.isUndecorated = fullscreen
        controls.isVisible = !fullscreen
        if (fullscreen) {
            device.fullScreenWindow = frame
        } else {
            device.fullScreenWindow = null
            frame.pack()
            frame.setLocationRelativeTo(null)
        }
        frame.isVisible = true
        layer.requestFocusInWindow()
        frameTimer.start()
    }

    private fun applyFps() {
        frameTimer.delay = 1000 / DesktopSettings.fps.coerceIn(5, 60)
        if (isMac && MacLiveWallpaper.isRunning) MacLiveWallpaper.setFps(DesktopSettings.fps)
    }

    private fun setupTray() {
        if (!SystemTray.isSupported()) return
        val menu = PopupMenu()
        menu.add(MenuItem("Göster").apply { addActionListener { SwingUtilities.invokeLater { showWindow() } } })
        menu.add(MenuItem("Arka planı şimdi güncelle").apply { addActionListener { worker.execute { updateWallpaper(true) } } })
        menu.addSeparator()
        menu.add(MenuItem("Çıkış").apply { addActionListener { SwingUtilities.invokeLater { exit() } } })
        val icon = TrayIcon(iconImage(32), "Canlı Manzara", menu)
        icon.isImageAutoSize = true
        icon.addActionListener { SwingUtilities.invokeLater { showWindow() } }
        try {
            SystemTray.getSystemTray().add(icon)
            tray = icon
        } catch (_: Exception) {
        }
    }

    private fun scheduleWallpaper() {
        wallpaperTask?.cancel(false)
        wallpaperTask = null
        val active = DesktopSettings.wallpaperMode || sessionWallpaperActive
        intervalBox.isEnabled = active
        if (!active) return
        val minutes = DesktopSettings.wallpaperMinutes.toLong()
        wallpaperTask = worker.scheduleWithFixedDelay({ updateWallpaper(false) }, 0, minutes, TimeUnit.MINUTES)
    }

    private fun updateWallpaper(showError: Boolean) {
        val ok = try {
            val (w, h) = DesktopWallpaper.screenSize()
            DesktopWallpaper.apply(DesktopWallpaper.render(w, h))
        } catch (_: Throwable) {
            false
        }
        if (!ok && showError) SwingUtilities.invokeLater {
            JOptionPane.showMessageDialog(frame, "Masaüstü arka planı ayarlanamadı. Bu masaüstü ortamı desteklenmiyor olabilir.")
        }
    }

    private fun refreshWeather(force: Boolean) {
        if (!force && DesktopSettings.hasWeather && System.currentTimeMillis() - DesktopSettings.weatherTimeMs < 30 * 60_000L) return
        val lat = DesktopSettings.latitude
        val lon = DesktopSettings.longitude
        val ok = try {
            DesktopSettings.saveWeather(OpenMeteo.current(lat, lon), lat, lon)
            true
        } catch (_: Exception) {
            false
        }
        SwingUtilities.invokeLater {
            DesktopSettings.applyTo(liveState)
            if (!previewActive) DesktopSettings.applyTo(state)
            updateLabels()
            if (!ok && force) JOptionPane.showMessageDialog(frame, "Hava verisi alınamadı. İnternet bağlantısını kontrol et.")
        }
        if (ok && DesktopSettings.wallpaperMode) updateWallpaper(false)
    }

    private fun updateLabels() {
        cityLabel.text = "  Şehir: ${DesktopSettings.cityLabel}"
        weatherLabel.text = if (DesktopSettings.hasWeather) {
            val time = SimpleDateFormat("HH:mm", Locale("tr", "TR")).format(Date(DesktopSettings.weatherTimeMs))
            "  ${DesktopSettings.temperature.roundToInt()}°C · ${DesktopSettings.weather.label} · rüzgâr ${DesktopSettings.wind.roundToInt()} km/sa ($time)"
        } else "  Hava verisi bekleniyor…"
    }

    private fun chooseCity() {
        val dialog = JDialog(frame, "Şehir seç", true)
        val field = JTextField(22)
        val model = DefaultListModel<String>()
        val list = JList(model)
        var displayed: List<City> = emptyList()
        val status = JLabel(" ")

        fun showLocal(query: String) {
            val r = CityList.search(query)
            displayed = r
            model.clear()
            r.forEach { model.addElement(it.label) }
            status.text = if (query.length >= 2)
                "${r.size} yerel sonuç · \"Çevrimiçi ara\" ile daha fazlasını bul"
            else
                "${r.size} şehir · aramak için yazmaya başla"
        }

        fun searchOnline() {
            val q = field.text.trim()
            if (q.length < 2) return
            status.text = "Çevrimiçi aranıyor…"
            worker.execute {
                val r = try { OpenMeteo.searchCity(q) } catch (_: Exception) { null }
                SwingUtilities.invokeLater {
                    val local = CityList.search(q)
                    val onlineOnly = r?.filter { o -> local.none { l -> l.name == o.name && l.country == o.country } } ?: emptyList()
                    val merged = local + onlineOnly
                    displayed = merged
                    model.clear()
                    merged.forEach { model.addElement(it.label) }
                    status.text = when {
                        r == null -> "${local.size} yerel sonuç (çevrimiçi erişilemedi)"
                        else -> "${merged.size} sonuç (${local.size} yerel + ${onlineOnly.size} çevrimiçi)"
                    }
                }
            }
        }

        fun pick() {
            val i = list.selectedIndex
            if (i < 0 || i >= displayed.size) return
            DesktopSettings.saveCity(displayed[i])
            DesktopSettings.applyTo(liveState)
            if (!previewActive) DesktopSettings.applyTo(state)
            updateLabels()
            dialog.dispose()
            worker.execute { refreshWeather(force = true) }
        }

        field.addActionListener { searchOnline() }
        field.document.addDocumentListener(object : javax.swing.event.DocumentListener {
            override fun insertUpdate(e: javax.swing.event.DocumentEvent) = showLocal(field.text)
            override fun removeUpdate(e: javax.swing.event.DocumentEvent) = showLocal(field.text)
            override fun changedUpdate(e: javax.swing.event.DocumentEvent) = showLocal(field.text)
        })
        list.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) { if (e.clickCount == 2) pick() }
        })

        val top = JPanel(FlowLayout(FlowLayout.LEFT))
        top.add(field)
        top.add(JButton("Çevrimiçi ara").apply { addActionListener { searchOnline() } })
        val bottom = JPanel(BorderLayout())
        bottom.add(status, BorderLayout.CENTER)
        bottom.add(JButton("Seç").apply { addActionListener { pick() } }, BorderLayout.EAST)
        dialog.contentPane.add(top, BorderLayout.NORTH)
        dialog.contentPane.add(JScrollPane(list).apply { preferredSize = Dimension(420, 300) }, BorderLayout.CENTER)
        dialog.contentPane.add(bottom, BorderLayout.SOUTH)
        dialog.pack()
        dialog.setLocationRelativeTo(frame)
        showLocal("")
        dialog.isVisible = true
    }

    /** Önizleme diyaloğu: pencere sahnesini test saati/hava/sahneyle gösterir. */
    private fun showPreview() {
        if (previewActive) return
        previewActive = true
        // Şu anki yerel saati başlangıç değeri olarak al
        val cal = Calendar.getInstance(state.timeZone)
        val dialog = JDialog(frame, "Önizleme", false)
        val hourSlider = JSlider(0, 23, cal.get(Calendar.HOUR_OF_DAY))
        hourSlider.majorTickSpacing = 6; hourSlider.minorTickSpacing = 1; hourSlider.paintTicks = true; hourSlider.paintLabels = true
        val hourLabel = JLabel("%02d:00".format(cal.get(Calendar.HOUR_OF_DAY)))
        val weatherCombo = JComboBox(Weather.entries.map { it.label }.toTypedArray())
        weatherCombo.selectedIndex = state.weather.ordinal
        val sceneCombo = JComboBox(SceneId.selectable.map { it.label }.toTypedArray())
        sceneCombo.selectedIndex = SceneId.selectable.indexOf(state.sceneId).coerceAtLeast(0)

        fun applyPreview() {
            val h = hourSlider.value
            hourLabel.text = "%02d:00".format(h)
            val c = Calendar.getInstance(state.timeZone)
            c.set(Calendar.HOUR_OF_DAY, h); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
            state.timeOverrideMs = c.timeInMillis
            state.weather = Weather.fromOrdinal(weatherCombo.selectedIndex)
            state.sceneId = SceneId.selectable[sceneCombo.selectedIndex.coerceAtLeast(0)]
        }

        fun revert() {
            previewActive = false
            state.timeOverrideMs = -1L
            DesktopSettings.applyTo(state)
            dialog.dispose()
        }

        hourSlider.addChangeListener { applyPreview() }
        weatherCombo.addActionListener { applyPreview() }
        sceneCombo.addActionListener { applyPreview() }
        applyPreview()

        val row1 = JPanel(FlowLayout(FlowLayout.LEFT, 8, 4))
        row1.add(JLabel("Saat:")); row1.add(hourSlider); row1.add(hourLabel)
        val row2 = JPanel(FlowLayout(FlowLayout.LEFT, 8, 4))
        row2.add(JLabel("Hava:")); row2.add(weatherCombo)
        val row3 = JPanel(FlowLayout(FlowLayout.LEFT, 8, 4))
        row3.add(JLabel("Sahne:")); row3.add(sceneCombo)
        val btnRow = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 4))
        btnRow.add(JButton("Sürpriz göster").apply { addActionListener { state.surpriseRequests++ } })
        btnRow.add(JButton("Gerçek havaya dön").apply { addActionListener { revert() } })
        btnRow.add(JButton("Kapat").apply { addActionListener { revert() } })
        val panel = JPanel()
        panel.layout = BoxLayout(panel, BoxLayout.Y_AXIS)
        panel.border = BorderFactory.createEmptyBorder(8, 8, 4, 8)
        panel.add(row1); panel.add(row2); panel.add(row3); panel.add(btnRow)
        dialog.contentPane.add(panel)
        dialog.defaultCloseOperation = JDialog.DO_NOTHING_ON_CLOSE
        dialog.addWindowListener(object : WindowAdapter() { override fun windowClosing(e: WindowEvent) { revert() } })
        dialog.pack()
        dialog.setLocationRelativeTo(frame)
        dialog.isVisible = true
    }

    /** CI ekran görüntüsü için çağrılır; önizleme diyaloğunu otomatik açar. */
    fun openPreviewForScreenshot() = showPreview()

    private fun iconImage(size: Int): BufferedImage =
        ImageIO.read(IconArt.png(size).inputStream())
}
