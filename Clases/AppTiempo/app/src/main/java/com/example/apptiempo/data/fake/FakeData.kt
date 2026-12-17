package com.example.apptiempo.data.fake

import com.example.apptiempo.data.model.CurrentWeather
import com.example.apptiempo.data.model.DailyForecast
import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.model.WeatherCondition
import java.time.Instant
import java.time.LocalDate

/** Datos de ejemplo para las @Preview de la pantalla (la app ya usa datos reales). */
object FakeData {
    fun forecast(today: LocalDate = LocalDate.now()) = Forecast(
        place = Place.DEFAULT,
        current = CurrentWeather(temperature = 18.0, condition = WeatherCondition.PARTLY_CLOUDY),
        days = listOf(
            DailyForecast(today, 21.0, 12.0, 10, WeatherCondition.PARTLY_CLOUDY),
            DailyForecast(today.plusDays(1), 17.0, 11.0, 80, WeatherCondition.RAIN),
            DailyForecast(today.plusDays(2), 15.0, 9.0, 60, WeatherCondition.DRIZZLE),
            DailyForecast(today.plusDays(3), 19.0, 10.0, null, WeatherCondition.CLEAR),
            DailyForecast(today.plusDays(4), 8.0, 2.0, 40, WeatherCondition.SNOW),
            DailyForecast(today.plusDays(5), 16.0, 9.0, 90, WeatherCondition.STORM),
            DailyForecast(today.plusDays(6), 14.0, 8.0, 0, WeatherCondition.FOG),
        ),
        updatedAt = Instant.now(),
    )
}
