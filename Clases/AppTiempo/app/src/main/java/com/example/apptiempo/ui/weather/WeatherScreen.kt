package com.example.apptiempo.ui.weather

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apptiempo.R
import com.example.apptiempo.data.fake.FakeData
import com.example.apptiempo.data.model.DailyForecast
import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.WeatherCondition
import com.example.apptiempo.ui.theme.AppTiempoTheme
import java.time.format.TextStyle
import kotlin.math.roundToInt

/**
 * Pantalla con estado: obtiene el ViewModel y le pasa el estado a [WeatherContent].
 */
@Composable
fun WeatherScreen(
    viewModel: WeatherViewModel = viewModel(factory = WeatherViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WeatherContent(
        uiState = uiState,
        onRetry = viewModel::loadForecast,
    )
}

/**
 * Pantalla sin estado: solo dibuja lo que recibe. Así se puede previsualizar cada estado.
 */
@Composable
fun WeatherContent(
    uiState: WeatherUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState) {
                WeatherUiState.Loading -> LoadingState()
                is WeatherUiState.Success -> ForecastContent(uiState.forecast, onRefresh = onRetry)
                is WeatherUiState.Error -> MessageState(
                    message = stringResource(uiState.type.messageRes()),
                    onRetry = onRetry,
                )
                WeatherUiState.Empty -> MessageState(
                    message = stringResource(R.string.empty_forecast),
                    onRetry = onRetry,
                )
            }
        }
    }
}

@Composable
private fun LoadingState() {
    val description = stringResource(R.string.loading_forecast)
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = description },
        )
        Spacer(Modifier.height(16.dp))
        Text(text = description, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Sirve para el estado de error y para el vacío: un mensaje y el botón «Reintentar». */
@Composable
private fun MessageState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
private fun ForecastContent(forecast: Forecast, onRefresh: () -> Unit) {
    // LazyColumn: si el móvil está en horizontal y no cabe, se puede desplazar.
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { CurrentWeatherHeader(forecast) }
        item {
            Text(
                text = stringResource(R.string.next_days),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        itemsIndexed(forecast.days) { index, day ->
            DayRow(day = day, isToday = index == 0)
        }
        item {
            TextButton(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.refresh))
            }
        }
    }
}

@Composable
private fun CurrentWeatherHeader(forecast: Forecast) {
    Column {
        Text(
            text = forecast.locationName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.temperature_degrees, forecast.current.temperature.roundToInt()),
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
            )
            // Icono provisional: un sol. En el paso 2 cada estado del cielo tendrá su icono.
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(MaterialTheme.colorScheme.tertiary, CircleShape),
            )
        }
        Text(
            text = stringResource(forecast.current.condition.labelRes()),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DayRow(day: DailyForecast, isToday: Boolean) {
    // Se lee el idioma de la configuración actual: si el usuario lo cambia, el nombre del día se traduce.
    val locale = LocalConfiguration.current.locales[0]
    val dayName = if (isToday) {
        stringResource(R.string.today)
    } else {
        day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            .removeSuffix(".")
            .replaceFirstChar { it.titlecase(locale) }
    }
    val isRainy = day.rainProbability >= RAIN_HIGHLIGHT_THRESHOLD

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = dayName,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(72.dp),
            )
            Text(
                text = stringResource(R.string.rain_probability, day.rainProbability),
                color = if (isRainy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isRainy) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.temperature_degrees, day.maxTemperature.roundToInt()),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** A partir de este porcentaje la probabilidad de lluvia se resalta. */
private const val RAIN_HIGHLIGHT_THRESHOLD = 50

@StringRes
private fun WeatherCondition.labelRes(): Int = when (this) {
    WeatherCondition.CLEAR -> R.string.condition_clear
    WeatherCondition.PARTLY_CLOUDY -> R.string.condition_partly_cloudy
    WeatherCondition.CLOUDY -> R.string.condition_cloudy
    WeatherCondition.FOG -> R.string.condition_fog
    WeatherCondition.DRIZZLE -> R.string.condition_drizzle
    WeatherCondition.RAIN -> R.string.condition_rain
    WeatherCondition.SNOW -> R.string.condition_snow
    WeatherCondition.STORM -> R.string.condition_storm
}

@StringRes
private fun ErrorType.messageRes(): Int = when (this) {
    ErrorType.UNKNOWN -> R.string.error_unknown
}

// ---------- Previews: los cuatro estados en Android Studio, sin ejecutar la app ----------

@Preview(showBackground = true, name = "Cargando")
@Composable
private fun LoadingPreview() {
    AppTiempoTheme { WeatherContent(WeatherUiState.Loading, onRetry = {}) }
}

@Preview(showBackground = true, name = "Éxito")
@Composable
private fun SuccessPreview() {
    AppTiempoTheme { WeatherContent(WeatherUiState.Success(FakeData.forecast()), onRetry = {}) }
}

@Preview(showBackground = true, name = "Error")
@Composable
private fun ErrorPreview() {
    AppTiempoTheme { WeatherContent(WeatherUiState.Error(ErrorType.UNKNOWN), onRetry = {}) }
}

@Preview(showBackground = true, name = "Vacío", locale = "en")
@Composable
private fun EmptyPreview() {
    AppTiempoTheme { WeatherContent(WeatherUiState.Empty, onRetry = {}) }
}
