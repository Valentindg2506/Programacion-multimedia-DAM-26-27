package com.example.apptiempo.data

/**
 * Errores que puede lanzar el repositorio. Son nuestros, no de Retrofit ni de OkHttp:
 * así el ViewModel distingue cada caso sin conocer las librerías de red.
 */
sealed class WeatherException(message: String, cause: Throwable?) : Exception(message, cause) {

    /** No hay red o no se puede resolver el servidor (modo avión, sin Wi-Fi ni datos). */
    class NoConnection(cause: Throwable) : WeatherException("Sin conexión", cause)

    /** El servidor no ha contestado a tiempo. */
    class Timeout(cause: Throwable) : WeatherException("Tiempo de espera agotado", cause)

    /** El servidor ha contestado con un código de error HTTP (4xx o 5xx). */
    class Server(val code: Int, cause: Throwable) : WeatherException("Error HTTP $code", cause)

    /** Ha llegado una respuesta, pero no tiene la forma que esperamos. */
    class MalformedResponse(cause: Throwable) : WeatherException("Respuesta mal formada", cause)

    /** Otro fallo de red: conexión cortada, problema de certificado, tráfico http bloqueado… */
    class Network(cause: Throwable) : WeatherException("Error de red", cause)
}
