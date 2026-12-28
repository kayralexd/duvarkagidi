package com.duvarkagidi.canli.desktop

import com.duvarkagidi.canli.scene.SceneId
import com.duvarkagidi.canli.scene.SceneRenderer
import com.duvarkagidi.canli.scene.SceneState
import com.duvarkagidi.canli.scene.Weather
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import java.io.File
import java.util.Calendar
import java.util.TimeZone

/**
 * Geliştirme aracı: her sahneyi dikey/yatay, farklı saat ve havalarda resme döker.
 * Kullanım: PreviewKt <klasör>
 */
fun main(args: Array<String>) {
    val dir = File(args.firstOrNull() ?: "build/preview")
    dir.mkdirs()
    val tz = TimeZone.getTimeZone("Europe/Istanbul")
    fun at(hour: Int, minute: Int): Long = Calendar.getInstance(tz).apply {
        set(2026, Calendar.DECEMBER, 10, hour, minute, 0)
    }.timeInMillis
    data class Shot(val name: String, val w: Int, val h: Int, val time: Long, val weather: Weather, val temp: Float)
    val shots = listOf(
        Shot("dikey-gunduz", 540, 1170, at(12, 0), Weather.PARTLY_CLOUDY, 12f),
        Shot("dikey-gece", 540, 1170, at(21, 30), Weather.CLEAR, 8f),
        Shot("yatay-sabah", 1280, 720, at(8, 15), Weather.CLEAR, 6f),
        Shot("yatay-gece-kar", 1280, 720, at(22, 0), Weather.SNOW, -3f),
    )
    val tropicalShots = listOf(
        Shot("dikey-gunduz", 540, 1170, at(12, 0), Weather.CLEAR, 28f),
        Shot("dikey-gunbatimi", 540, 1170, at(18, 25), Weather.CLEAR, 27f),
        Shot("dikey-gece", 540, 1170, at(22, 0), Weather.CLEAR, 25f),
        Shot("dikey-yagmur", 540, 1170, at(14, 0), Weather.RAIN, 26f),
        Shot("yatay-gunduz", 1280, 720, at(13, 0), Weather.PARTLY_CLOUDY, 29f),
    )
    for (id in SceneId.entries) {
        val list = if (id == SceneId.TROPICAL) tropicalShots else shots
        for (s in list) {
            val state = SceneState().apply {
                sceneId = id; latitude = 41.01; longitude = 28.98; timeZone = tz
                timeOverrideMs = s.time; weather = s.weather; temperatureC = s.temp; windKmh = 8f
            }
            val r = SceneRenderer(state)
            r.setSize(s.w, s.h)
            val surface = Surface.makeRasterN32Premul(s.w, s.h)
            val canvas = android.graphics.Canvas(surface.canvas)
            var t = 1000L
            repeat(40) { r.draw(canvas, t); t += 100L }   // kar örtüsü ve geçişler otursun
            val data = surface.makeImageSnapshot().encodeToData(EncodedImageFormat.JPEG, 85)!!
            File(dir, "${id.name.lowercase()}-${s.name}.jpg").writeBytes(data.bytes)
            surface.close()
        }
        println("Önizleme: ${id.label}")
    }
}
