package com.example.apptiempo.data

import com.example.apptiempo.data.model.Forecast

/**
 * Única puerta del ViewModel hacia los datos.
 * El ViewModel no sabe si la previsión viene de datos falsos, de la red o de la base de datos.
 */
interface WeatherRepository {
    /**
     * Devuelve la previsión.
     * @throws java.io.IOException si no se ha podido obtener.
     */
    suspend fun getForecast(): Forecast
}
