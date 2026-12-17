package com.example.apptiempo.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.apptiempo.BuildConfig
import com.example.apptiempo.WeatherApplication
import com.example.apptiempo.data.WeatherException
import com.example.apptiempo.data.model.DailyForecast
import com.example.apptiempo.data.model.Forecast
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Tarea en segundo plano: descarga la previsión del último lugar consultado y,
 * si mañana va a llover, lanza una notificación. Funciona aunque la app esté cerrada:
 * WorkManager la ejecuta cuando toca (y la vuelve a programar tras reiniciar el móvil).
 *
 * No usa la ubicación en segundo plano (necesitaría ACCESS_BACKGROUND_LOCATION):
 * usa las coordenadas de la última previsión guardada en Room.
 */
class RainCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as WeatherApplication).container
        val repository = container.weatherRepository

        // El último lugar elegido (DataStore) o, si no hay, el de la última previsión guardada.
        // Si nunca se ha abierto la app no sabemos de qué lugar avisar.
        val lastPlace = container.userPreferencesRepository.preferences.first().lastPlace
            ?: repository.getCachedForecast()?.place
            ?: return Result.success()

        val forecast = try {
            // De paso, actualiza la caché: al abrir la app se verá una previsión reciente.
            repository.getForecast(lastPlace)
        } catch (e: WeatherException) {
            return when (e) {
                // Problemas pasajeros de red: que WorkManager lo reintente más tarde.
                is WeatherException.NoConnection,
                is WeatherException.Timeout,
                is WeatherException.Network,
                -> Result.retry()
                // Error del servidor o respuesta rara: no insistir hasta la próxima ejecución.
                is WeatherException.Server,
                is WeatherException.MalformedResponse,
                -> Result.failure()
            }
        }

        val rainyTomorrow = tomorrowIfRainy(forecast) ?: return Result.success()
        if (repository.wasRainAlertSentFor(rainyTomorrow.date)) return Result.success() // ya avisado

        val shown = RainNotifier.show(applicationContext, forecast.place, rainyTomorrow.rainProbability ?: 0)
        if (shown) repository.markRainAlertSent(rainyTomorrow.date)
        return Result.success()
    }

    companion object {
        /** Probabilidad de lluvia (%) a partir de la cual se avisa. */
        const val RAIN_THRESHOLD = 70

        private const val UNIQUE_WORK_NAME = "rain_check"

        /**
         * Cada cuánto se comprueba. WorkManager no permite menos de 15 minutos en tareas periódicas.
         * En debug 15 min para poder probarlo; en release cada 3 horas, que basta para un aviso de mañana.
         */
        private val INTERVAL_MINUTES = if (BuildConfig.DEBUG) 15L else 180L

        /** Mañana (el segundo día de la lista) si su probabilidad de lluvia llega al umbral; si no, null. */
        fun tomorrowIfRainy(forecast: Forecast): DailyForecast? {
            val tomorrow = forecast.days.getOrNull(1) ?: return null
            val rain = tomorrow.rainProbability ?: return null
            return tomorrow.takeIf { rain >= RAIN_THRESHOLD }
        }

        /**
         * Programa la tarea periódica. Se puede llamar cada vez que se abre la app:
         * con un nombre único y la política KEEP, si ya estaba programada no se duplica ni se reinicia.
         */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RainCheckWorker>(INTERVAL_MINUTES, TimeUnit.MINUTES)
                // Solo se ejecuta con conexión: sin red no tiene sentido (y no gasta batería intentándolo).
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
