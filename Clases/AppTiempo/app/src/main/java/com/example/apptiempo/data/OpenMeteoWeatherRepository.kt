package com.example.apptiempo.data

import com.example.apptiempo.data.local.RainAlertEntity
import com.example.apptiempo.data.local.WeatherDao
import com.example.apptiempo.data.local.toEntity
import com.example.apptiempo.data.local.toForecast
import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.remote.OpenMeteoApi
import com.example.apptiempo.data.remote.toForecast
import com.example.apptiempo.data.remote.withNetworkErrors
import kotlinx.serialization.SerializationException
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Repositorio que pide la previsión a Open-Meteo (Retrofit) y guarda la última en Room.
 */
class OpenMeteoWeatherRepository(
    private val api: OpenMeteoApi,
    private val dao: WeatherDao,
) : WeatherRepository {

    override suspend fun getForecast(place: Place): Forecast {
        val forecast = withNetworkErrors {
            api.getForecast(latitude = place.latitude, longitude = place.longitude)
                .toForecast(place)
        }
        // Solo se guarda si ha llegado bien: un error nunca borra la última previsión buena.
        dao.saveForecast(forecast.toEntity())
        return forecast
    }

    override suspend fun getCachedForecast(): Forecast? = try {
        dao.getCachedForecast()?.toForecast()
    } catch (e: SerializationException) {
        null // JSON de los días dañado: se ignora la caché y se tira de la red
    } catch (e: DateTimeParseException) {
        null
    }

    override suspend fun wasRainAlertSentFor(date: LocalDate): Boolean =
        dao.getRainAlert()?.notifiedForDate == date.toString()

    override suspend fun markRainAlertSent(date: LocalDate) {
        dao.saveRainAlert(RainAlertEntity(notifiedForDate = date.toString()))
    }
}
