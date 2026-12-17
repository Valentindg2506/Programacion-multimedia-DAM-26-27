package com.example.apptiempo.data.local

import com.example.apptiempo.data.model.CurrentWeather
import com.example.apptiempo.data.model.DailyForecast
import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.model.WeatherCondition
import java.time.Instant
import java.time.LocalDate

/** Modelo de la app → fila de la base de datos. */
fun Forecast.toEntity() = CachedForecastEntity(
    placeName = place.name,
    latitude = place.latitude,
    longitude = place.longitude,
    region = place.region,
    isCurrentLocation = place.isCurrentLocation,
    currentTemperature = current.temperature,
    currentCondition = current.condition.name,
    days = days.map { day ->
        CachedDay(
            date = day.date.toString(),
            maxTemperature = day.maxTemperature,
            minTemperature = day.minTemperature,
            rainProbability = day.rainProbability,
            condition = day.condition.name,
        )
    },
    updatedAtMillis = updatedAt.toEpochMilli(),
)

/** Fila de la base de datos → modelo de la app. */
fun CachedForecastEntity.toForecast() = Forecast(
    place = Place(
        name = placeName,
        latitude = latitude,
        longitude = longitude,
        region = region,
        isCurrentLocation = isCurrentLocation,
    ),
    current = CurrentWeather(
        temperature = currentTemperature,
        condition = conditionFromName(currentCondition),
    ),
    days = days.map { day ->
        DailyForecast(
            date = LocalDate.parse(day.date),
            maxTemperature = day.maxTemperature,
            minTemperature = day.minTemperature,
            rainProbability = day.rainProbability,
            condition = conditionFromName(day.condition),
        )
    },
    updatedAt = Instant.ofEpochMilli(updatedAtMillis),
)

/** Si una versión futura de la app quita un valor del enum, la fila vieja no rompe la lectura. */
private fun conditionFromName(name: String): WeatherCondition =
    WeatherCondition.entries.firstOrNull { it.name == name } ?: WeatherCondition.CLOUDY
