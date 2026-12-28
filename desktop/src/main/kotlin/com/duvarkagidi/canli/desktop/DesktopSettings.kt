package com.duvarkagidi.canli.desktop

import com.duvarkagidi.canli.data.City
import com.duvarkagidi.canli.data.CurrentWeather
import com.duvarkagidi.canli.scene.SceneId
import com.duvarkagidi.canli.scene.SceneState
import com.duvarkagidi.canli.scene.Weather
import java.io.File
import java.util.TimeZone
import java.util.prefs.Preferences

/** Masaüstü ayarları (Windows'ta kayıt defterinde, macOS/Linux'ta kullanıcı klasöründe). */
object DesktopSettings {
    private val p: Preferences = Preferences.userRoot().node("canli-manzara")

    var cityLabel: String
        get() = p.get("city_label", "İstanbul, Türkiye")
        set(v) = p.put("city_label", v)
    var latitude: Double
        get() = p.getDouble("lat", 41.01)
        set(v) = p.putDouble("lat", v)
    var longitude: Double
        get() = p.getDouble("lon", 28.98)
        set(v) = p.putDouble("lon", v)
    var timeZoneId: String
        get() = p.get("tz", "Europe/Istanbul")
        set(v) = p.put("tz", v)
    var scene: SceneId
        get() = SceneId.fromOrdinal(p.getInt("scene", 0))
        set(v) = p.putInt("scene", v.ordinal)
    var fps: Int
        get() = p.getInt("fps", 30)
        set(v) = p.putInt("fps", v)
    /** Masaüstü arka planı modu. Eski wallpaper_mode / live_wallpaper_mode çiftinin yerine geçer. */
    enum class WallpaperMode { KAPALI, HAREKETSIZ, CANLI }
    var wallpaperSetting: WallpaperMode
        get() {
            val saved = p.getInt("wallpaper_setting", -1)
            if (saved >= 0) return WallpaperMode.entries.getOrElse(saved) { WallpaperMode.KAPALI }
            // Eski ayarlardan geçiş
            return when {
                p.getBoolean("live_wallpaper_mode", false) -> WallpaperMode.CANLI
                p.getBoolean("wallpaper_mode", false) -> WallpaperMode.HAREKETSIZ
                else -> WallpaperMode.KAPALI
            }
        }
        set(v) {
            p.putInt("wallpaper_setting", v.ordinal)
            p.putBoolean("wallpaper_mode", v == WallpaperMode.HAREKETSIZ)
            p.putBoolean("live_wallpaper_mode", v == WallpaperMode.CANLI)
        }
    // Geriye dönük uyumluluk — eski kod yolları için computed property
    val wallpaperMode: Boolean get() = wallpaperSetting == WallpaperMode.HAREKETSIZ
    val liveWallpaperMode: Boolean get() = wallpaperSetting == WallpaperMode.CANLI
    var wallpaperMinutes: Int
        get() = p.getInt("wallpaper_minutes", 5)
        set(v) = p.putInt("wallpaper_minutes", v)
    var showDedication: Boolean
        get() = p.getBoolean("show_dedication", true)
        set(v) = p.putBoolean("show_dedication", v)
    var pauseWhenActive: Boolean
        get() = p.getBoolean("pause_when_active", true)
        set(v) = p.putBoolean("pause_when_active", v)

    /** Crash guard: canlı mod başlarken true yazılır, 5s sorunsuz çalışınca silinir. */
    val liveStarting: Boolean get() = p.getBoolean("live_starting", false)
    fun markLiveStarting(on: Boolean) {
        if (on) p.putBoolean("live_starting", true) else p.remove("live_starting")
        try { p.flush() } catch (_: Exception) {}
    }
    /** 5 saniyelik başarılı çalışma: flag ve sayacı sıfırla. */
    fun onLiveSuccess() {
        p.remove("live_starting"); p.putInt("live_crash_count", 0)
        try { p.flush() } catch (_: Exception) {}
    }
    /** Üst üste çökme sayacı; 2 olunca canlı mod kalıcı devre dışı bırakılır. */
    var liveCrashCount: Int
        get() = p.getInt("live_crash_count", 0)
        set(v) { p.putInt("live_crash_count", v); try { p.flush() } catch (_: Exception) {} }

    // Hava önbelleği
    val hasWeather get() = p.getLong("w_time", 0L) > 0L
    val weatherTimeMs get() = p.getLong("w_time", 0L)
    val weather get() = Weather.fromOrdinal(p.getInt("w_weather", 0))
    val temperature get() = p.getFloat("w_temp", 15f)
    val wind get() = p.getFloat("w_wind", 10f)

    fun saveCity(c: City) {
        cityLabel = c.label
        latitude = c.latitude
        longitude = c.longitude
        timeZoneId = c.timezone
        p.putLong("w_time", 0L)
    }

    fun saveWeather(w: CurrentWeather, lat: Double, lon: Double) {
        if (lat != latitude || lon != longitude) return
        if (timeZoneId.isBlank() && w.timezone.isNotBlank()) timeZoneId = w.timezone
        p.putInt("w_weather", w.weather.ordinal)
        p.putFloat("w_temp", w.temperatureC)
        p.putFloat("w_wind", w.windKmh)
        p.putLong("w_time", System.currentTimeMillis())
    }

    /** Ayarları sahne durumuna uygula; hava ve güneş her zaman seçili şehre göre. */
    fun applyTo(s: SceneState) {
        s.sceneId = scene
        s.latitude = latitude
        s.longitude = longitude
        s.timeZone = if (timeZoneId.isBlank()) TimeZone.getDefault() else TimeZone.getTimeZone(timeZoneId)
        if (hasWeather) {
            s.weather = weather; s.temperatureC = temperature; s.windKmh = wind
        } else {
            s.weather = Weather.CLEAR; s.temperatureC = 15f; s.windKmh = 10f
        }
        s.showDedication = showDedication
        // Dock boşluğu yalnızca masaüstü arka planı/canlı modda uygulanır (wallpaperNavBar ile).
        // Program penceresinde navBarHeightPx = 0 (yazı pencerenin altına yakın durur).
        s.navBarHeightPx = 0
        try {
            val gc = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                .defaultScreenDevice.defaultConfiguration
            s.dedicationTextSizePx = (18f * gc.defaultTransform.scaleX).toFloat()
        } catch (_: Exception) { }
    }

    /** Masaüstü arka planı / canlı mod için dock alt boşluğunu hesapla. */
    fun wallpaperNavBar(): Int = try {
        val gc = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
            .defaultScreenDevice.defaultConfiguration
        val insets = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(gc)
        (insets.bottom * gc.defaultTransform.scaleX).toInt()
    } catch (_: Exception) { 0 }

    /** Uygulama verileri (arka plan resimleri) için klasör */
    val dataDir: File by lazy {
        val os = System.getProperty("os.name").lowercase()
        val home = System.getProperty("user.home")
        val dir = when {
            os.contains("win") -> File(System.getenv("APPDATA") ?: home, "CanliManzara")
            os.contains("mac") -> File(home, "Library/Application Support/CanliManzara")
            else -> File(System.getenv("XDG_DATA_HOME") ?: "$home/.local/share", "canli-manzara")
        }
        dir.mkdirs()
        dir
    }
}
