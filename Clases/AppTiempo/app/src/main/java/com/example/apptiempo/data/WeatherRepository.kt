package com.example.apptiempo.data

import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.Place

/**
 * Única puerta del ViewModel hacia los datos.
 * El ViewModel no sabe si la previsión viene de la red, de la base de datos o de datos falsos.
 */
interface WeatherRepository {
    /**
     * Devuelve la previsión del lugar.
     * @throws WeatherException con el motivo si no se ha podido obtener.
     */
    suspend fun getForecast(place: Place): Forecast
}
