package com.example.apptiempo.data

import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.remote.OpenMeteoApi
import com.example.apptiempo.data.remote.toForecast
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

/** Repositorio que pide la previsión a Open-Meteo a través de Retrofit. */
class OpenMeteoWeatherRepository(
    private val api: OpenMeteoApi,
) : WeatherRepository {

    override suspend fun getForecast(place: Place): Forecast {
        try {
            val response = api.getForecast(latitude = place.latitude, longitude = place.longitude)
            return response.toForecast(locationName = place.name)
        } catch (e: HttpException) {
            // El servidor ha respondido con un código de error (4xx/5xx).
            throw IOException("Respuesta HTTP ${e.code()}", e)
        } catch (e: SerializationException) {
            // El JSON no tiene la forma esperada.
            throw IOException("Respuesta mal formada", e)
        }
        // Los errores de conexión ya son IOException y suben tal cual.
        // En el paso 3 cada caso tendrá su propio tipo y su mensaje.
    }
}
