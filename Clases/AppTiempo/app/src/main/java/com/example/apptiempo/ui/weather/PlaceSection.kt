package com.example.apptiempo.ui.weather

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.apptiempo.R
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.ui.theme.AppTiempoTheme

/**
 * Parte superior de la pantalla: buscador de ciudad y botón «Usar mi ubicación».
 * Si el usuario no da permiso de ubicación, siempre puede buscar una ciudad.
 */
@Composable
fun PlaceSection(
    searchState: SearchUiState,
    locationState: LocationUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onPlaceSelected: (Place) -> Unit,
    onUseMyLocation: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val search = {
        keyboard?.hide()
        onSearch()
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            OutlinedTextField(
                value = searchState.query,
                onValueChange = onQueryChange,
                label = { Text(stringResource(R.string.search_city_label)) },
                singleLine = true,
                isError = searchState.error != null && searchState.error != SearchError.NO_RESULTS,
                supportingText = searchState.error?.let { error -> { Text(searchErrorMessage(error)) } },
                // La tecla «buscar» del teclado también lanza la búsqueda.
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { search() }),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = search,
                enabled = !searchState.isSearching,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                if (searchState.isSearching) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.search))
                }
            }
        }

        // Resultados de la búsqueda: se toca uno para ver su previsión.
        searchState.results.forEach { place ->
            PlaceResultRow(place = place, onClick = { onPlaceSelected(place) })
        }

        OutlinedButton(
            onClick = onUseMyLocation,
            enabled = !locationState.isLocating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (locationState.isLocating) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.locating))
            } else {
                Text(stringResource(R.string.use_my_location))
            }
        }

        locationState.message?.let { message ->
            Text(
                text = locationMessage(message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Denegado para siempre: Android ya no preguntará, así que se ofrece ir a los ajustes de la app.
            if (message == LocationMessage.PERMISSION_PERMANENTLY_DENIED) {
                TextButton(onClick = onOpenSettings) {
                    Text(stringResource(R.string.open_app_settings))
                }
            }
        }
    }
}

@Composable
private fun PlaceResultRow(place: Place, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(text = place.name, fontWeight = FontWeight.Bold)
            if (place.region.isNotEmpty()) {
                Text(
                    text = place.region,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Explicación que se muestra ANTES de pedir el permiso: para qué se usa la ubicación.
 * Solo si el usuario pulsa «Continuar» se abre el diálogo del sistema.
 */
@Composable
fun LocationRationaleDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.location_rationale_title)) },
        text = { Text(stringResource(R.string.location_rationale_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.location_rationale_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.location_rationale_dismiss)) }
        },
    )
}

@Composable
private fun searchErrorMessage(error: SearchError): String = when (error) {
    SearchError.EMPTY -> stringResource(R.string.search_error_empty)
    SearchError.TOO_SHORT ->
        pluralStringResource(R.plurals.search_error_too_short, MIN_QUERY_LENGTH, MIN_QUERY_LENGTH)
    SearchError.TOO_LONG ->
        pluralStringResource(R.plurals.search_error_too_long, MAX_QUERY_LENGTH, MAX_QUERY_LENGTH)
    SearchError.INVALID_CHARACTERS -> stringResource(R.string.search_error_invalid_characters)
    SearchError.NO_RESULTS -> stringResource(R.string.search_error_no_results)
    SearchError.NETWORK -> stringResource(R.string.search_error_network)
}

@Composable
private fun locationMessage(message: LocationMessage): String = when (message) {
    LocationMessage.PERMISSION_DENIED -> stringResource(R.string.location_denied)
    LocationMessage.PERMISSION_PERMANENTLY_DENIED -> stringResource(R.string.location_permanently_denied)
    LocationMessage.UNAVAILABLE -> stringResource(R.string.location_unavailable)
}

@Preview(showBackground = true, name = "Buscador con resultados")
@Composable
private fun PlaceSectionPreview() {
    AppTiempoTheme {
        PlaceSection(
            searchState = SearchUiState(
                query = "Valencia",
                results = listOf(
                    Place.DEFAULT,
                    Place("Valencia", 10.16, -68.0, region = "Carabobo, Venezuela"),
                ),
            ),
            locationState = LocationUiState(message = LocationMessage.PERMISSION_DENIED),
            onQueryChange = {},
            onSearch = {},
            onPlaceSelected = {},
            onUseMyLocation = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, name = "Buscador con error")
@Composable
private fun PlaceSectionErrorPreview() {
    AppTiempoTheme {
        PlaceSection(
            searchState = SearchUiState(query = "1", error = SearchError.TOO_SHORT),
            locationState = LocationUiState(),
            onQueryChange = {},
            onSearch = {},
            onPlaceSelected = {},
            onUseMyLocation = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
