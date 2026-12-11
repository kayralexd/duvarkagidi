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
    for (id in SceneId.entries) {
        for (s in shots) {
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
