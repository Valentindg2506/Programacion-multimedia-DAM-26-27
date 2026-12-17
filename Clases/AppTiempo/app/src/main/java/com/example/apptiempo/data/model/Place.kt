package com.example.apptiempo.data.model

/** Un lugar para el que se pide la previsión. */
data class Place(
    /** Nombre de la ciudad. Vacío si es la ubicación del usuario (la UI muestra «Mi ubicación»). */
    val name: String,
    val latitude: Double,
    val longitude: Double,
    /** Región y país, para distinguir ciudades con el mismo nombre (p. ej. «Comunidad Valenciana, España»). */
    val region: String = "",
    /** true si las coordenadas vienen del GPS/red del móvil y no de una búsqueda. */
    val isCurrentLocation: Boolean = false,
) {
    companion object {
        /** Lugar al abrir la app, hasta que el usuario busque una ciudad o use su ubicación. */
        val DEFAULT = Place(
            name = "Valencia",
            latitude = 39.47,
            longitude = -0.38,
            region = "Comunidad Valenciana, España",
        )
    }
}
