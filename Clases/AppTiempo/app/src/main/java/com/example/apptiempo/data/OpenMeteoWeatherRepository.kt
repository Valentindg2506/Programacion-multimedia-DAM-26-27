package com.example.apptiempo.data

import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.remote.OpenMeteoApi
import com.example.apptiempo.data.remote.toForecast
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Repositorio que pide la previsión a Open-Meteo a través de Retrofit. */
class OpenMeteoWeatherRepository(
    private val api: OpenMeteoApi,
) : WeatherRepository {

    override suspend fun getForecast(place: Place): Forecast {
        try {
            val response = api.getForecast(latitude = place.latitude, longitude = place.longitude)
            return response.toForecast(locationName = place.name)
        } catch (e: UnknownHostException) {
            // No se puede resolver "api.open-meteo.com": no hay red (modo avión) o no hay DNS.
            throw WeatherException.NoConnection(e)
        } catch (e: ConnectException) {
            // No se puede abrir la conexión con el servidor.
            throw WeatherException.NoConnection(e)
        } catch (e: SocketTimeoutException) {
            // Se ha superado alguno de los tiempos de espera de OkHttp.
            // Va antes que IOException porque es una subclase suya.
            throw WeatherException.Timeout(e)
        } catch (e: HttpException) {
            // Retrofit la lanza cuando el código HTTP no es 2xx.
            throw WeatherException.Server(e.code(), e)
        } catch (e: SerializationException) {
            // El JSON no encaja con los DTO (falta un campo, tipo distinto, listas de distinto tamaño…).
            throw WeatherException.MalformedResponse(e)
        } catch (e: IOException) {
            // Cualquier otro fallo de red: conexión cortada, error SSL, http bloqueado por Android…
            throw WeatherException.Network(e)
        }
    }
}
