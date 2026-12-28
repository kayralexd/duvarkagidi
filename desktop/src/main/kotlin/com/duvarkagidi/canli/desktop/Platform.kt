package com.duvarkagidi.canli.desktop

import com.duvarkagidi.canli.scene.SceneRenderer
import com.duvarkagidi.canli.scene.SceneState
import com.sun.jna.Native
import com.sun.jna.WString
import com.sun.jna.win32.StdCallLibrary
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import java.awt.GraphicsEnvironment
import java.io.File
import java.util.concurrent.TimeUnit

private val OS = System.getProperty("os.name").lowercase()
val isWindows = OS.contains("win")
val isMac = OS.contains("mac")

/** Windows user32: masaüstü arka planını değiştirmek için. */
interface User32W : StdCallLibrary {
    fun SystemParametersInfoW(uiAction: Int, uiParam: Int, pvParam: WString, fWinIni: Int): Boolean
}

/** Sahneyi ekran boyutunda çizip masaüstü arka planı yapar. */
object DesktopWallpaper {
    private var flip = false
    private var styleSet = false

    fun screenSize(): Pair<Int, Int> {
        val mode = GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.displayMode
        return mode.width.coerceAtLeast(640) to mode.height.coerceAtLeast(480)
    }

    /** O anki saat ve havayla bir kare çizer, JPEG olarak kaydeder. */
    fun render(width: Int, height: Int): File {
        val state = SceneState()
        DesktopSettings.applyTo(state)
        state.navBarHeightPx = DesktopSettings.wallpaperNavBar()  // masaüstü arka planında dock boşluğu
        val renderer = SceneRenderer(state)
        renderer.setSize(width, height)
        val surface = Surface.makeRasterN32Premul(width, height)
        try {
            val canvas = android.graphics.Canvas(surface.canvas)
            val t = System.nanoTime() / 1_000_000L
            renderer.draw(canvas, t)
            renderer.draw(canvas, t + 33L)
            val image = surface.makeImageSnapshot()
            val data = image.encodeToData(EncodedImageFormat.JPEG, 92) ?: error("Resim kodlanamadı")
            // Aynı dosya adı yeniden kullanılırsa bazı sistemler resmi yenilemiyor
            flip = !flip
            val file = File(DesktopSettings.dataDir, if (flip) "arka-plan-a.jpg" else "arka-plan-b.jpg")
            file.writeBytes(data.bytes)
            data.close(); image.close()
            return file
        } finally {
            surface.close()
        }
    }

    /** Dosyayı masaüstü arka planı yap. Başarılıysa true. */
    fun apply(file: File): Boolean {
        val path = file.absolutePath
        return try {
            when {
                isWindows -> {
                    if (!styleSet) {
                        // Ekranı dolduracak şekilde yerleştir
                        run("reg", "add", "HKCU\\Control Panel\\Desktop", "/v", "WallpaperStyle", "/t", "REG_SZ", "/d", "10", "/f")
                        run("reg", "add", "HKCU\\Control Panel\\Desktop", "/v", "TileWallpaper", "/t", "REG_SZ", "/d", "0", "/f")
                        styleSet = true
                    }
                    val u = Native.load("user32", User32W::class.java)
                    u.SystemParametersInfoW(SPI_SETDESKWALLPAPER, 0, WString(path), SPIF_UPDATEINIFILE or SPIF_SENDCHANGE)
                }
                isMac -> run("osascript", "-e",
                    "tell application \"System Events\" to tell every desktop to set picture to POSIX file \"$path\"")
                else -> {
                    val uri = file.toURI().toString()
                    var ok = run("gsettings", "set", "org.gnome.desktop.background", "picture-uri", uri)
                    if (ok) run("gsettings", "set", "org.gnome.desktop.background", "picture-uri-dark", uri)
                    if (ok) run("gsettings", "set", "org.gnome.desktop.background", "picture-options", "zoom")
                    if (!ok) ok = run("plasma-apply-wallpaperimage", path)
                    if (!ok) ok = run("gsettings", "set", "org.cinnamon.desktop.background", "picture-uri", uri)
                    if (!ok) ok = run("feh", "--bg-fill", path)
                    ok
                }
            }
        } catch (_: Throwable) {
            false
        }
    }

    private const val SPI_SETDESKWALLPAPER = 0x0014
    private const val SPIF_UPDATEINIFILE = 0x01
    private const val SPIF_SENDCHANGE = 0x02
}

/** Bilgisayar açılınca arka planda başlatma. */
object Autostart {
    private const val NAME = "CanliManzara"

    /** Paketlenmiş uygulamanın çalıştırılabilir dosyası (geliştirme ortamında null). */
    private val appPath: String? get() = System.getProperty("jpackage.app-path")
    val supported get() = appPath != null

    fun isEnabled(): Boolean = when {
        isWindows -> run("reg", "query", RUN_KEY, "/v", NAME)
        isMac -> plist().exists()
        else -> desktopFile().exists()
    }

    fun set(on: Boolean): Boolean {
        val exe = appPath ?: return false
        return try {
            when {
                isWindows -> if (on) run("reg", "add", RUN_KEY, "/v", NAME, "/t", "REG_SZ", "/d", "\"$exe\" --background", "/f")
                    else run("reg", "delete", RUN_KEY, "/v", NAME, "/f")
                isMac -> {
                    val f = plist()
                    if (on) {
                        f.parentFile.mkdirs()
                        f.writeText("""<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict>
<key>Label</key><string>com.duvarkagidi.canlimanzara</string>
<key>ProgramArguments</key><array><string>$exe</string><string>--background</string></array>
<key>RunAtLoad</key><true/>
</dict></plist>
""")
                        true
                    } else f.delete()
                }
                else -> {
                    val f = desktopFile()
                    if (on) {
                        f.parentFile.mkdirs()
                        f.writeText("[Desktop Entry]\nType=Application\nName=Canlı Manzara\nExec=\"$exe\" --background\nX-GNOME-Autostart-enabled=true\n")
                        true
                    } else f.delete()
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    private const val RUN_KEY = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run"
    private fun plist() = File(System.getProperty("user.home"), "Library/LaunchAgents/com.duvarkagidi.canlimanzara.plist")
    private fun desktopFile() = File(System.getProperty("user.home"), ".config/autostart/canli-manzara.desktop")
}

/** Komutu çalıştır; 15 sn içinde 0 ile biterse true. */
internal fun run(vararg cmd: String): Boolean = try {
    val p = ProcessBuilder(*cmd).redirectErrorStream(true).start()
    p.inputStream.readBytes()
    p.waitFor(15, TimeUnit.SECONDS) && p.exitValue() == 0
} catch (_: Exception) {
    false
}
