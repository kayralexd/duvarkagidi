package com.duvarkagidi.canli.data

import com.duvarkagidi.canli.scene.Weather
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** Şehir araması sonucu. */
data class City(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String
) {
    val label: String get() = listOf(name, region, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
}

/** Anlık hava verisi. */
data class CurrentWeather(
    val weather: Weather,
    val temperatureC: Float,
    val windKmh: Float,
    val code: Int,
    /** Konumun saat dilimi (ör. Europe/Istanbul) */
    val timezone: String
)

/**
 * Open-Meteo istemcisi (API anahtarı gerekmez).
 * Not: Ücretsiz sürüm ticari kullanıma kapalıdır; yayınlamadan önce koşullar kontrol edilmeli.
 * Bu fonksiyonlar ağ kullanır: ana iş parçacığında çağrılmamalı.
 */
object OpenMeteo {
    private const val TIMEOUT_MS = 15_000

    @Throws(IOException::class)
    fun current(lat: Double, lon: Double): CurrentWeather {
        val url = String.format(Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                "&current=temperature_2m,weather_code,wind_speed_10m&wind_speed_unit=kmh&timezone=auto",
            lat, lon)
        val json = JSONObject(get(url))
        val c = json.getJSONObject("current")
        val code = c.getInt("weather_code")
        return CurrentWeather(
            weather = WeatherCodes.toWeather(code),
            temperatureC = c.getDouble("temperature_2m").toFloat(),
            windKmh = c.getDouble("wind_speed_10m").toFloat(),
            code = code,
            timezone = json.optString("timezone", "")
        )
    }

    @Throws(IOException::class)
    fun searchCity(query: String): List<City> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val json = JSONObject(get(
            "https://geocoding-api.open-meteo.com/v1/search?name=$q&count=10&language=tr&format=json"))
        val arr = json.optJSONArray("results") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            City(
                name = o.optString("name"),
                region = o.optString("admin1"),
                country = o.optString("country"),
                latitude = o.getDouble("latitude"),
                longitude = o.getDouble("longitude"),
                timezone = o.optString("timezone", "")
            )
        }
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.requestMethod = "GET"
            val code = conn.responseCode
            if (code != 200) throw IOException("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
