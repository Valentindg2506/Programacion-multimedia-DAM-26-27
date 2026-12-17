package com.example.apptiempo.ui.sensors

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.roundToInt

/** SensorManager del sistema (o null si no lo hay). */
@Composable
private fun rememberSensorManager(): SensorManager? {
    val context = LocalContext.current
    return remember(context) { context.getSystemService(SensorManager::class.java) }
}

/** true si el móvil tiene acelerómetro (para mostrar o no «Agita para actualizar»). */
@Composable
fun hasAccelerometer(): Boolean =
    rememberSensorManager()?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

/**
 * Escucha el acelerómetro mientras la pantalla está visible y llama a [onShake] en cada sacudida.
 *
 * LifecycleResumeEffect: el listener se registra en ON_RESUME (la pantalla se muestra) y se quita
 * en ON_PAUSE (la app pasa a segundo plano, se apaga la pantalla o se sale). Así no gasta batería
 * leyendo el sensor cuando nadie mira la pantalla.
 */
@Composable
fun ShakeEffect(onShake: () -> Unit) {
    val sensorManager = rememberSensorManager() ?: return
    val accelerometer = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    } ?: return // sin acelerómetro no se hace nada: queda el botón «Actualizar»

    // rememberUpdatedState: el listener siempre llama a la versión más reciente de onShake
    // sin tener que volver a registrarse cada vez que cambia.
    val currentOnShake by rememberUpdatedState(onShake)
    // El detector se recuerda entre recomposiciones para no perder la hora de la última sacudida.
    val detector = remember { ShakeDetector() }

    LifecycleResumeEffect(sensorManager, accelerometer) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                // event.timestamp viene en nanosegundos.
                if (detector.isShake(x, y, z, event.timestamp / 1_000_000)) currentOnShake()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        // SENSOR_DELAY_UI: ~16 lecturas por segundo, suficiente para una sacudida y gasta poco.
        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)

        onPauseOrDispose { sensorManager.unregisterListener(listener) }
    }
}

/**
 * Presión atmosférica del barómetro del móvil, en hPa, o null si no tiene barómetro.
 * Igual que el acelerómetro, solo se lee mientras la pantalla está visible.
 */
@Composable
fun rememberPressureHpa(): Int? {
    val sensorManager = rememberSensorManager() ?: return null
    val barometer = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)
    } ?: return null

    // Se guarda redondeado: si cambia en décimas no se vuelve a dibujar la pantalla.
    var pressure by remember { mutableStateOf<Int?>(null) }

    LifecycleResumeEffect(sensorManager, barometer) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                pressure = event.values[0].roundToInt()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, barometer, SensorManager.SENSOR_DELAY_NORMAL)
        onPauseOrDispose { sensorManager.unregisterListener(listener) }
    }
    return pressure
}
