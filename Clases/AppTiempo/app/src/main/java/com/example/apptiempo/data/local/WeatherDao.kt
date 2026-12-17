package com.example.apptiempo.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

/**
 * Consultas a la base de datos. Room genera la implementación (con KSP) al compilar
 * y comprueba el SQL: si una consulta está mal escrita, no compila.
 * Las funciones son `suspend`: Room las ejecuta fuera del hilo principal.
 */
@Dao
interface WeatherDao {

    @Query("SELECT * FROM cached_forecast WHERE id = ${CachedForecastEntity.SINGLE_ROW_ID}")
    suspend fun getCachedForecast(): CachedForecastEntity?

    /** Inserta la fila o la sustituye si ya existe (siempre es la misma: id 0). */
    @Upsert
    suspend fun saveForecast(forecast: CachedForecastEntity)

    @Query("SELECT * FROM rain_alert WHERE id = ${CachedForecastEntity.SINGLE_ROW_ID}")
    suspend fun getRainAlert(): RainAlertEntity?

    @Upsert
    suspend fun saveRainAlert(alert: RainAlertEntity)
}
