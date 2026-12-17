# Diario de desarrollo · App del tiempo

App del tiempo en Kotlin con Jetpack Compose. Tarea del Tema 2.
Una entrada por paso: qué pedí, qué generó, qué estaba mal o no entendía y qué cambié.

## Resumen

| Paso | Qué pedí (resumen) | Qué generó | Qué estaba mal o no entendía | Qué cambié y por qué |
|---|---|---|---|---|
| 1 | Esqueleto Compose + MVVM con modelo de previsión, ViewModel con `StateFlow`, 4 estados con datos falsos y textos en `strings.xml` (es/en). | Proyecto copiado de la plantilla de Android Studio: `minSdk 24`, dependencias de test (JUnit, Espresso, ui-test), colores dinámicos y un `Text("Hello Android")` en `MainActivity`. | `LocalDate` (`java.time`) no existe por debajo de la API 26. Las dependencias de test no se usan. Los colores dinámicos cambian el diseño según el fondo de pantalla. Si el modelo guarda textos, no se traducen al cambiar el idioma. | `minSdk 26`; quito las dependencias de test; tema sin color dinámico; el modelo usa el enum `WeatherCondition` y el error guarda un `ErrorType`, y la UI elige el texto con `stringResource`. (Diapos 7-13, 20-21) |

---

## Paso 1 · Esqueleto de la app

### Prompt

> **Contexto:** Estoy haciendo una app del tiempo para Android en Kotlin con Jetpack Compose y Material 3. La arquitectura es MVVM con estas capas: `data/model` (modelos), `data` (interfaz `WeatherRepository` y sus implementaciones), `ui/weather` (pantalla, estado y ViewModel) y `ui/theme`. Las dependencias se crean a mano en un `AppContainer` que guarda la clase `Application`.
>
> **Tarea:** Crea el esqueleto del proyecto:
> 1. Un modelo `Forecast` con el tiempo actual (temperatura y estado del cielo) y una lista de próximos días (fecha, máxima, mínima, probabilidad de lluvia y estado del cielo). El estado del cielo es un `enum` propio.
> 2. Un `WeatherRepository` (interfaz) y un `FakeWeatherRepository` con datos de ejemplo y un retraso para simular la red. Cada llamada devuelve un resultado distinto (éxito, vacío, error) para poder ver todos los estados en el móvil.
> 3. Un `WeatherViewModel` que exponga un `StateFlow<WeatherUiState>` de solo lectura. `WeatherUiState` es una `sealed interface` con cuatro estados: `Loading`, `Success`, `Error` y `Empty`. La carga se lanza en `viewModelScope` y hay una función para reintentar.
> 4. Una pantalla Compose que dibuje cada estado: un indicador de carga, la previsión (ciudad, temperatura, estado del cielo y una tarjeta por día) y, en error y vacío, un mensaje con el botón «Reintentar».
>
> **Restricciones:** Solo las librerías de AndroidX necesarias (Compose, Material 3, Lifecycle ViewModel), nada de Hilt ni de librerías externas. No escribas textos dentro de los composables: todos van en `strings.xml`, en español (`values/`) e inglés (`values-en/`). El estado guarda tipos y datos, no textos. Tiene que aguantar girar el móvil y cambiar el idioma sin perder el estado.
>
> **Formato:** Devuélveme solo los archivos nuevos o cambiados, cada uno con su ruta, y la lista de dependencias que añades a `build.gradle.kts` explicando para qué sirve cada una.

### Qué generó

- **Proyecto** `Clases/AppTiempo` (paquete `com.example.apptiempo`). Reutiliza las versiones del proyecto de clase: AGP 9.3.3, Kotlin 2.2.10, compileSdk y targetSdk 37.
- **Clases:**
  - `data/model/Forecast.kt`: `Forecast`, `CurrentWeather`, `DailyForecast` y el enum `WeatherCondition`.
  - `data/WeatherRepository.kt`: la interfaz.
  - `data/fake/FakeWeatherRepository.kt`: el repositorio falso y `FakeData`, con los datos de ejemplo que también usan las previews.
  - `AppContainer.kt` y `WeatherApplication.kt`: inyección de dependencias manual. La `Application` se registra en el manifiesto con `android:name`.
  - `ui/weather/WeatherUiState.kt`: los 4 estados y el enum `ErrorType`.
  - `ui/weather/WeatherViewModel.kt`: `MutableStateFlow` privado y `StateFlow` público con `asStateFlow()`, más una `Factory` con `viewModelFactory { initializer { … } }`.
  - `ui/weather/WeatherScreen.kt`: `WeatherScreen` (con estado) y `WeatherContent` (sin estado), con una `@Preview` por cada estado.
  - `ui/theme/Color.kt` y `ui/theme/Theme.kt`: los colores del diseño de la tarea.
- **Permisos:** ninguno, porque este paso no los necesita.
- **Dependencias** (en `app/build.gradle.kts`):

| Dependencia | Para qué |
|---|---|
| `core-ktx` | Extensiones de Kotlin para el SDK de Android. |
| `activity-compose` | `setContent { }` en la `Activity`. |
| `lifecycle-viewmodel-compose` | `viewModel(factory = …)` dentro de un composable. |
| `lifecycle-runtime-compose` | `collectAsStateWithLifecycle()`: deja de leer el flujo cuando la app no se ve. |
| `compose-bom` | Alinea las versiones de todas las librerías de Compose. |
| `compose-ui` y `material3` | Los componentes de la interfaz. |
| `ui-tooling-preview` / `ui-tooling` (debug) | Las `@Preview` de Android Studio. `ui-tooling` solo entra en debug. |

### Qué estaba mal o no entendía

- La plantilla tenía `minSdk = 24`. `LocalDate` (`java.time`) solo existe desde la API 26: con 24 habría que activar *desugaring*.
- La plantilla traía JUnit, Espresso, `ui-test-junit4` y `ui-test-manifest`. En este paso no hay tests, así que **no hacen falta**. Esto responde a la pregunta «¿las necesitas todas?».
- El tema usaba *dynamic color* (Android 12+): los colores salen del fondo de pantalla del usuario y no se parecen al diseño.
- **No entendía** por qué el estado de error no debía guardar el mensaje ya escrito. Si guarda el `String`, al cambiar el idioma con la app abierta se seguiría viendo en el idioma anterior: el `ViewModel` sobrevive al cambio y no vuelve a leer `strings.xml`.
- Los nombres de los días («Vie», «Sáb») no están en `strings.xml`. Los da `DayOfWeek.getDisplayName()` según el idioma del sistema. Lo dejo así porque ya salen traducidos, y solo «Hoy» va en `strings.xml`.

### Qué cambié y por qué

- `minSdk` a **26**, para usar `java.time` sin configuración extra.
- Quité todas las dependencias de test y `androidTest`, porque no se usan.
- Quité el color dinámico del tema, para que la app se vea siempre con los colores del diseño.
- El modelo y el estado guardan **tipos** (`WeatherCondition`, `ErrorType`), no textos. La UI los convierte con `stringResource(...)`, así que al cambiar el idioma todo se traduce.
- El idioma para los nombres de los días se lee de `LocalConfiguration.current`, que se actualiza al cambiar el idioma del sistema.
- La previsión va dentro de un `LazyColumn`, para que en horizontal se pueda desplazar y no se corte.
- Limpieza: quité un `import java.util.Locale` que no se usaba y cambié un `PaddingValues` escrito con el paquete completo por su `import`.

### Qué probé

- `./gradlew assembleDebug` compila sin errores ni avisos de Kotlin.
- Busqué `Text("` y `text = "` en el código: **ningún texto** escrito dentro de los composables.
- En Android Studio, las 4 `@Preview` (Cargando, Éxito, Error, Vacío) muestran cada estado. La de Vacío está en inglés.
- **En el emulador:**
  - [ ] Al abrir sale «Cargando…» y después la previsión.
  - [ ] «Actualizar» lleva al estado vacío, «Reintentar» al de error y otro «Reintentar» vuelve al de éxito.
  - [ ] Girar el dispositivo en cada estado: el estado no cambia ni se vuelve a cargar.
  - [ ] Cambiar el idioma del sistema a inglés con la app abierta: todos los textos y los días salen en inglés, sin perder el estado.
