package com.example.apptiempo.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.example.apptiempo.data.model.Place
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToLong

/** Da la posición actual del usuario. */
interface LocationProvider {
    /**
     * @throws LocationException si no hay permiso o no se puede obtener la posición.
     */
    suspend fun getCurrentPlace(): Place
}

/** Errores al obtener la ubicación. */
sealed class LocationException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** El permiso no está concedido (no debería pasar: la UI lo pide antes). */
    class PermissionMissing : LocationException("Sin permiso de ubicación")

    /** La ubicación del móvil está desactivada, no hay Google Play Services o no hay posición todavía. */
    class Unavailable(cause: Throwable? = null) : LocationException("Ubicación no disponible", cause)
}

/**
 * Implementación con el Fused Location Provider de Google Play Services:
 * combina GPS, Wi-Fi y red móvil y elige la fuente que gasta menos batería para la precisión pedida.
 */
class FusedLocationProvider(
    private val context: Context,
) : LocationProvider {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    override suspend fun getCurrentPlace(): Place {
        if (!hasCoarsePermission()) throw LocationException.PermissionMissing()

        // Se prueba de lo que menos gasta a lo que más:
        // 1) BALANCED: Wi-Fi y antenas, sin encender el GPS. Devuelve null si el proveedor de red está
        //    apagado (p. ej. en el emulador o con la «Precisión de la ubicación de Google» desactivada).
        // 2) La última posición conocida por el sistema, si hay alguna.
        // 3) HIGH_ACCURACY: puede usar el GPS. Con el permiso COARSE, Android igualmente la reduce a ~1-3 km.
        val location = currentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
            ?: lastKnownLocation()
            ?: currentLocation(Priority.PRIORITY_HIGH_ACCURACY)
            // null: la ubicación del sistema está desactivada o no hay ninguna posición.
            ?: throw LocationException.Unavailable()

        // Para el tiempo basta con 2 decimales (~1 km). Menos precisión = menos datos personales enviados.
        return Place(
            name = "",
            latitude = location.latitude.roundTo2Decimals(),
            longitude = location.longitude.roundTo2Decimals(),
            isCurrentLocation = true,
        )
    }

    // El permiso se comprueba en getCurrentPlace() antes de llamar a estas funciones;
    // lint no lo detecta por estar en otra función.
    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(priority: Int): Location? {
        val cancellation = CancellationTokenSource()
        return suspendCancellableCoroutine { continuation ->
            client.getCurrentLocation(priority, cancellation.token)
                .addOnSuccessListener { continuation.resume(it) }
                .addOnFailureListener { continuation.resumeWithException(LocationException.Unavailable(it)) }
            // Si la corrutina se cancela (p. ej. se cierra la pantalla), se cancela también la petición.
            continuation.invokeOnCancellation { cancellation.cancel() }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun lastKnownLocation(): Location? = suspendCancellableCoroutine { continuation ->
        client.lastLocation
            .addOnSuccessListener { continuation.resume(it) }
            .addOnFailureListener { continuation.resume(null) } // sin última posición: se sigue probando
    }

    private fun hasCoarsePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun Double.roundTo2Decimals(): Double = (this * 100).roundToLong() / 100.0
}
