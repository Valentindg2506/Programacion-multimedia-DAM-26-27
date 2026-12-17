package com.example.apptiempo.ui.sensors

import kotlin.math.sqrt

/**
 * Decide si una lectura del acelerómetro es una sacudida.
 *
 * No depende de Android (recibe los números sueltos), así que se puede probar sin móvil.
 *
 * @param thresholdG fuerza mínima, en «g», para contar como sacudida. En reposo el móvil marca 1 g
 *   (la gravedad); andar o dejarlo en la mesa da 1,2-1,5 g; una sacudida fuerte pasa de 2,5 g.
 * @param minIntervalMs tiempo mínimo entre dos sacudidas. Una sacudida dura ~0,5-1 s y en ese tiempo
 *   llegan muchas lecturas por encima del umbral: sin este tiempo se recargaría varias veces.
 */
class ShakeDetector(
    private val thresholdG: Float = SHAKE_THRESHOLD_G,
    private val minIntervalMs: Long = MIN_TIME_BETWEEN_SHAKES_MS,
) {
    private var lastShakeMs: Long? = null

    /**
     * @param x aceleración en el eje X, en m/s² (incluye la gravedad). Igual Y y Z.
     * @param timestampMs momento de la lectura, en milisegundos.
     * @return true si es una sacudida nueva (y no un rebote de la anterior).
     */
    fun isShake(x: Float, y: Float, z: Float, timestampMs: Long): Boolean {
        // Módulo del vector aceleración dividido entre la gravedad: 1 g en reposo, sea cual sea la orientación.
        val gForce = sqrt(x * x + y * y + z * z) / GRAVITY_EARTH
        if (gForce < thresholdG) return false

        val last = lastShakeMs
        if (last != null && timestampMs - last < minIntervalMs) return false

        lastShakeMs = timestampMs
        return true
    }

    companion object {
        const val SHAKE_THRESHOLD_G = 2.5f
        const val MIN_TIME_BETWEEN_SHAKES_MS = 1_000L

        // Igual que SensorManager.GRAVITY_EARTH, copiado para no depender de Android.
        private const val GRAVITY_EARTH = 9.80665f
    }
}
