package com.example.apptiempo.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Tabla `cached_forecast`: guarda la ÚLTIMA previsión descargada, para mostrarla al abrir la app
 * sin esperar a la red (o sin red). Solo hay una fila: su id siempre es [SINGLE_ROW_ID].
 */
@Entity(tableName = "cached_forecast")
data class CachedForecastEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    // Lugar
    val placeName: String,
    val latitude: Double,
    val longitude: Double,
    val region: String,
    val isCurrentLocation: Boolean,
    // Tiempo actual
    val currentTemperature: Double,
    /** Nombre del enum WeatherCondition («RAIN», «CLEAR»…). */
    val currentCondition: String,
    /** Los días se guardan como texto JSON en una sola columna (ver [Converters]). */
    val days: List<CachedDay>,
    /** Momento de la descarga, en milisegundos desde 1970 (UTC). */
    val updatedAtMillis: Long,
) {
    companion object {
        const val SINGLE_ROW_ID = 0
    }
}

/** Un día de la previsión guardada. Es @Serializable para poder convertirlo a JSON. */
@Serializable
data class CachedDay(
    /** Fecha ISO, «2026-12-18». */
    val date: String,
    val maxTemperature: Double,
    val minTemperature: Double,
    val rainProbability: Int?,
    val condition: String,
)

/**
 * Tabla `rain_alert`: el día para el que ya se avisó de lluvia.
 * Así el worker no repite la misma notificación cada vez que se ejecuta.
 */
@Entity(tableName = "rain_alert")
data class RainAlertEntity(
    @PrimaryKey val id: Int = CachedForecastEntity.SINGLE_ROW_ID,
    /** Fecha ISO del día de lluvia avisado. */
    val notifiedForDate: String,
)
