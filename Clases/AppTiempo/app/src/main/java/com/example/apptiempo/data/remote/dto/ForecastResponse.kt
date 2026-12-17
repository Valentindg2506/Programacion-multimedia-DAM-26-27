package com.example.apptiempo.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * DTOs (Data Transfer Objects): copian la forma exacta del JSON de Open-Meteo.
 * Solo se usan dentro de data/remote; el resto de la app trabaja con data/model/Forecast.
 *
 * Ejemplo de respuesta (recortada):
 * {
 *   "current": { "time": "2026-12-17T16:45", "temperature_2m": 12.7, "weather_code": 2 },
 *   "daily": {
 *     "time": ["2026-12-17", "2026-12-18"],
 *     "weather_code": [61, 3],
 *     "temperature_2m_max": [13.0, 15.8],
 *     "temperature_2m_min": [4.8, 9.2],
 *     "precipitation_probability_max": [98, 8]
 *   }
 * }
 */

@Serializable
data class ForecastResponse(
    val current: CurrentDto,
    val daily: DailyDto,
)

@Serializable
data class CurrentDto(
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("weather_code") val weatherCode: Int,
)

/** Open-Meteo devuelve los días «en columnas»: una lista por cada variable, en el mismo orden. */
@Serializable
data class DailyDto(
    val time: List<String>,
    @SerialName("weather_code") val weatherCode: List<Int>,
    @SerialName("temperature_2m_max") val temperatureMax: List<Double>,
    @SerialName("temperature_2m_min") val temperatureMin: List<Double>,
    // Puede venir null en días para los que el modelo no da probabilidad.
    @SerialName("precipitation_probability_max") val precipitationProbabilityMax: List<Int?>,
)
