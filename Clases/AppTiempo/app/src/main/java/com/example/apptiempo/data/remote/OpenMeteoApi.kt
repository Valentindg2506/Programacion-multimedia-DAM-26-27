package com.example.apptiempo.data.remote

import com.example.apptiempo.data.remote.dto.ForecastResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Endpoint de previsión de Open-Meteo (gratis y sin clave).
 * Documentación: https://open-meteo.com/en/docs
 *
 * Retrofit genera la implementación de esta interfaz. Al ser `suspend`, la petición
 * se hace fuera del hilo principal sin tener que cambiar de hilo a mano.
 */
interface OpenMeteoApi {

    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        // Variables que pedimos (solo las que mostramos).
        @Query("current") current: String = "temperature_2m,weather_code",
        @Query("daily") daily: String =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max",
        // "auto": los días se cortan según la zona horaria del lugar, no en UTC.
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = FORECAST_DAYS,
    ): ForecastResponse

    companion object {
        /** Debe empezar por https: Android bloquea el tráfico en claro (http) por defecto. */
        const val BASE_URL = "https://api.open-meteo.com/"
        const val FORECAST_DAYS = 7
    }
}
