package com.example.apptiempo.data.fake

import com.example.apptiempo.data.WeatherRepository
import com.example.apptiempo.data.model.CurrentWeather
import com.example.apptiempo.data.model.DailyForecast
import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.WeatherCondition
import kotlinx.coroutines.delay
import java.io.IOException
import java.time.LocalDate

/**
 * Repositorio con datos falsos (paso 1). Se sustituye por el de Open-Meteo en el paso 2.
 *
 * Para poder ver los cuatro estados en el móvil, cada vez que se pide la previsión
 * devuelve un resultado distinto, en este orden: éxito → vacío → error → éxito…
 */
class FakeWeatherRepository : WeatherRepository {

    private var calls = 0

    override suspend fun getForecast(): Forecast {
        delay(LOADING_DELAY_MS) // simula lo que tardaría la red, para ver el estado «cargando»
        val result = when (calls % 3) {
            0 -> FakeData.forecast()
            1 -> FakeData.forecast().copy(days = emptyList())
            else -> throw IOException("Error simulado")
        }
        calls++
        return result
    }

    private companion object {
        const val LOADING_DELAY_MS = 1_500L
    }
}

/** Datos de ejemplo. Los usa el repositorio falso y las @Preview de la pantalla. */
object FakeData {
    fun forecast(today: LocalDate = LocalDate.now()) = Forecast(
        locationName = "Valencia",
        current = CurrentWeather(temperature = 18.0, condition = WeatherCondition.PARTLY_CLOUDY),
        days = listOf(
            DailyForecast(today, 21.0, 12.0, 10, WeatherCondition.PARTLY_CLOUDY),
            DailyForecast(today.plusDays(1), 17.0, 11.0, 80, WeatherCondition.RAIN),
            DailyForecast(today.plusDays(2), 15.0, 9.0, 60, WeatherCondition.DRIZZLE),
            DailyForecast(today.plusDays(3), 19.0, 10.0, 5, WeatherCondition.CLEAR),
        ),
    )
}
