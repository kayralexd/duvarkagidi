package com.duvarkagidi.canli.settings

import android.content.Context
import android.content.SharedPreferences
import com.duvarkagidi.canli.data.City
import com.duvarkagidi.canli.data.CurrentWeather
import com.duvarkagidi.canli.scene.SceneId
import com.duvarkagidi.canli.scene.Weather
import java.util.TimeZone

/** Seçili şehir ve son alınan hava verisi. */
object AppSettings {
    private const val PREFS = "app_settings"
    private const val K_CITY = "city_name"
    private const val K_CITY_LABEL = "city_label"
    private const val K_LAT = "city_lat"
    private const val K_LON = "city_lon"
    private const val K_TZ = "city_tz"
    private const val K_W_WEATHER = "w_weather"
    private const val K_W_CODE = "w_code"
    private const val K_W_TEMP = "w_temp"
    private const val K_W_WIND = "w_wind"
    const val K_W_TIME = "w_time"
    const val K_LAST_ATTEMPT = "w_last_attempt"
    private const val K_SCENE = "scene"
    private const val K_USE_LOCATION = "use_location"
    private const val K_FPS = "fps"
    private const val K_DEDICATION = "show_dedication"

    private const val DEFAULT_CITY = "İstanbul"
    private const val DEFAULT_LAT = 41.01
    private const val DEFAULT_LON = 28.98
    private const val DEFAULT_TZ = "Europe/Istanbul"

    fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun cityName(p: SharedPreferences): String = p.getString(K_CITY, DEFAULT_CITY) ?: DEFAULT_CITY
    fun cityLabel(p: SharedPreferences): String = p.getString(K_CITY_LABEL, null) ?: cityName(p)
    fun latitude(p: SharedPreferences) = Double.fromBits(p.getLong(K_LAT, DEFAULT_LAT.toRawBits()))
    fun longitude(p: SharedPreferences) = Double.fromBits(p.getLong(K_LON, DEFAULT_LON.toRawBits()))
    fun timeZone(p: SharedPreferences): TimeZone {
        val id = p.getString(K_TZ, DEFAULT_TZ)
        return if (id.isNullOrBlank()) TimeZone.getDefault() else TimeZone.getTimeZone(id)
    }

    /** Şehri kaydet; eski şehrin hava verisi silinir. */
    fun saveCity(ctx: Context, city: City) {
        prefs(ctx).edit()
            .putString(K_CITY, city.name)
            .putString(K_CITY_LABEL, city.label)
            .putLong(K_LAT, city.latitude.toRawBits())
            .putLong(K_LON, city.longitude.toRawBits())
            .putString(K_TZ, city.timezone)
            .remove(K_W_WEATHER).remove(K_W_CODE).remove(K_W_TEMP).remove(K_W_WIND).remove(K_W_TIME)
            .putLong(K_LAST_ATTEMPT, 0L)
            .apply()
    }

    /** "Konumumu kullan" açık mı */
    fun useLocation(p: SharedPreferences) = p.getBoolean(K_USE_LOCATION, false)
    fun setUseLocation(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean(K_USE_LOCATION, on).apply()
    }

    /** Kare hızı (kare/sn): 30, 20 ya da 12 */
    fun fps(p: SharedPreferences) = p.getInt(K_FPS, 30)
    fun setFps(ctx: Context, fps: Int) {
        prefs(ctx).edit().putInt(K_FPS, fps).apply()
    }

    fun showDedication(p: SharedPreferences) = p.getBoolean(K_DEDICATION, true)
    fun setShowDedication(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean(K_DEDICATION, on).apply()
    }

    fun scene(p: SharedPreferences) = SceneId.fromOrdinal(p.getInt(K_SCENE, 0))
    fun saveScene(ctx: Context, id: SceneId) {
        prefs(ctx).edit().putInt(K_SCENE, id.ordinal).apply()
    }

    fun hasWeather(p: SharedPreferences) = p.contains(K_W_TIME)
    fun weather(p: SharedPreferences) = Weather.fromOrdinal(p.getInt(K_W_WEATHER, 0))
    fun weatherCode(p: SharedPreferences) = p.getInt(K_W_CODE, 0)
    fun temperature(p: SharedPreferences) = p.getFloat(K_W_TEMP, TestSettings.DEFAULT_TEMP)
    fun wind(p: SharedPreferences) = p.getFloat(K_W_WIND, TestSettings.DEFAULT_WIND)
    fun weatherTimeMs(p: SharedPreferences) = p.getLong(K_W_TIME, 0L)
    fun lastAttemptMs(p: SharedPreferences) = p.getLong(K_LAST_ATTEMPT, 0L)

    /** Hava verisini kaydet (bu arada şehir değiştiyse eski veriyi yazma). */
    fun saveWeather(ctx: Context, w: CurrentWeather, lat: Double, lon: Double) {
        val p = prefs(ctx)
        if (latitude(p) != lat || longitude(p) != lon) return
        val e = p.edit()
        // Konumla seçilen yerin saat dilimi hava verisiyle öğrenilir
        if (p.getString(K_TZ, null).isNullOrBlank() && w.timezone.isNotBlank()) e.putString(K_TZ, w.timezone)
        e
            .putInt(K_W_WEATHER, w.weather.ordinal)
            .putInt(K_W_CODE, w.code)
            .putFloat(K_W_TEMP, w.temperatureC)
            .putFloat(K_W_WIND, w.windKmh)
            .putLong(K_W_TIME, System.currentTimeMillis())
            .apply()
    }
}
