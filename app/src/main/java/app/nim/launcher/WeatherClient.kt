package app.nim.launcher

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.math.roundToInt

data class WeatherReading(
    val location: String,
    val temperature: Int,
    val unit: String,
    val description: String,
)

object WeatherClient {
    fun fetch(city: String): WeatherReading {
        val encodedCity = URLEncoder.encode(city.trim(), StandardCharsets.UTF_8.toString())
        val geocoding = getJson(
            "https://geocoding-api.open-meteo.com/v1/search" +
                "?name=$encodedCity&count=1&language=en&format=json",
        )
        val result = geocoding.optJSONArray("results")?.optJSONObject(0)
            ?: error("City not found")
        val latitude = result.getDouble("latitude")
        val longitude = result.getDouble("longitude")
        val name = result.getString("name")
        val country = result.optString("country")
        val location = listOf(name, country).filter(String::isNotBlank).distinct().joinToString(", ")

        return fetch(latitude, longitude).copy(location = location)
    }

    fun fetch(latitude: Double, longitude: Double): WeatherReading {
        val forecast = getJson(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,weather_code&temperature_unit=celsius&timezone=auto",
        )
        val current = forecast.getJSONObject("current")
        val units = forecast.getJSONObject("current_units")
        return WeatherReading(
            location = "Current location",
            temperature = current.getDouble("temperature_2m").roundToInt(),
            unit = units.optString("temperature_2m", "°C"),
            description = weatherDescription(current.getInt("weather_code")),
        )
    }

    private fun getJson(url: String): JSONObject {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "nim-launcher/0.1")
            if (connection.responseCode !in 200..299) {
                error("Weather service returned ${connection.responseCode}")
            }
            connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } finally {
            connection.disconnect()
        }
    }

    private fun weatherDescription(code: Int): String = when (code) {
        0 -> "Clear"
        1 -> "Mostly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Current weather"
    }
}
