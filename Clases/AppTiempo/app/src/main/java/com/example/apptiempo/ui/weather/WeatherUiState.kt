package com.example.apptiempo.ui.weather

import com.example.apptiempo.data.model.Forecast

/** Los cuatro estados posibles de la pantalla. La UI dibuja uno u otro según el que llegue. */
sealed interface WeatherUiState {
    /** Pidiendo los datos. */
    data object Loading : WeatherUiState

    /** Hay previsión que mostrar. */
    data class Success(val forecast: Forecast) : WeatherUiState

    /** Algo ha fallado. Se guarda el tipo de error, no el texto: el texto lo elige la UI desde strings.xml. */
    data class Error(val type: ErrorType) : WeatherUiState

    /** La respuesta ha llegado bien pero no trae días de previsión. */
    data object Empty : WeatherUiState
}

/** Tipos de error. En el paso 3 se separan sin conexión, tiempo agotado, servidor y respuesta mal formada. */
enum class ErrorType {
    UNKNOWN,
}
