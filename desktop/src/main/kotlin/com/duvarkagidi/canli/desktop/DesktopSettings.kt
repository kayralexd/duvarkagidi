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
    /** Masaüstü arka planını düzenli olarak güncelle */
    var wallpaperMode: Boolean
        get() = p.getBoolean("wallpaper_mode", false)
        set(v) = p.putBoolean("wallpaper_mode", v)
    var wallpaperMinutes: Int
        get() = p.getInt("wallpaper_minutes", 5)
        set(v) = p.putInt("wallpaper_minutes", v)
    var showDedication: Boolean
        get() = p.getBoolean("show_dedication", true)
        set(v) = p.putBoolean("show_dedication", v)
    /** Canlı arka plan modu (macOS deneysel); varsayılan kapalı */
    var liveWallpaperMode: Boolean
        get() = p.getBoolean("live_wallpaper_mode", false)
        set(v) = p.putBoolean("live_wallpaper_mode", v)

    /** Crash guard: canlı mod başlarken true yazılır, 5s sorunsuz çalışınca silinir. */
    val liveStarting: Boolean get() = p.getBoolean("live_starting", false)
    fun markLiveStarting(on: Boolean) {
        if (on) p.putBoolean("live_starting", true) else p.remove("live_starting")
        try { p.flush() } catch (_: Exception) {}
    }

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
        // Dock / görev çubuğu yüksekliği: Toolkit.getScreenInsets ekran kenar boşluklarını verir
        try {
            val ge = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
            val gd = ge.defaultScreenDevice
            val gc = gd.defaultConfiguration
            val insets = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(gc)
            val scale = gc.defaultTransform.scaleX
            s.navBarHeightPx = (insets.bottom * scale).toInt()
            s.dedicationTextSizePx = (18f * scale).toFloat()
        } catch (_: Exception) { }
    }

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
