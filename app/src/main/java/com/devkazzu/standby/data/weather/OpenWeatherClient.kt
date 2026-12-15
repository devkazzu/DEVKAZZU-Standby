package com.devkazzu.standby.data.weather

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.Locale

/** A small OpenWeather current-conditions client. The user supplies their own API key. */
data class WeatherInfo(
    val city: String,
    val condition: String,
    val temperature: Double,
    val high: Double,
    val low: Double,
    val humidityPercent: Int,
    val iconCode: String,
    val updatedAtEpochMs: Long,
    val celsius: Boolean,
) {
    fun toCacheJson(): String = JSONObject().apply {
        put("city", city)
        put("condition", condition)
        put("temperature", temperature)
        put("high", high)
        put("low", low)
        put("humidity", humidityPercent)
        put("icon", iconCode)
        put("updated", updatedAtEpochMs)
        put("celsius", celsius)
    }.toString()

    companion object {
        fun fromCacheJson(json: String): WeatherInfo? = try {
            val value = JSONObject(json)
            WeatherInfo(
                city = value.optString("city"),
                condition = value.optString("condition"),
                temperature = value.optDouble("temperature"),
                high = value.optDouble("high"),
                low = value.optDouble("low"),
                humidityPercent = value.optInt("humidity"),
                iconCode = value.optString("icon"),
                updatedAtEpochMs = value.optLong("updated"),
                celsius = value.optBoolean("celsius", true),
            )
        } catch (_: Exception) {
            null
        }
    }
}

class WeatherConfigurationException(message: String) : Exception(message)
class WeatherNetworkException(message: String) : Exception(message)

object OpenWeatherClient {
    fun fetch(location: String, apiKey: String, celsius: Boolean): WeatherInfo {
        if (apiKey.isBlank()) throw WeatherConfigurationException("Add an OpenWeather API key in Settings → Weather.")
        if (location.isBlank()) throw WeatherConfigurationException("Add a city or enable approximate location in Settings → Weather.")

        val units = if (celsius) "metric" else "imperial"
        val query = location.trim().split(',').let { pieces ->
            if (pieces.size == 2 && pieces.all { it.trim().toDoubleOrNull() != null }) {
                "lat=${encode(pieces[0].trim())}&lon=${encode(pieces[1].trim())}"
            } else {
                "q=${encode(location.trim())}"
            }
        }
        val connection = URL(
            "https://api.openweathermap.org/data/2.5/weather?$query&units=$units&appid=${encode(apiKey.trim())}"
        ).openConnection() as HttpURLConnection
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("Accept", "application/json")
        return try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val message = try { JSONObject(body).optString("message") } catch (_: Exception) { "" }
                val friendly = when (status) {
                    401 -> "The weather API key was rejected. Check the key in Settings."
                    404 -> "Location not found. Try a nearby city name."
                    else -> message.takeIf(String::isNotBlank) ?: "Weather service returned HTTP $status."
                }
                throw WeatherNetworkException(friendly)
            }
            val root = JSONObject(body)
            val main = root.getJSONObject("main")
            val weather = root.getJSONArray("weather").optJSONObject(0) ?: JSONObject()
            WeatherInfo(
                city = root.optString("name", location.trim()),
                condition = weather.optString("description", "Current conditions")
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() },
                temperature = main.optDouble("temp"),
                high = main.optDouble("temp_max"),
                low = main.optDouble("temp_min"),
                humidityPercent = main.optInt("humidity").coerceIn(0, 100),
                iconCode = weather.optString("icon"),
                updatedAtEpochMs = Instant.now().toEpochMilli(),
                celsius = celsius,
            )
        } catch (error: WeatherNetworkException) {
            throw error
        } catch (error: java.io.IOException) {
            throw WeatherNetworkException("Weather is unavailable. Check your connection; saved conditions remain available offline.")
        } catch (error: Exception) {
            throw WeatherNetworkException("Weather response could not be read. Try again later.")
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
}
