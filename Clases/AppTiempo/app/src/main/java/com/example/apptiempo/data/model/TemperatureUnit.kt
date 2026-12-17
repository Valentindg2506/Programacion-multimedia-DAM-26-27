package com.example.apptiempo.data.model

import kotlin.math.roundToInt

/** Unidad en la que el usuario quiere ver las temperaturas. Los datos se guardan siempre en °C. */
enum class TemperatureUnit {
    CELSIUS,
    FAHRENHEIT,
}

/** Convierte una temperatura en °C a la unidad elegida y la redondea para mostrarla. */
fun Double.toUnit(unit: TemperatureUnit): Int = when (unit) {
    TemperatureUnit.CELSIUS -> this
    TemperatureUnit.FAHRENHEIT -> this * 9 / 5 + 32
}.roundToInt()
