package com.example.apptiempo.ui.weather

import com.example.apptiempo.data.model.Place

/** Estado del buscador de ciudades. */
data class SearchUiState(
    /** Lo que ha escrito el usuario. Vive en el ViewModel para no perderlo al girar. */
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<Place> = emptyList(),
    val error: SearchError? = null,
)

/** Por qué no se ha podido buscar. Cada uno tiene su mensaje en strings.xml. */
enum class SearchError {
    EMPTY,
    TOO_SHORT,
    TOO_LONG,
    INVALID_CHARACTERS,
    NO_RESULTS,
    NETWORK,
}

/** Estado del botón «Usar mi ubicación». */
data class LocationUiState(
    val isLocating: Boolean = false,
    val message: LocationMessage? = null,
)

/** Avisos sobre la ubicación que se muestran bajo el botón. */
enum class LocationMessage {
    /** El usuario ha dicho que no: puede buscar una ciudad. */
    PERMISSION_DENIED,

    /** Lo ha denegado dos veces: Android ya no vuelve a preguntar; solo se puede activar en Ajustes. */
    PERMISSION_PERMANENTLY_DENIED,

    /** Hay permiso, pero no hay posición (ubicación del móvil apagada, sin Play Services…). */
    UNAVAILABLE,
}

/** Límites del texto de búsqueda. */
const val MIN_QUERY_LENGTH = 2
const val MAX_QUERY_LENGTH = 50

// Letras de cualquier idioma (incluye tildes y ñ), espacios, guion, apóstrofo y punto: "L'Alcúdia", "St. Louis".
private val VALID_QUERY = Regex("""^[\p{L}\p{M} .'\-]+$""")

/**
 * Valida el texto de búsqueda ANTES de llamar a la API: así no se hacen peticiones inútiles
 * y el usuario sabe enseguida qué corregir.
 * @return el error, o null si el texto es válido.
 */
fun validateCityQuery(raw: String): SearchError? {
    val query = raw.trim()
    return when {
        query.isEmpty() -> SearchError.EMPTY
        query.length < MIN_QUERY_LENGTH -> SearchError.TOO_SHORT
        query.length > MAX_QUERY_LENGTH -> SearchError.TOO_LONG
        !VALID_QUERY.matches(query) -> SearchError.INVALID_CHARACTERS
        else -> null
    }
}
