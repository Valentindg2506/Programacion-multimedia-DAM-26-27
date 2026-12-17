package com.example.apptiempo

import com.example.apptiempo.data.OpenMeteoWeatherRepository
import com.example.apptiempo.data.WeatherRepository
import com.example.apptiempo.data.remote.OpenMeteoApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Inyección de dependencias manual: aquí se crean las piezas compartidas de la app
 * (una sola instancia de cada una) y los ViewModels las piden desde aquí.
 */
class AppContainer {

    // Ignora los campos del JSON que no estén en los DTO (p. ej. "generationtime_ms").
    private val json = Json { ignoreUnknownKeys = true }

    private val okHttpClient = OkHttpClient.Builder()
        // Tiempos de espera: si se superan, OkHttp lanza SocketTimeoutException.
        .connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS) // abrir la conexión con el servidor
        .readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS)       // esperar datos de la respuesta
        .writeTimeout(WRITE_TIMEOUT_S, TimeUnit.SECONDS)     // enviar la petición
        .apply {
            // Logs de red solo en las compilaciones de depuración. En release no se añade el interceptor.
            if (BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC // método, URL, código y tiempo
                        // La URL lleva las coordenadas del usuario: no se escriben en Logcat.
                        redactQueryParams("latitude", "longitude")
                    },
                )
            }
        }
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(OpenMeteoApi.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private val openMeteoApi: OpenMeteoApi = retrofit.create(OpenMeteoApi::class.java)

    val weatherRepository: WeatherRepository = OpenMeteoWeatherRepository(openMeteoApi)

    private companion object {
        const val CONNECT_TIMEOUT_S = 10L
        const val READ_TIMEOUT_S = 15L
        const val WRITE_TIMEOUT_S = 10L
    }
}
