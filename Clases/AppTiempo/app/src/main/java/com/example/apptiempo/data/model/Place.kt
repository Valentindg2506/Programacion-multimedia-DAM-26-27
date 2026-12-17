package com.example.apptiempo.data.model

/** Un lugar para el que se pide la previsión. */
data class Place(
    val name: String,
    val latitude: Double,
    val longitude: Double,
) {
    companion object {
        /** Coordenadas fijas hasta el paso 4, en el que se usará la ubicación del usuario. */
        val DEFAULT = Place(name = "Valencia", latitude = 39.47, longitude = -0.38)
    }
}
