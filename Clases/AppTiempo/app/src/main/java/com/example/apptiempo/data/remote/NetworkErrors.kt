package com.example.apptiempo.data.remote

import com.example.apptiempo.data.WeatherException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Ejecuta una llamada de red y convierte las excepciones de Retrofit/OkHttp/JSON en [WeatherException].
 * La usan todos los repositorios de red, para tratar los errores igual en toda la app.
 *
 * El orden de los catch importa: las subclases de IOException van antes que IOException.
 */
suspend fun <T> withNetworkErrors(call: suspend () -> T): T {
    try {
        return call()
    } catch (e: UnknownHostException) {
        // No se puede resolver el servidor: no hay red (modo avión) o no hay DNS.
        throw WeatherException.NoConnection(e)
    } catch (e: ConnectException) {
        // No se puede abrir la conexión con el servidor.
        throw WeatherException.NoConnection(e)
    } catch (e: SocketTimeoutException) {
        // Se ha superado alguno de los tiempos de espera de OkHttp.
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
