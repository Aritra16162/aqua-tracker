package com.example.data.weather

import com.example.BuildConfig
import com.example.domain.model.WeatherInfo
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class OpenWeatherResponse(
    val name: String = "",
    val main: OpenWeatherMain? = null,
    val weather: List<OpenWeatherCondition> = emptyList()
)

@JsonClass(generateAdapter = true)
data class OpenWeatherMain(
    val temp: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class OpenWeatherCondition(
    val main: String = "",
    val description: String = ""
)

interface OpenWeatherApi {
    @GET("data/2.5/weather")
    suspend fun getWeatherByCity(
        @Query("q") city: String,
        @Query("units") units: String = "metric",
        @Query("appid") apiKey: String
    ): OpenWeatherResponse
}

class WeatherRepository {
    private val api: OpenWeatherApi by lazy {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        Retrofit.Builder()
            .baseUrl("https://api.openweathermap.org/")
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenWeatherApi::class.java)
    }

    fun isWeatherConfigured(): Boolean {
        val key = BuildConfig.WEATHER_API_KEY.trim()
        return key.isNotBlank() && key != "MY_WEATHER_API_KEY"
    }

    suspend fun fetchWeather(city: String): WeatherInfo {
        if (!isWeatherConfigured()) {
            return WeatherInfo(
                available = false,
                unavailableReason = "Weather API credentials are not configured. Set WEATHER_API_KEY in AI Studio Secrets to enable live temperature tips."
            )
        }
        val cleanCity = city.trim()
        if (cleanCity.isBlank()) {
            return WeatherInfo(
                available = false,
                unavailableReason = "Enter a city name in Profile or Settings to fetch local weather."
            )
        }
        return try {
            val response = api.getWeatherByCity(
                city = cleanCity,
                apiKey = BuildConfig.WEATHER_API_KEY.trim()
            )
            val tempC = response.main?.temp
            val condition = response.weather.firstOrNull()?.main ?: "Clear"
            if (tempC == null) {
                WeatherInfo(
                    available = false,
                    city = cleanCity,
                    unavailableReason = "Weather data unavailable for \"$cleanCity\"."
                )
            } else {
                val suggestion = when {
                    tempC >= 30.0 -> "Hot weather (${tempC.toInt()}°C): consider keeping a chilled bottle nearby and sipping more frequently."
                    tempC >= 25.0 -> "Warm weather (${tempC.toInt()}°C): steady sips throughout the afternoon can help you stay refreshed."
                    else -> "Mild conditions (${tempC.toInt()}°C): stay consistent with your regular hydration rhythm."
                }
                WeatherInfo(
                    available = true,
                    city = response.name.ifBlank { cleanCity },
                    temperatureCelsius = tempC,
                    condition = condition,
                    suggestion = suggestion
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            WeatherInfo(
                available = false,
                city = cleanCity,
                unavailableReason = "Unable to retrieve weather right now (${e.localizedMessage ?: "network error"})."
            )
        }
    }
}
