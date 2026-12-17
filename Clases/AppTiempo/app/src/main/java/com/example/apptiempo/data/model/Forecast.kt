package com.example.apptiempo.data.model

import java.time.Instant
import java.time.LocalDate

/**
 * Modelo de la previsión que usa toda la app.
 * No depende de Android ni de cómo llegan los datos: no sabe nada de Retrofit ni del JSON.
 */
data class Forecast(
    /** Lugar al que corresponde la previsión. */
    val place: Place,
    val current: CurrentWeather,
    val days: List<DailyForecast>,
    /** Cuándo se descargó de la red. Sirve para decir «Actualizado a las 18:45» si se muestra la guardada. */
    val updatedAt: Instant,
)

/** El tiempo de ahora mismo. */
data class CurrentWeather(
    val temperature: Double,
    val condition: WeatherCondition,
)

/** La previsión de un día. */
data class DailyForecast(
    val date: LocalDate,
    val maxTemperature: Double,
    val minTemperature: Double,
    /** Probabilidad de lluvia de 0 a 100, o null si la API no la da para ese día. */
    val rainProbability: Int?,
    val condition: WeatherCondition,
)

/**
 * Estado del cielo. Es nuestro propio tipo: la UI decide qué texto e icono le corresponde,
 * así el modelo no guarda textos (que no se traducirían al cambiar de idioma).
 */
enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    STORM,
}
