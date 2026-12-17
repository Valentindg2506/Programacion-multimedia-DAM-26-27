package com.example.apptiempo.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.apptiempo.WeatherApplication
import com.example.apptiempo.data.WeatherException
import com.example.apptiempo.data.WeatherRepository
import com.example.apptiempo.data.model.Place
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Guarda el estado de la pantalla del tiempo.
 * Sobrevive a los cambios de configuración (girar, cambiar idioma), así que el estado no se pierde.
 */
class WeatherViewModel(
    private val repository: WeatherRepository,
) : ViewModel() {

    // Privado y mutable dentro; público y de solo lectura fuera.
    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    // De momento, coordenadas fijas. En el paso 4 vendrán de la ubicación o de una búsqueda.
    private val place = Place.DEFAULT

    init {
        loadForecast()
    }

    /**
     * Pide la previsión. Se usa al arrancar, al pulsar «Reintentar» y al pulsar «Actualizar».
     * Siempre pasa primero por «cargando», también al reintentar tras un error.
     */
    fun loadForecast() {
        loadJob?.cancel() // si ya había una petición en curso, se descarta
        _uiState.value = WeatherUiState.Loading
        loadJob = viewModelScope.launch {
            _uiState.value = try {
                val forecast = repository.getForecast(place)
                if (forecast.days.isEmpty()) {
                    WeatherUiState.Empty
                } else {
                    WeatherUiState.Success(forecast)
                }
            } catch (e: WeatherException) {
                // Solo se capturan los errores que el repositorio sabe explicar, cada uno con su tipo.
                e.toUiError()
            }
        }
    }

    /** Traduce el error de datos a un error de pantalla. El `when` es exhaustivo: si se añade un caso, no compila. */
    private fun WeatherException.toUiError(): WeatherUiState.Error = when (this) {
        is WeatherException.NoConnection -> WeatherUiState.Error(ErrorType.NO_CONNECTION)
        is WeatherException.Timeout -> WeatherUiState.Error(ErrorType.TIMEOUT)
        is WeatherException.Server -> WeatherUiState.Error(ErrorType.SERVER, httpCode = code)
        is WeatherException.MalformedResponse -> WeatherUiState.Error(ErrorType.MALFORMED_RESPONSE)
        is WeatherException.Network -> WeatherUiState.Error(ErrorType.NETWORK)
    }

    companion object {
        /** Crea el ViewModel pasándole el repositorio del AppContainer. */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as WeatherApplication
                WeatherViewModel(app.container.weatherRepository)
            }
        }
    }
}
