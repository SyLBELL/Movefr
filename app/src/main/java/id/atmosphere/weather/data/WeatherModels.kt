package id.atmosphere.weather.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable data class ForecastResponse(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @SerialName("timezone") val timezone: String = "Asia/Jakarta",
    @SerialName("current") val current: Current? = null,
    @SerialName("hourly") val hourly: Hourly? = null,
    @SerialName("daily") val daily: Daily? = null
)
@Serializable data class Current(
    val time: String = "", @SerialName("temperature_2m") val temperature: Double? = null,
    @SerialName("apparent_temperature") val apparentTemperature: Double? = null,
    @SerialName("relative_humidity_2m") val humidity: Int? = null,
    @SerialName("wind_speed_10m") val windSpeed: Double? = null,
    @SerialName("wind_direction_10m") val windDirection: Int? = null,
    @SerialName("wind_gusts_10m") val windGusts: Double? = null,
    @SerialName("precipitation") val precipitation: Double? = null,
    @SerialName("cloud_cover") val cloudCover: Int? = null,
    @SerialName("surface_pressure") val pressure: Double? = null,
    @SerialName("is_day") val isDay: Int? = null,
    @SerialName("weather_code") val weatherCode: Int? = null
)
@Serializable data class Hourly(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperature: List<Double?> = emptyList(),
    @SerialName("precipitation_probability") val precipitationProbability: List<Int?> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
    @SerialName("wind_speed_10m") val windSpeed: List<Double?> = emptyList(),
    @SerialName("wind_direction_10m") val windDirection: List<Int?> = emptyList(),
    @SerialName("relative_humidity_2m") val humidity: List<Int?> = emptyList(),
    @SerialName("cloud_cover") val cloudCover: List<Int?> = emptyList(),
    @SerialName("wind_gusts_10m") val windGusts: List<Double?> = emptyList(),
    @SerialName("apparent_temperature") val apparentTemperature: List<Double?> = emptyList(),
    val visibility: List<Double?> = emptyList(),
    val cape: List<Double?> = emptyList(),
    @SerialName("uv_index") val uvIndex: List<Double?> = emptyList()
)
@Serializable data class Daily(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m_max") val max: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val min: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max") val rainChance: List<Int?> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList()
)

data class Place(val name: String, val latitude: Double, val longitude: Double)
@Serializable data class GeocodingResponse(val results: List<GeocodedPlace> = emptyList())
@Serializable data class GeocodedPlace(val name: String, val latitude: Double, val longitude: Double, val admin1: String? = null, val country: String? = null)
val JavaPlaces = listOf(
    Place("Jakarta", -6.2088, 106.8456), Place("Bandung", -6.9175, 107.6191),
    Place("Semarang", -6.9667, 110.4167), Place("Yogyakarta", -7.7956, 110.3695),
    Place("Surabaya", -7.2575, 112.7521), Place("Serang", -6.1200, 106.1503),
    Place("Cirebon", -6.7063, 108.5570), Place("Malang", -7.9666, 112.6326)
)

fun weatherLabel(code: Int?): String = when {
    code == 0 -> "Clear sky"
    code == 1 || code == 2 -> "Mostly clear"
    code == 3 -> "Cloudy"
    code == 45 || code == 48 -> "Fog"
    code != null && code in 51..67 -> "Drizzle or rain"
    code != null && code in 71..77 -> "Snow"
    code != null && code in 80..82 -> "Rain showers"
    code != null && code in 85..86 -> "Snow showers"
    code != null && code in 95..99 -> "Thunderstorm"
    else -> "Weather"
}
