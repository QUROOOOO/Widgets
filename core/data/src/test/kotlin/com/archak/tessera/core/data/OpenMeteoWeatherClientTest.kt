package com.archak.tessera.core.data

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class OpenMeteoWeatherClientTest {

  @Test
  fun parsesForecastAndAirQualityFromMockEngine() = runTest {
    val engine = MockEngine { request ->
      val body = if (request.url.host.contains("air-quality")) {
        """{"current":{"us_aqi":34,"pm2_5":7.2,"pm10":14.0,"ozone":38.0}}"""
      } else {
        """
          {
            "latitude": 12.97,
            "longitude": 77.59,
            "current": {
              "temperature_2m": 25.4,
              "apparent_temperature": 26.1,
              "relative_humidity_2m": 58,
              "weather_code": 2,
              "wind_speed_10m": 12.0
            },
            "hourly": {
              "time": ["2026-12-06T12:00", "2026-12-06T13:00"],
              "temperature_2m": [25.4, 26.2],
              "precipitation_probability": [10, 15],
              "uv_index": [6.2, 5.8],
              "weather_code": [2, 2]
            },
            "daily": {
              "time": ["2026-12-06"],
              "weather_code": [2],
              "temperature_2m_max": [28.0],
              "temperature_2m_min": [18.5],
              "sunrise": ["2026-12-06T06:28"],
              "sunset": ["2026-12-06T17:52"]
            }
          }
        """.trimIndent()
      }
      respond(
        content = body,
        status = HttpStatusCode.OK,
        headers = headersOf(HttpHeaders.ContentType, "application/json"),
      )
    }

    val client = OpenMeteoWeatherClient(engine)
    val snap = client.fetchWeather("Bengaluru", 12.97, 77.59).getOrThrow()

    assertFalse(snap.isSampleData)
    assertEquals("Partly Cloudy", snap.conditionLabel)
    assertEquals(25.4, snap.currentTempC, 0.01)
    assertEquals(34, snap.airQuality.aqi)
    assertEquals("Good", snap.airQuality.categoryLabel)
    assertEquals(2, snap.hourly.size)
  }
}
