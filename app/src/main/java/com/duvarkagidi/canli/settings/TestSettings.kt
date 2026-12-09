package com.duvarkagidi.canli.settings

import android.content.Context
import android.content.SharedPreferences
import com.duvarkagidi.canli.scene.SceneState
import com.duvarkagidi.canli.scene.Weather

/**
 * Test ekranının ayarları. "Duvar kâğıdında da göster" açıksa
 * duvar kâğıdı servisi bu değerleri kullanır.
 */
object TestSettings {
    private const val PREFS = "test_settings"
    private const val K_ENABLED = "enabled"
    private const val K_TIME = "time_ms"       // -1 = gerçek zaman
    private const val K_TEMP = "temperature"
    private const val K_WEATHER = "weather"
    private const val K_WIND = "wind"

    const val DEFAULT_TEMP = 15f
    const val DEFAULT_WIND = 10f

    fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(ctx: Context) = prefs(ctx).getBoolean(K_ENABLED, false)

    fun timeMs(p: SharedPreferences) = p.getLong(K_TIME, -1L)
    fun temperature(p: SharedPreferences) = p.getFloat(K_TEMP, DEFAULT_TEMP)
    fun weather(p: SharedPreferences) = Weather.fromOrdinal(p.getInt(K_WEATHER, 0))
    fun wind(p: SharedPreferences) = p.getFloat(K_WIND, DEFAULT_WIND)

    fun save(ctx: Context, enabled: Boolean, timeMs: Long, temperature: Float, weather: Weather, wind: Float) {
        prefs(ctx).edit()
            .putBoolean(K_ENABLED, enabled)
            .putLong(K_TIME, timeMs)
            .putFloat(K_TEMP, temperature)
            .putInt(K_WEATHER, weather.ordinal)
            .putFloat(K_WIND, wind)
            .apply()
    }

    /** Ayarları duvar kâğıdının durumuna uygula (test kapalıysa varsayılanlara dön). */
    fun applyTo(p: SharedPreferences, state: SceneState) {
        if (p.getBoolean(K_ENABLED, false)) {
            state.timeOverrideMs = timeMs(p)
            state.temperatureC = temperature(p)
            state.weather = weather(p)
            state.windKmh = wind(p)
        } else {
            state.timeOverrideMs = -1L
            state.temperatureC = DEFAULT_TEMP
            state.weather = Weather.CLEAR
            state.windKmh = DEFAULT_WIND
        }
    }
}
