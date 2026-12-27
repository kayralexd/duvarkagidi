package com.duvarkagidi.canli.settings

import android.content.SharedPreferences
import com.duvarkagidi.canli.scene.SceneState
import com.duvarkagidi.canli.scene.Weather

/**
 * Duvar kâğıdının durumunu kurar: şehir, gerçek hava (yoksa açık hava),
 * ve açıksa test ekranının ayarları.
 */
object SceneConfig {
    fun apply(app: SharedPreferences, test: SharedPreferences, state: SceneState) {
        state.sceneId = AppSettings.scene(app)
        state.timeZone = AppSettings.timeZone(app)
        state.latitude = AppSettings.latitude(app)
        state.longitude = AppSettings.longitude(app)
        state.timeOverrideMs = -1L
        if (AppSettings.hasWeather(app)) {
            state.weather = AppSettings.weather(app)
            state.temperatureC = AppSettings.temperature(app)
            state.windKmh = AppSettings.wind(app)
        } else {
            state.weather = Weather.CLEAR
            state.temperatureC = TestSettings.DEFAULT_TEMP
            state.windKmh = TestSettings.DEFAULT_WIND
        }
        state.showDedication = AppSettings.showDedication(app)
        TestSettings.applyOverrides(test, state)
    }
}
