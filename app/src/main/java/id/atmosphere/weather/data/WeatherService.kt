package id.atmosphere.weather.data

import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import okhttp3.MediaType.Companion.toMediaType
import java.util.concurrent.TimeUnit

interface OpenMeteoApi {
    @GET("v1/forecast") suspend fun forecast(
        @Query("latitude") latitude: Double, @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,pressure_msl,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m",
        @Query("hourly") hourly: String = "temperature_2m,relative_humidity_2m,precipitation,precipitation_probability,wind_speed_10m,wind_direction_10m,wind_gusts_10m,apparent_temperature,cloud_cover,visibility,cape,uv_index",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max",
        @Query("forecast_days") days: Int = 7, @Query("timezone") timezone: String = "Asia/Jakarta",
        @Query("wind_speed_unit") windUnit: String = "kmh"
    ): ForecastResponse
}

interface OpenMeteoGeocodingApi {
    @GET("v1/search") suspend fun search(@Query("name") query: String, @Query("count") count: Int = 8, @Query("language") language: String = "id", @Query("format") format: String = "json"): GeocodingResponse
}

object WeatherClient {
    val api: OpenMeteoApi by lazy {
        val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
        val client = OkHttpClient.Builder().callTimeout(25, TimeUnit.SECONDS).build()
        Retrofit.Builder().baseUrl("https://api.open-meteo.com/").client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build()
            .create(OpenMeteoApi::class.java)
    }
    val geocoding: OpenMeteoGeocodingApi by lazy {
        val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
        val client = OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build()
        Retrofit.Builder().baseUrl("https://geocoding-api.open-meteo.com/").client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build()
            .create(OpenMeteoGeocodingApi::class.java)
    }
}
