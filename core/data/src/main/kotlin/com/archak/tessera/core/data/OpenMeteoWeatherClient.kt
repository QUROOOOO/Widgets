package com.archak.tessera.core.data

import com.archak.tessera.core.model.AirQualitySnapshot
import com.archak.tessera.core.model.DailyForecast
import com.archak.tessera.core.model.HourlyPoint
import com.archak.tessera.core.model.WeatherSnapshot
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class GeocodingCity(
  val name: String,
  val latitude: Double,
  val longitude: Double,
  val country: String = "",
  val admin1: String = "",
)

@Serializable
private data class GeocodingResponse(val results: List<GeocodingCity> = emptyList())

@Serializable
private data class OpenMeteoForecastResponse(
  val latitude: Double = 0.0,
  val longitude: Double = 0.0,
  val current: CurrentBlock? = null,
  val hourly: HourlyBlock? = null,
  val daily: DailyBlock? = null,
) {
  @Serializable
  data class CurrentBlock(
    @SerialName("temperature_2m") val temperature2m: Double = 0.0,
    @SerialName("apparent_temperature") val apparentTemperature: Double = 0.0,
    @SerialName("relative_humidity_2m") val humidity: Int = 0,
    @SerialName("weather_code") val weatherCode: Int = 0,
    @SerialName("wind_speed_10m") val windSpeed: Double = 0.0,
  )

  @Serializable
  data class HourlyBlock(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperature2m: List<Double> = emptyList(),
    @SerialName("precipitation_probability") val precipProb: List<Int> = emptyList(),
    @SerialName("uv_index") val uvIndex: List<Double> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int> = emptyList(),
  )

  @Serializable
  data class DailyBlock(
    val time: List<String> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int> = emptyList(),
    @SerialName("temperature_2m_max") val maxTemp: List<Double> = emptyList(),
    @SerialName("temperature_2m_min") val minTemp: List<Double> = emptyList(),
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList(),
  )
}

@Serializable
private data class OpenMeteoAirResponse(val current: AirCurrent? = null) {
  @Serializable
  data class AirCurrent(
    @SerialName("us_aqi") val usAqi: Int = 25,
    @SerialName("pm2_5") val pm25: Double = 5.0,
    val pm10: Double = 10.0,
    val ozone: Double = 30.0,
  )
}

class OpenMeteoWeatherClient(
  engine: HttpClientEngine = Android.create(),
) {
  private val client = HttpClient(engine) {
    install(ContentNegotiation) {
      json(Json { ignoreUnknownKeys = true })
    }
  }

  suspend fun fetchWeather(locationName: String, lat: Double, lon: Double): Result<WeatherSnapshot> = runCatching {
    val forecastUrl = "https://api.open-meteo.com/v1/forecast" +
      "?latitude=$lat&longitude=$lon" +
      "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
      "&hourly=temperature_2m,precipitation_probability,uv_index,weather_code" +
      "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset" +
      "&forecast_days=7&timezone=auto"

    val forecast = client.get(forecastUrl).body<OpenMeteoForecastResponse>()

    val airUrl = "https://air-quality-api.open-meteo.com/v1/air-quality" +
      "?latitude=$lat&longitude=$lon&current=us_aqi,pm2_5,pm10,ozone"
    val air = runCatching { client.get(airUrl).body<OpenMeteoAirResponse>() }.getOrNull()

    val hourlyList = forecast.hourly?.let { h ->
      h.time.indices.take(12).map { i ->
        HourlyPoint(
          hourLabel = h.time[i].substringAfter('T', h.time[i]).take(5),
          tempC = h.temperature2m.getOrElse(i) { 0.0 },
          precipProb = h.precipProb.getOrElse(i) { 0 },
          uvIndex = h.uvIndex.getOrElse(i) { 0.0 },
          weatherCode = h.weatherCode.getOrElse(i) { 0 },
        )
      }
    } ?: emptyList()

    val dailyList = forecast.daily?.let { d ->
      d.time.indices.map { i ->
        DailyForecast(
          dayLabel = d.time[i].takeLast(5),
          weatherCode = d.weatherCode.getOrElse(i) { 0 },
          maxTempC = d.maxTemp.getOrElse(i) { 0.0 },
          minTempC = d.minTemp.getOrElse(i) { 0.0 },
        )
      }
    } ?: emptyList()

    val aqiVal = air?.current?.usAqi ?: 28
    val cur = forecast.current
    WeatherSnapshot(
      locationName = locationName,
      latitude = lat,
      longitude = lon,
      currentTempC = cur?.temperature2m ?: 24.0,
      feelsLikeC = cur?.apparentTemperature ?: 24.0,
      weatherCode = cur?.weatherCode ?: 0,
      conditionLabel = wmoDescription(cur?.weatherCode ?: 0),
      humidityPercent = cur?.humidity ?: 50,
      windSpeedKmh = cur?.windSpeed ?: 8.0,
      uvIndex = hourlyList.firstOrNull()?.uvIndex ?: 3.0,
      highTempC = dailyList.firstOrNull()?.maxTempC ?: 28.0,
      lowTempC = dailyList.firstOrNull()?.minTempC ?: 18.0,
      sunrise = forecast.daily?.sunrise?.firstOrNull()?.substringAfter('T', "06:15")?.take(5) ?: "06:15",
      sunset = forecast.daily?.sunset?.firstOrNull()?.substringAfter('T', "18:05")?.take(5) ?: "18:05",
      hourly = hourlyList,
      daily = dailyList,
      airQuality = AirQualitySnapshot(
        aqi = aqiVal,
        pm25 = air?.current?.pm25 ?: 5.0,
        pm10 = air?.current?.pm10 ?: 10.0,
        ozone = air?.current?.ozone ?: 35.0,
        categoryLabel = when {
          aqiVal <= 50 -> "Good"
          aqiVal <= 100 -> "Moderate"
          aqiVal <= 150 -> "Sensitive"
          else -> "Unhealthy"
        },
      ),
      fetchedAtEpochMs = System.currentTimeMillis(),
      isSampleData = false,
    )
  }

  suspend fun searchCities(query: String): List<GeocodingCity> {
    if (query.isBlank()) return emptyList()
    return runCatching {
      val url = "https://geocoding-api.open-meteo.com/v1/search?name=${query.trim()}&count=6&language=en&format=json"
      client.get(url).body<GeocodingResponse>().results
    }.getOrDefault(emptyList())
  }

  companion object {
    fun wmoDescription(code: Int): String = when (code) {
      0 -> "Clear Sky"
      1, 2 -> "Partly Cloudy"
      3 -> "Overcast"
      45, 48 -> "Foggy"
      51, 53, 55 -> "Drizzle"
      61, 63, 65 -> "Rain"
      71, 73, 75 -> "Snow"
      80, 81, 82 -> "Rain Showers"
      95, 96, 99 -> "Thunderstorm"
      else -> "Clear"
    }
  }
}
