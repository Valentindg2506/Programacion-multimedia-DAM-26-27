package com.example.apptiempo

import com.example.apptiempo.data.OpenMeteoWeatherRepository
import com.example.apptiempo.data.WeatherRepository
import com.example.apptiempo.data.remote.OpenMeteoApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Inyección de dependencias manual: aquí se crean las piezas compartidas de la app
 * (una sola instancia de cada una) y los ViewModels las piden desde aquí.
 */
class AppContainer {

    // Ignora los campos del JSON que no estén en los DTO (p. ej. "generationtime_ms").
    private val json = Json { ignoreUnknownKeys = true }

    // Cliente HTTP. En el paso 3 se le configuran tiempos de espera y logs.
    private val okHttpClient = OkHttpClient.Builder().build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(OpenMeteoApi.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private val openMeteoApi: OpenMeteoApi = retrofit.create(OpenMeteoApi::class.java)

    val weatherRepository: WeatherRepository = OpenMeteoWeatherRepository(openMeteoApi)
}
