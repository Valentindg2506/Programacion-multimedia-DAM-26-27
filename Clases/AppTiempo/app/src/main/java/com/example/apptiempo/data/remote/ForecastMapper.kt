package com.example.apptiempo.data.remote

import com.example.apptiempo.data.model.CurrentWeather
import com.example.apptiempo.data.model.DailyForecast
import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.model.WeatherCondition
import com.example.apptiempo.data.remote.dto.ForecastResponse
import kotlinx.serialization.SerializationException
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Convierte la respuesta de Open-Meteo al modelo de la app.
 * @throws SerializationException si los datos no son coherentes.
 */
fun ForecastResponse.toForecast(place: Place): Forecast {
    // Todas las listas diarias deben tener un elemento por día; si no, la respuesta está mal formada.
    val sizes = with(daily) {
        setOf(time.size, weatherCode.size, temperatureMax.size, temperatureMin.size, precipitationProbabilityMax.size)
    }
    if (sizes.size != 1) throw SerializationException("Las listas diarias tienen tamaños distintos: $sizes")

    val days = daily.time.indices.map { i ->
        DailyForecast(
            date = parseDate(daily.time[i]),
            maxTemperature = daily.temperatureMax[i],
            minTemperature = daily.temperatureMin[i],
            rainProbability = daily.precipitationProbabilityMax[i],
            condition = wmoCodeToCondition(daily.weatherCode[i]),
        )
    }
    return Forecast(
        place = place,
        current = CurrentWeather(
            temperature = current.temperature,
            condition = wmoCodeToCondition(current.weatherCode),
        ),
        days = days,
        updatedAt = Instant.now(),
    )
}

/** Fecha en formato ISO ("2026-12-17"). Si no lo es, la respuesta está mal formada. */
private fun parseDate(text: String): LocalDate = try {
    LocalDate.parse(text)
} catch (e: DateTimeParseException) {
    throw SerializationException("Fecha no válida: $text", e)
}

/**
 * Traduce el código meteorológico WMO que devuelve Open-Meteo a nuestro propio [WeatherCondition].
 * Tabla de códigos: https://open-meteo.com/en/docs (sección «WMO Weather interpretation codes»).
 */
fun wmoCodeToCondition(code: Int): WeatherCondition = when (code) {
    0 -> WeatherCondition.CLEAR                       // cielo despejado
    1, 2 -> WeatherCondition.PARTLY_CLOUDY            // mayormente despejado, parcialmente nuboso
    3 -> WeatherCondition.CLOUDY                      // cubierto
    45, 48 -> WeatherCondition.FOG                    // niebla, niebla con escarcha
    51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE    // llovizna (y llovizna helada)
    61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN // lluvia, lluvia helada, chubascos
    71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW   // nieve, granos de nieve, chubascos de nieve
    95, 96, 99 -> WeatherCondition.STORM              // tormenta (con o sin granizo)
    else -> WeatherCondition.CLOUDY                   // código desconocido: algo neutro
}
