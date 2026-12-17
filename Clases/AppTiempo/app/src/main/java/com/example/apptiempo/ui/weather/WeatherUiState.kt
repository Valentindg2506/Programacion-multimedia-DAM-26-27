package com.example.apptiempo.ui.weather

import com.example.apptiempo.data.model.Forecast

/** Los cuatro estados posibles de la pantalla. La UI dibuja uno u otro según el que llegue. */
sealed interface WeatherUiState {
    /** Pidiendo los datos. */
    data object Loading : WeatherUiState

    /** Hay previsión que mostrar. */
    data class Success(val forecast: Forecast) : WeatherUiState

    /**
     * Algo ha fallado. Se guarda el tipo de error, no el texto: el texto lo elige la UI desde strings.xml.
     * @param httpCode solo para [ErrorType.SERVER]: el código HTTP que devolvió el servidor.
     */
    data class Error(val type: ErrorType, val httpCode: Int? = null) : WeatherUiState

    /** La respuesta ha llegado bien pero no trae días de previsión. */
    data object Empty : WeatherUiState
}

/** Tipos de error que ve el usuario, cada uno con su mensaje en strings.xml. */
enum class ErrorType {
    NO_CONNECTION,
    TIMEOUT,
    SERVER,
    MALFORMED_RESPONSE,
    NETWORK,
}
