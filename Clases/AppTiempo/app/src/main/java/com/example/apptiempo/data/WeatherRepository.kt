package com.example.apptiempo.data

import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.Place
import java.time.LocalDate

/**
 * Única puerta del ViewModel (y del worker) hacia los datos.
 * No saben si la previsión viene de la red o de la base de datos.
 */
interface WeatherRepository {
    /**
     * Descarga la previsión del lugar y la guarda como «última previsión».
     * @throws WeatherException con el motivo si no se ha podido obtener.
     */
    suspend fun getForecast(place: Place): Forecast

    /** La última previsión guardada (sin usar la red), o null si no hay ninguna. */
    suspend fun getCachedForecast(): Forecast?

    /** true si ya se avisó de lluvia para ese día. */
    suspend fun wasRainAlertSentFor(date: LocalDate): Boolean

    /** Apunta que ya se avisó de lluvia para ese día. */
    suspend fun markRainAlertSent(date: LocalDate)
}
