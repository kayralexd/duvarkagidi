package com.duvarkagidi.canli.settings

import android.content.Context
import com.duvarkagidi.canli.data.OpenMeteo
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Hava verisini gerektiğinde yeniler: veri 30 dakikadan eskiyse.
 * Başarısız denemeden sonra en erken 5 dakika sonra yeniden dener.
 * İnternet yoksa son veri kullanılmaya devam eder.
 */
object WeatherUpdater {
    const val REFRESH_MS = 30 * 60_000L
    private const val RETRY_MS = 5 * 60_000L
    private val running = AtomicBoolean(false)

    /** onDone arka plan iş parçacığında çağrılır (true = başarılı). */
    fun refreshIfNeeded(ctx: Context, force: Boolean = false, onDone: ((Boolean) -> Unit)? = null) {
        val app = ctx.applicationContext
        val p = AppSettings.prefs(app)
        val now = System.currentTimeMillis()
        if (!force) {
            if (AppSettings.hasWeather(p) && now - AppSettings.weatherTimeMs(p) < REFRESH_MS) return
            if (now - AppSettings.lastAttemptMs(p) < RETRY_MS) return
        }
        if (!running.compareAndSet(false, true)) return
        p.edit().putLong(AppSettings.K_LAST_ATTEMPT, now).apply()
        val lat = AppSettings.latitude(p)
        val lon = AppSettings.longitude(p)
        Thread {
            var ok = false
            try {
                AppSettings.saveWeather(app, OpenMeteo.current(lat, lon), lat, lon)
                ok = true
            } catch (_: Exception) {
            } finally {
                running.set(false)
            }
            onDone?.invoke(ok)
        }.start()
    }
}
