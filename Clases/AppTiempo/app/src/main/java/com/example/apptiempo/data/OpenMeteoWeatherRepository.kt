package com.example.apptiempo.data

import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.remote.OpenMeteoApi
import com.example.apptiempo.data.remote.toForecast
import com.example.apptiempo.data.remote.withNetworkErrors

/** Repositorio que pide la previsión a Open-Meteo a través de Retrofit. */
class OpenMeteoWeatherRepository(
    private val api: OpenMeteoApi,
) : WeatherRepository {

    override suspend fun getForecast(place: Place): Forecast = withNetworkErrors {
        api.getForecast(latitude = place.latitude, longitude = place.longitude)
            .toForecast(place)
    }
}
