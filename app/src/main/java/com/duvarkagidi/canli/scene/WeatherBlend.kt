package com.duvarkagidi.canli.scene

import kotlin.math.exp

/**
 * Hava durumunu efekt yoğunluklarına çevirir ve değişimleri
 * birkaç saniyelik yumuşak geçişle uygular.
 */
class WeatherBlend {
    var cloudCover = 0f; private set
    var overcast = 0f; private set
    var rain = 0f; private set
    var snow = 0f; private set
    var storm = 0f; private set
    var fog = 0f; private set
    /** Etkin rüzgâr (km/sa): fırtınada artar */
    var wind = 0f; private set

    private var initialized = false

    fun update(weather: Weather, windKmh: Float, dt: Float) {
        // hedefler: bulut, kapalılık, yağmur, kar, fırtına, sis
        var tc = 0.12f; var to = 0f; var tr = 0f; var ts = 0f; var tst = 0f; var tf = 0f
        when (weather) {
            Weather.CLEAR -> {}
            Weather.PARTLY_CLOUDY -> { tc = 0.5f; to = 0.12f }
            Weather.CLOUDY -> { tc = 0.95f; to = 0.7f }
            Weather.RAIN -> { tc = 0.95f; to = 0.8f; tr = 0.7f }
            Weather.STORM -> { tc = 1f; to = 1f; tr = 1f; tst = 1f }
            Weather.SNOW -> { tc = 0.9f; to = 0.6f; ts = 0.85f }
            Weather.FOG -> { tc = 0.35f; to = 0.45f; tf = 1f }
        }
        val tw = windKmh + tst * 25f
        if (!initialized) {
            cloudCover = tc; overcast = to; rain = tr; snow = ts; storm = tst; fog = tf; wind = tw
            initialized = true
            return
        }
        // ~4 saniyede hedefe varır
        val k = 1f - exp(-dt / 1.3f)
        cloudCover += (tc - cloudCover) * k
        overcast += (to - overcast) * k
        rain += (tr - rain) * k
        snow += (ts - snow) * k
        storm += (tst - storm) * k
        fog += (tf - fog) * k
        wind += (tw - wind) * k
    }
}
