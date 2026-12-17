package com.example.apptiempo

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.example.apptiempo.data.OpenMeteoPlaceRepository
import com.example.apptiempo.data.OpenMeteoWeatherRepository
import com.example.apptiempo.data.PlaceRepository
import com.example.apptiempo.data.WeatherRepository
import com.example.apptiempo.data.local.WeatherDatabase
import com.example.apptiempo.data.location.FusedLocationProvider
import com.example.apptiempo.data.location.LocationProvider
import com.example.apptiempo.data.preferences.UserPreferencesRepository
import com.example.apptiempo.data.remote.GeocodingApi
import com.example.apptiempo.data.remote.OpenMeteoApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Archivo de DataStore «user_prefs». `by preferencesDataStore` garantiza UNA sola instancia por proceso
 * (dos instancias sobre el mismo archivo lo corromperían).
 */
private val Context.userPreferencesDataStore by preferencesDataStore(name = "user_prefs")

/**
 * Inyección de dependencias manual: aquí se crean las piezas compartidas de la app
 * (una sola instancia de cada una) y los ViewModels las piden desde aquí.
 *
 * @param context contexto de la Application (no de una Activity, para no retenerla en memoria).
 */
class AppContainer(context: Context) {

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
                        // La URL lleva datos del usuario (dónde está, qué busca): no se escriben en Logcat.
                        redactQueryParams("latitude", "longitude", "name")
                    },
                )
            }
        }
        .build()

    private val converterFactory = json.asConverterFactory("application/json".toMediaType())

    /** Crea un Retrofit para un servidor. Ambos comparten el mismo OkHttpClient (y su configuración). */
    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(converterFactory)
        .build()

    private val openMeteoApi = retrofit(OpenMeteoApi.BASE_URL).create(OpenMeteoApi::class.java)
    private val geocodingApi = retrofit(GeocodingApi.BASE_URL).create(GeocodingApi::class.java)

    // Base de datos local: una sola instancia para toda la app (abrirla es costoso).
    private val database = WeatherDatabase.create(context)

    val weatherRepository: WeatherRepository = OpenMeteoWeatherRepository(openMeteoApi, database.weatherDao())
    val placeRepository: PlaceRepository = OpenMeteoPlaceRepository(geocodingApi)
    val locationProvider: LocationProvider = FusedLocationProvider(context)
    val userPreferencesRepository = UserPreferencesRepository(context.userPreferencesDataStore)

    private companion object {
        const val CONNECT_TIMEOUT_S = 10L
        const val READ_TIMEOUT_S = 15L
        const val WRITE_TIMEOUT_S = 10L
    }
}
