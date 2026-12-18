# Diario de desarrollo · App del tiempo

App del tiempo en Kotlin con Jetpack Compose. Tarea del Tema 2.
Una entrada por paso: qué pedí, qué generó, qué estaba mal o no entendía y qué cambié.

## Resumen

| Paso | Qué pedí (resumen) | Qué generó | Qué estaba mal o no entendía | Qué cambié y por qué |
|---|---|---|---|---|
| 1 | Esqueleto Compose + MVVM con modelo de previsión, ViewModel con `StateFlow`, 4 estados con datos falsos y textos en `strings.xml` (es/en). | Proyecto copiado de la plantilla de Android Studio: `minSdk 24`, dependencias de test (JUnit, Espresso, ui-test), colores dinámicos y un `Text("Hello Android")` en `MainActivity`. | `LocalDate` (`java.time`) no existe por debajo de la API 26. Las dependencias de test no se usan. Los colores dinámicos cambian el diseño según el fondo de pantalla. Si el modelo guarda textos, no se traducen al cambiar el idioma. | `minSdk 26`; quito las dependencias de test; tema sin color dinámico; el modelo usa el enum `WeatherCondition` y el error guarda un `ErrorType`, y la UI elige el texto con `stringResource`. (Diapos 7-13, 20-21) |
| 2 | Pedir la previsión a Open-Meteo con Retrofit + OkHttp + conversor JSON desde una corrutina del ViewModel, para coordenadas fijas, y traducir el código del tiempo a texto e icono propios. | `OpenMeteoApi` (Retrofit), DTOs `@Serializable`, mapper, `OpenMeteoWeatherRepository`, permiso INTERNET e icono dibujado con `Canvas`. | El ViewModel solo capturaba `IOException`: un error 500 (`HttpException`) o un JSON raro (`SerializationException`) cerrarían la app. La API puede devolver `null` en la probabilidad de lluvia. El JSON trae campos que no están en los DTO. | El repositorio convierte esas excepciones en `IOException` (así el ViewModel no conoce Retrofit). `List<Int?>` para la lluvia. `ignoreUnknownKeys = true`. `timezone=auto` para que los días sean los locales. (Diapos 6, 9, 11) |
| 3 | Distinguir sin conexión, tiempo agotado, error del servidor y respuesta mal formada, con un mensaje para cada caso en `strings.xml` y botón Reintentar; tiempos de espera en OkHttp y logs solo en debug. | `WeatherException` (sealed) con un caso por error, el repositorio traduce cada excepción, `ErrorType` en la UI, timeouts y `HttpLoggingInterceptor` con `BuildConfig.DEBUG`. | El paso 2 lo convertía todo en `IOException`: un mensaje para todo. El orden de los `catch` importa (`SocketTimeoutException` es una `IOException`). Si las listas del JSON tenían distinto tamaño, el mapper lanzaba `IndexOutOfBounds` sin capturar. El log `BASIC` escribe la URL con las coordenadas. | Un tipo propio por caso, sin `catch (e: Exception)`. El mapper valida tamaños y fechas. `redactQueryParams` tapa `latitude` y `longitude` (requiere OkHttp 5). `buildConfig = true` (en AGP 8+ viene apagado). (Diapos 10, 12) |
| 4 | Obtener la ubicación con Fused Location y el permiso que baste, pedido al pulsar «Usar mi ubicación» tras explicar para qué; si se deniega, buscar una ciudad con el texto validado. | `ACCESS_COARSE_LOCATION`, `FusedLocationProvider` con `getCurrentLocation`, diálogo explicativo + `RequestPermission`, buscador con la API de geocoding de Open-Meteo y `validateCityQuery`. | `getCurrentLocation` devuelve `null` si la ubicación del móvil está apagada. Tras denegar dos veces Android no vuelve a mostrar el diálogo. El log de OkHttp también escribía el texto buscado (`name=`). La traducción de errores de red estaba copiada en dos repositorios. | COARSE (basta para el tiempo) y coordenadas redondeadas a 2 decimales. Detecto la denegación permanente con `shouldShowRequestPermissionRationale`. Oculto `name` en el log. `withNetworkErrors` común. Arreglo los avisos de lint (plurales, `tools:locale`, `mipmap-anydpi`). (Diapos 9-10, 14) |
| 5 | Botón Compartir con el resumen del día y el selector del sistema; Ver en el mapa con la app de mapas del usuario; botón a los ajustes de la app si el permiso se denegó para siempre. | `ExternalIntents.kt` con `ACTION_SEND` + `createChooser`, `ACTION_VIEW` con URI `geo:` y `ACTION_APPLICATION_DETAILS_SETTINGS`; botones en la pantalla y Snackbar. | Sin app de mapas, `startActivity` lanza `ActivityNotFoundException` y cierra la app. `String.format` con idioma español escribe `39,47` y rompe el URI `geo:`. Al volver de Ajustes con el permiso activado no pasaba nada. | `startSafely()` captura la excepción y avisa con un Snackbar. `Locale.ROOT` para las coordenadas. `LifecycleResumeEffect` usa la ubicación al volver si ya hay permiso. El texto compartido no lleva coordenadas. (Diapos 3-4) |
| 6 | Detectar una sacudida con el acelerómetro (`SensorManager`), con umbral y tiempo mínimo entre sacudidas; listener registrado al mostrarse la pantalla y quitado al salir; feedback inmediato; opcional barómetro. | `ShakeDetector` (fuerza en g ≥ 2,5 y ≥ 1 s entre sacudidas), `ShakeEffect` con `LifecycleResumeEffect`, vibración háptica + animación de temblor, `rememberPressureHpa()` y `onShake()` en el ViewModel. | Sin el tiempo mínimo, una sacudida de 1 s lanzaba 8 recargas. La vibración con `Vibrator` necesita el permiso `VIBRATE`. Si el listener se registra en `onCreate` y no se quita, sigue leyendo el sensor con la app en segundo plano. | 1 s mínimo (8 → 1 recarga). Háptica de Compose (`LocalHapticFeedback`), que no necesita permiso. Registro en `ON_RESUME` y baja en `ON_PAUSE`. Sin acelerómetro se oculta la pista y queda el botón «Actualizar». (Diapo 13) |
| 7 | Guardar la última previsión en Room y mostrarla al abrir sin esperar a la red; tarea periódica con WorkManager solo con conexión; notificación si mañana la lluvia supera un umbral, que abra la app; permiso de notificaciones en Android 13+. | Tablas `cached_forecast` y `rain_alert` con DAO `@Upsert`; el ViewModel muestra la caché y después actualiza; `RainCheckWorker` con `enqueueUniquePeriodicWork(KEEP)` y `NetworkType.CONNECTED`; `RainNotifier` con canal y `PendingIntent` explícito; botón «Avisarme si mañana va a llover». | KSP 2.2.x falla con el Kotlin integrado de AGP 9. Sin una marca de «ya avisado», el worker repetiría la notificación en cada ejecución. Al actualizar se pasaba a «cargando» y se perdía la previsión guardada. WorkManager añade permisos al manifiesto final. | KSP 2.3.16. Tabla `rain_alert` con la fecha avisada. Si falla la red y hay previsión guardada, se mantiene con un aviso «estás viendo la previsión guardada». Intervalo de 15 min en debug y 3 h en release. Los permisos añadidos se revisan en el paso 8. (Diapos 3-8) |
| 8 | Guardar en DataStore las unidades (°C/°F) y la última ciudad; revisar que el manifiesto solo pida los permisos usados, que no haya secretos y que Logcat no muestre coordenadas ni datos personales. | `UserPreferencesRepository` (DataStore Preferences) con `Flow`, selector °C/°F, el ViewModel arranca en la última ciudad, el worker usa ese lugar; revisión del manifiesto final, de secretos y de logs. | WorkManager añadía `FOREGROUND_SERVICE` sin usarse. Las reglas de copia de seguridad de la plantilla subían a la nube la base de datos y las preferencias, con las coordenadas de «Mi ubicación». El texto compartido decía «18°» sin unidad. | Quito `FOREGROUND_SERVICE` con `tools:node="remove"`. Excluyo `weather.db` y `user_prefs` de la copia en la nube. Los datos se guardan siempre en °C y se convierten al mostrarlos. El texto compartido lleva «18 °C». (Diapos 9-10) |
| Pruebas | Probar la app terminada en el emulador (Android 17/API 37 con Google Play) y corregir lo que falle. | — | En el emulador «Usar mi ubicación» no obtenía posición: `BALANCED_POWER_ACCURACY` solo usa Wi-Fi/antenas y ese proveedor estaba apagado. La explicación del permiso decía «No la guardamos ni la compartimos», y desde los pasos 7-8 sí se guarda en el móvil y se envía a Open-Meteo. | Plan B en `FusedLocationProvider`: si BALANCED no da posición, última posición conocida y después `HIGH_ACCURACY`. Texto de la explicación corregido para que sea verdad. |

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
  - [x] Al abrir sale la previsión (la carga es tan rápida que «Cargando…» apenas se ve; con la red ralentizada sí se ve, ver paso 3).
  - [x] *No aplicable tras el paso 2*: el repositorio falso que alternaba éxito/vacío/error se quitó. Los 4 estados se ven en las `@Preview`, y en el emulador se vieron éxito, error y cargando con datos reales.
  - [x] Girar el dispositivo: el estado no cambia y **no se hace ninguna petición nueva** (0 líneas `OkHttp -->` en Logcat).
  - [x] Cambiar el idioma de la app (es ↔ en) con la app abierta: textos, días («Sat» → «Sáb») y hora («3:00 PM» → «15:00») se traducen, sin perder el estado y sin pedir datos otra vez.

---

## Paso 2 · Datos reales con Retrofit

### Prompt

> **Contexto:** App del tiempo en Kotlin con Jetpack Compose y MVVM (paso 1 hecho). Tengo `WeatherRepository` (interfaz), `WeatherViewModel` con `StateFlow<WeatherUiState>` y 4 estados, el modelo `Forecast` con `WeatherCondition` (enum propio) y un `AppContainer` para la inyección manual.
>
> **Tarea:** Sustituye los datos falsos por la API de Open-Meteo (`/v1/forecast`), de momento para unas coordenadas fijas (Valencia):
> 1. Busca en su documentación los parámetros: temperatura y código del tiempo actuales, y por día el código, la máxima, la mínima y la probabilidad máxima de lluvia, con la zona horaria del lugar.
> 2. Una interfaz Retrofit con una función `suspend`, sobre OkHttp, y un conversor JSON.
> 3. DTOs con la forma del JSON y un mapper a mi modelo. El código WMO se traduce a mi `WeatherCondition`; la UI le da un texto (`strings.xml`) y un icono propio.
> 4. La llamada se lanza desde `viewModelScope` a través del repositorio.
>
> **Restricciones:** Solo Retrofit, OkHttp y kotlinx.serialization (con el conversor oficial de Retrofit). La URL base con `https`. El ViewModel no puede importar nada de Retrofit ni de OkHttp, solo el repositorio. Los textos, en `strings.xml` (es/en). Iconos sin librerías externas.
>
> **Formato:** Solo los archivos nuevos o cambiados con su ruta, los permisos que añades al manifiesto y las dependencias nuevas explicando cada una.

### Qué generó

- **Dependencias nuevas:**

| Dependencia | Para qué |
|---|---|
| `retrofit` 3.0.0 | Convierte la interfaz `OpenMeteoApi` en peticiones HTTP. |
| `converter-kotlinx-serialization` | Que Retrofit convierta el JSON en los DTO. |
| `okhttp` 4.12.0 | El cliente HTTP que usa Retrofit por debajo; la misma versión que trae Retrofit 3.0.0. |
| `kotlinx-serialization-json` 1.9.0 | Lee el JSON. La 1.9 es la que corresponde a Kotlin 2.2. |
| Plugin `kotlin.plugin.serialization` | Genera en compilación el código de las clases `@Serializable`. |

- **Permiso:** `android.permission.INTERNET` en `AndroidManifest.xml`.
- **Clases:**
  - `data/remote/OpenMeteoApi.kt`: `@GET("v1/forecast")` con `@Query` y la constante `BASE_URL = "https://api.open-meteo.com/"`.
  - `data/remote/dto/ForecastResponse.kt`: `ForecastResponse`, `CurrentDto` y `DailyDto`, con `@SerialName` para los nombres en *snake_case* del JSON.
  - `data/remote/ForecastMapper.kt`: `toForecast()` y `wmoCodeToCondition()`, que agrupa los códigos WMO: 0 despejado, 1-2 parcialmente nuboso, 3 cubierto, 45/48 niebla, 51-57 llovizna, 61-67 y 80-82 lluvia, 71-77 y 85-86 nieve, 95-99 tormenta.
  - `data/OpenMeteoWeatherRepository.kt`: implementa `WeatherRepository` llamando a la API.
  - `data/model/Place.kt`: nombre y coordenadas, con `Place.DEFAULT` = Valencia.
  - `ui/weather/WeatherConditionUi.kt`: `labelRes()` (texto de cada estado) y `WeatherIcon`, un icono dibujado con `Canvas` (sol, nube, gotas, copos, rayo y niebla).
- **Cambios:**
  - `AppContainer` crea `Json`, `OkHttpClient`, `Retrofit`, la API y el repositorio real.
  - La pantalla muestra el icono, la mínima y la máxima de cada día, y «Datos: Open-Meteo.com».
  - Borré `FakeWeatherRepository`. `FakeData` queda solo para las `@Preview`.

### Revisa antes de seguir

- **Permiso INTERNET: ¿es normal o peligroso?** Es un permiso **normal**: Android lo concede al instalar, sin mostrar ningún diálogo, porque no da acceso a datos privados del usuario. Los peligrosos, como la ubicación, se piden en tiempo de ejecución.
- **¿La URL base empieza por https?** Sí: `https://api.open-meteo.com/`. Desde Android 9 el tráfico en claro (`http`) está bloqueado por defecto. Lo pruebo en el paso 3.
- **¿El ViewModel conoce Retrofit?** No. Busqué `retrofit` y `okhttp` en el código: solo aparecen en `AppContainer`, `OpenMeteoApi` y `OpenMeteoWeatherRepository`. El ViewModel solo importa `WeatherRepository` y `Place`.

### Qué estaba mal o no entendía

- El ViewModel del paso 1 solo capturaba `IOException`. Retrofit lanza `HttpException` cuando el servidor responde 4xx/5xx, y kotlinx.serialization lanza `SerializationException` si el JSON no encaja. **Ninguna de las dos es `IOException`**, así que la app se habría cerrado.
- Para capturarlas en el ViewModel habría que importar `retrofit2.HttpException`, y entonces el ViewModel conocería Retrofit.
- `precipitation_probability_max` puede venir `null` en algunos días. Con `List<Int>` eso lanzaría una excepción.
- El JSON trae campos que no están en los DTO (`latitude`, `generationtime_ms`, `daily_units`…). Por defecto kotlinx.serialization falla con claves desconocidas.
- **No entendía** por qué los días salían «desplazados» sin `timezone`. Sin ese parámetro Open-Meteo corta los días en UTC (GMT); con `timezone=auto` usa la hora local del lugar.
- **No entendía** por qué los días vienen «en columnas» (una lista por variable) y no como una lista de objetos. Es el formato de Open-Meteo: el día `i` son los elementos `i` de todas las listas, y el mapper los junta.

### Qué cambié y por qué

- El **repositorio** captura `HttpException` y `SerializationException` y las convierte en `IOException`. Así el ViewModel sigue sin conocer Retrofit y ningún error cierra la app. En el paso 3 cada caso tendrá su propio tipo y su mensaje.
- `List<Int?>` para la probabilidad de lluvia. En el modelo es `Int?`, y la UI muestra «☂ –» cuando no hay dato.
- `Json { ignoreUnknownKeys = true }`, para que la app no falle si Open-Meteo añade campos nuevos.
- Añadí `timezone=auto` y `forecast_days=7`.
- La cita «Datos: Open-Meteo.com» al pie: la licencia de Open-Meteo (CC BY 4.0) pide citar la fuente.
- El texto y el icono de cada estado del cielo pasaron a `WeatherConditionUi.kt`, para no mezclarlos con la pantalla.

### Qué probé

- `./gradlew assembleDebug` compila sin avisos.
- **Comparación con open-meteo.com** (el «Funciona si»): con un test temporal llamé al repositorio real para Valencia (39.47, -0.38) y comparé con la respuesta directa de la API en el navegador. Coinciden:

| | Repositorio de la app | API directa |
|---|---|---|
| Ahora | 12,7°, `weather_code` 2 → `PARTLY_CLOUDY` | 12,7°, 2 |
| Máximas | 13,0 · 15,8 · 20,8 · 18,1 · 15,9 · 19,3 · 16,8 | igual |
| Lluvia | 98 · 8 · 28 · 7 · 24 · 20 · 0 % | igual |

  Después borré el test y la dependencia de JUnit, porque no forman parte de la tarea.
- En Android Studio, la `@Preview` «Iconos» muestra los 8 iconos.
- **En el emulador:**
  - [x] Se ve la previsión real de Valencia y coincide con la API directa: 16,4° → 16°, máximas 16,5 / 22,0 / 18,0 → 17° / 22° / 18°, lluvia 8 / 20 / 0 %.
  - [x] «Actualizar» vuelve a pedir los datos (una petición en Logcat).

---

## Paso 3 · Cuando la red falla

### Prompt

> **Contexto:** App del tiempo en Kotlin con Compose y MVVM. El repositorio `OpenMeteoWeatherRepository` llama a Open-Meteo con Retrofit y OkHttp. El ViewModel expone `StateFlow<WeatherUiState>` con `Loading`, `Success`, `Error(type)` y `Empty`. El ViewModel no puede conocer Retrofit.
>
> **Tarea:** Que la app explique qué ha pasado cuando algo sale mal y deje reintentar:
> 1. Distingue cuatro casos: **sin conexión**, **tiempo agotado**, **error del servidor** y **respuesta mal formada**. Más uno de reserva para otros fallos de red.
> 2. Explícame qué excepción o respuesta corresponde a cada caso.
> 3. Un mensaje útil para cada caso en `strings.xml` (es/en): qué ha pasado y qué puede hacer el usuario. Botón «Reintentar» que vuelva al estado «cargando».
> 4. Tiempos de espera configurados en OkHttp.
> 5. Logs de red solo en las compilaciones de depuración.
>
> **Restricciones:** Nada de `catch (e: Exception)` que lo trate todo igual. Las excepciones de Retrofit y OkHttp no pueden salir del repositorio. Solo OkHttp `logging-interceptor` como librería nueva. Las coordenadas del usuario no pueden aparecer en Logcat.
>
> **Formato:** Solo los archivos nuevos o cambiados con su ruta, y una tabla: caso → excepción → mensaje.

### Qué generó

- `data/WeatherException.kt`: `sealed class` con `NoConnection`, `Timeout`, `Server(code)`, `MalformedResponse` y `Network`.
- `OpenMeteoWeatherRepository`: un `catch` por cada excepción, que la convierte en su `WeatherException`.
- `ForecastMapper`: valida que todas las listas diarias tengan el mismo tamaño y que las fechas sean válidas. Si no, lanza `SerializationException`.
- `WeatherUiState.Error(type, httpCode)` y el enum `ErrorType` con 5 valores. El ViewModel los traduce con un `when` **exhaustivo**: si mañana se añade un tipo de error, no compila hasta tratarlo.
- `WeatherScreen`: un mensaje por tipo; el de servidor incluye el código HTTP. `@Preview` de «sin conexión» y de «servidor 503».
- `AppContainer`: `connectTimeout` 10 s, `readTimeout` 15 s y `writeTimeout` 10 s. `HttpLoggingInterceptor` solo `if (BuildConfig.DEBUG)`, en nivel `BASIC` y con `redactQueryParams("latitude", "longitude")`.
- **Dependencias:** `logging-interceptor`. OkHttp sube de 4.12 a **5.5.1**. En `build.gradle.kts` se activa `buildConfig = true`.

**Qué excepción corresponde a cada caso:**

| Caso | Excepción | Cuándo pasa | Mensaje |
|---|---|---|---|
| Sin conexión | `UnknownHostException`, `ConnectException` | Modo avión o sin red: no se puede resolver `api.open-meteo.com` ni abrir la conexión | «No hay conexión a internet. Revisa el Wi-Fi…» |
| Tiempo agotado | `SocketTimeoutException` | Se supera un timeout de OkHttp (red muy lenta) | «El servidor del tiempo está tardando demasiado…» |
| Error del servidor | `retrofit2.HttpException` | El servidor responde con un código que no es 2xx (400, 500, 503…) | «El servicio del tiempo no está disponible (error 503)…» |
| Respuesta mal formada | `SerializationException` | El JSON no encaja con los DTO, faltan campos, las listas no cuadran o una fecha no es válida | «Hemos recibido datos del tiempo que no entendemos…» |
| Otro fallo de red | cualquier otra `IOException` | Conexión cortada, certificado SSL, tráfico `http` bloqueado | «No se ha podido conectar con el servidor del tiempo…» |

### Revisa antes de seguir

- **¿Hay un `catch (e: Exception)` que lo trate todo con el mismo mensaje?** No. Busqué `catch (e: Exception)` y `catch (e: Throwable)` en el código: no hay ninguno. El ViewModel solo captura `WeatherException`.
- **¿Al reintentar se vuelve a «cargando»?** Sí. `loadForecast()` pone `WeatherUiState.Loading` antes de lanzar la corrutina, y «Reintentar» llama a esa misma función.
- **¿El interceptor de logs está activo en release?** No. Solo se añade dentro de `if (BuildConfig.DEBUG)`. Revisé el `BuildConfig.java` generado: en debug `DEBUG = true` y en release `DEBUG = false`. Al ser una constante, en release ese bloque no se ejecuta nunca.
- **¿Qué pasa si cambio la URL a `http`?** Desde Android 9 (API 28) el tráfico en claro está **bloqueado por defecto** (*network security policy*): sin cifrar, cualquiera en la misma Wi-Fi podría leer o cambiar los datos. OkHttp lanza `UnknownServiceException: CLEARTEXT communication to api.open-meteo.com not permitted by network security policy`. Es una `IOException`, así que la app no se cierra: muestra el error «No se ha podido conectar con el servidor del tiempo». Para permitirlo habría que añadir `android:usesCleartextTraffic="true"` o un `network_security_config`, y **no lo hago**: la API tiene `https`.

### Qué estaba mal o no entendía

- En el paso 2 el repositorio convertía todo en `IOException`, así que el usuario veía el mismo mensaje fuera cual fuera el error. Es justo lo que la diapositiva pide revisar.
- **El orden de los `catch` importa.** `SocketTimeoutException`, `UnknownHostException` y `ConnectException` son subclases de `IOException`. Si `catch (e: IOException)` va primero, se las queda todas y nunca se distinguen. Por eso `IOException` va el último.
- Si Open-Meteo devolviera listas diarias de distinto tamaño, `daily.temperatureMax[i]` lanzaría `IndexOutOfBoundsException`. No es ninguna de las excepciones capturadas, así que la app se cerraría.
- Con el nivel `BASIC`, el interceptor escribe la URL completa, **con la latitud y la longitud**. En el paso 4 serán las del usuario, y la ubicación no debe aparecer en Logcat.
- `redactQueryParams` solo existe desde OkHttp 5; con la 4.12 no compilaba.
- `BuildConfig` no existía: desde AGP 8 no se genera salvo que se active con `buildConfig = true`.

### Qué cambié y por qué

- Un tipo de error propio por caso, y los `catch` de lo más concreto a lo más general.
- El mapper valida los tamaños y las fechas y lo convierte en `SerializationException`, que el repositorio trata como «respuesta mal formada».
- OkHttp 5.5.1 + `redactQueryParams("latitude", "longitude")`: en el log las coordenadas salen como `██`. Retrofit 3 funciona con OkHttp 5.
- Mensajes que dicen **qué ha pasado y qué hacer** (revisar el Wi-Fi, esperar un rato…), en vez de un genérico «error».
- Quité el antiguo `error_unknown`, que ya no se usa.

### Qué probé

- `./gradlew assembleDebug assembleRelease` compila las dos variantes sin avisos.
- **Cada caso**, con un test temporal (que después borré junto con JUnit) contra el repositorio real:

| Prueba | Resultado |
|---|---|
| Petición normal | OK |
| Dominio que no existe (`api.open-meteo.invalid`) | `NoConnection` (causa `UnknownHostException`) |
| `readTimeout` de 1 ms | `Timeout` (causa `SocketTimeoutException`) |
| Latitud 999 (Open-Meteo responde 400) | `Server` con código 400 (causa `HttpException`) |
| JSON con `"temperature_2m": "calor"` | `MalformedResponse` (causa `JsonDecodingException`) |
| Log de la petición | `latitude=██&longitude=██`: no se ven las coordenadas |

- **En el emulador (el «Funciona si»):**
  - [x] Abrir la app en **modo avión** (sin datos guardados): aparece «No hay conexión a internet…». En el log, `UnknownHostException` y las coordenadas como `██`.
  - [x] Quitar el modo avión y pulsar **Reintentar**: sale «Cargando la previsión…» (visto con `adb emu network delay 3000`) y después la previsión.
  - [x] Girar la pantalla con el error visible: el error se mantiene.

---

## Paso 4 · El tiempo donde estoy

### Prompt

> **Contexto:** App del tiempo en Kotlin con Compose y MVVM. Ya pide la previsión a Open-Meteo para un `Place` fijo (Valencia) y distingue los errores de red con `WeatherException`. El ViewModel no conoce Retrofit ni Android, y las dependencias se crean en `AppContainer`.
>
> **Tarea:** Usar la ubicación del usuario, pidiendo el permiso justo cuando hace falta:
> 1. Fused Location Provider con el permiso **mínimo** que baste para dar el tiempo. Explícame por qué ese y no el otro.
> 2. El permiso se pide en tiempo de ejecución **al pulsar «Usar mi ubicación»**, no al abrir la app.
> 3. Antes de pedirlo, un diálogo que explique para qué se usa. El del sistema solo sale si el usuario pulsa «Continuar».
> 4. Si lo deniega, la app sigue funcionando: puede buscar una ciudad (API de geocoding de Open-Meteo) y elegirla de una lista.
> 5. Distingue denegar una vez de denegar dos veces («no volver a preguntar») y explica qué hace Android en cada caso.
> 6. Valida el texto de búsqueda (vacío, longitud, caracteres) **antes** de llamar a la API.
>
> **Restricciones:** Solo `play-services-location` como librería nueva, sin la librería de permisos de Accompanist. El ViewModel no recibe `Activity` ni `Context`: la UI pide el permiso y le avisa del resultado. La ubicación no puede aparecer en Logcat. Textos en `strings.xml` (es/en).
>
> **Formato:** Solo los archivos nuevos o cambiados con su ruta, los permisos del manifiesto y las dependencias nuevas explicando cada una.

### Qué generó

- **Permiso:** `ACCESS_COARSE_LOCATION`, y solo ese.
- **Dependencia:** `com.google.android.gms:play-services-location:21.4.0`, para el Fused Location Provider.
- **Datos:**
  - `data/location/LocationProvider.kt`: la interfaz, `LocationException` (`PermissionMissing`, `Unavailable`) y `FusedLocationProvider`. Usa `getCurrentLocation(PRIORITY_BALANCED_POWER_ACCURACY)` envuelto en `suspendCancellableCoroutine`; si la corrutina se cancela, cancela también la petición.
  - `data/remote/GeocodingApi.kt` y `dto/GeocodingResponse.kt`: `GET v1/search` en `https://geocoding-api.open-meteo.com/`.
  - `data/PlaceRepository.kt`: `OpenMeteoPlaceRepository` (nombre, región y país).
  - `data/remote/NetworkErrors.kt`: `withNetworkErrors { }`, la traducción de excepciones del paso 3, que ahora comparten los dos repositorios.
- **Modelo:** `Place` gana `region` e `isCurrentLocation`. `Forecast` guarda el `Place` entero en vez de solo el nombre.
- **UI:**
  - `ui/weather/SearchUiState.kt`: `SearchUiState`, `SearchError`, `LocationUiState`, `LocationMessage` y `validateCityQuery()`.
  - `ui/weather/PlaceSection.kt`: buscador, lista de resultados, botón «Usar mi ubicación», avisos y `LocationRationaleDialog`.
  - `WeatherScreen`: `rememberLauncherForActivityResult(RequestPermission())`, el diálogo explicativo con `rememberSaveable` y la detección de la denegación permanente.
- **ViewModel:** `searchCity()`, `onPlaceSelected()`, `onLocationPermissionGranted()` y `onLocationPermissionDenied(permanently)`.

**Flujo del permiso:**

```
Pulsar «Usar mi ubicación»
 ├─ ¿Ya concedido?                    → pedir posición → previsión de «Mi ubicación»
 ├─ ¿Ya sabemos que es permanente?    → aviso «actívalo en Ajustes o busca una ciudad»
 └─ Si no                             → diálogo propio «¿Usar tu ubicación?»
       ├─ «Ahora no»                  → no pasa nada; se puede buscar ciudad
       └─ «Continuar»                 → diálogo del SISTEMA
             ├─ Permitir              → pedir posición → previsión
             └─ Denegar
                  ├─ shouldShowRequestPermissionRationale = true  → 1.ª vez: «puedes buscar una ciudad»
                  └─ shouldShowRequestPermissionRationale = false → 2.ª vez: «Android ya no preguntará…»
```

### Revisa antes de seguir

- **¿COARSE o FINE?** **COARSE.** Da una posición de unos 1-3 km, más que suficiente: la previsión de Open-Meteo trabaja con celdas de varios km, así que con FINE (unos metros, GPS) la previsión sería la misma. Pedir menos permiso significa menos datos personales, que el usuario confíe más y gastar menos batería (no enciende el GPS). Además, desde Android 12 el usuario puede elegir «Aproximada» aunque pidas FINE, y la app tendría que funcionar igual. Por si acaso, redondeo las coordenadas a 2 decimales (~1 km) antes de enviarlas a la API.
- **¿Qué pasa si el usuario lo deniega dos veces?** Desde Android 11, la segunda denegación cuenta como «no volver a preguntar»: si vuelves a llamar a `launch()`, el sistema **no muestra el diálogo** y devuelve «denegado» al instante. La app lo detecta porque `shouldShowRequestPermissionRationale()` devuelve `false` justo después de denegar. Entonces no vuelve a mostrar la explicación: avisa de que solo se puede activar en los ajustes de la app (el botón a Ajustes llega en el paso 5) y de que puede buscar una ciudad. Antes de pedirlo, la app siempre comprueba `checkSelfPermission`, por si el usuario lo activó a mano en Ajustes.
- **¿El texto de búsqueda se valida antes de llamar a la API?** Sí. `validateCityQuery()` corre en `searchCity()` antes de lanzar la corrutina: vacío o solo espacios, menos de 2 letras (Open-Meteo no busca con 1), más de 50 caracteres y caracteres no válidos. Se admiten letras de cualquier idioma, espacios, `-`, `'` y `.`. Si no pasa, no se hace ninguna petición y el campo muestra el error.
- **¿La ubicación aparece en Logcat?** No. No hay ningún `Log` ni `println` en el código (lo busqué). El interceptor de OkHttp solo existe en debug y tapa `latitude`, `longitude` y ahora también `name` (lo que busca el usuario).

### Qué estaba mal o no entendía

- **No entendía** por qué Android no volvía a mostrar el diálogo tras denegar dos veces. Es una protección contra las apps que insisten. La única pista es `shouldShowRequestPermissionRationale()`: antes de la primera petición también devuelve `false`, así que solo sirve para detectar el caso «permanente» **justo después** de una denegación.
- `getCurrentLocation()` puede devolver `null`, por ejemplo con la ubicación del sistema desactivada o en un emulador sin posición. Sin comprobarlo, la app intentaría pedir el tiempo de una ubicación nula.
- El Fused Location Provider necesita **Google Play Services**. En un emulador con imagen «AOSP» (sin Google) falla, y eso también se trata como «ubicación no disponible» en lugar de cerrar la app.
- El buscador manda en la URL lo que escribe el usuario (`name=`). Es un dato suyo, así que también lo oculto en el log.
- Al añadir el segundo repositorio, la traducción de excepciones del paso 3 quedaba copiada en dos sitios.
- Lint avisaba de:
  - «%d letras» debería ser un `<plurals>`.
  - `mipmap-anydpi-v26` sobra con `minSdk 26`.
  - «momento» estaba mal escrito: lint revisaba `values/` como si fuera inglés.

### Qué cambié y por qué

- Si no hay posición, `LocationException.Unavailable` muestra el aviso «Comprueba que la ubicación del móvil está activada…» y se queda la previsión anterior.
- `redactQueryParams("latitude", "longitude", "name")`.
- `withNetworkErrors { }` en `data/remote/NetworkErrors.kt`, usado por los dos repositorios.
- Los dos Retrofit (previsión y geocoding) comparten un único `OkHttpClient`, con los mismos timeouts y logs.
- `<plurals>` para los mensajes con números (en español con `one`, `many` y `other`).
- `tools:locale="es"` en `values/strings.xml`.
- Renombré `mipmap-anydpi-v26` a `mipmap-anydpi`.
- El `Context` que recibe `AppContainer` es el de la `Application`, no el de una `Activity`, para no retener la `Activity` en memoria.

### Qué probé

- `./gradlew assembleDebug assembleRelease lintDebug`: compila. Lint da 0 errores, y los únicos avisos que quedan piden subir versiones; mantengo las del proyecto de clase.
- **Validación**, con un test temporal (luego borrado):

| Texto | Resultado |
|---|---|
| `""`, `"   "` | `EMPTY` |
| `"V"` | `TOO_SHORT` |
| 51 letras | `TOO_LONG` |
| `"Valencia123"`, `"<script>"` | `INVALID_CHARACTERS` |
| `" Valencia "`, `"L'Alcúdia"`, `"São Paulo"`, `"St. Louis"` | válido |

- **Búsqueda real:** «Valencia» devuelve 5 resultados con región y país (España, Venezuela, Estados Unidos, Filipinas, Ecuador). «xqzwv» devuelve una lista vacía, y la app muestra «No hemos encontrado ninguna ciudad».
- **En el emulador:** usa una imagen con **Google Play** y fija la posición en *Extended controls → Location*.
  - [x] Al abrir la app **no** se pide ningún permiso (`ACCESS_COARSE_LOCATION` y `POST_NOTIFICATIONS` siguen en `granted=false`).
  - [x] «Usar mi ubicación» → sale la explicación → «Ahora no» → no pasa nada.
  - [x] «Usar mi ubicación» → «Continuar» → el diálogo del sistema solo ofrece **«Approximate»** (COARSE) → **Denegar** → aviso «puedes buscar una ciudad». Validación: vacío, «V» y «Valencia123» muestran su error **sin hacer ninguna petición**; «xqzwv» → «No hemos encontrado ninguna ciudad». Buscar «Madrid» → 5 resultados → elegir España → previsión de Madrid.
  - [x] **Denegar** otra vez → «Android ya no volverá a preguntar» + botón «Abrir ajustes de la app». Pulsar de nuevo: no sale ningún diálogo.
  - [ ] Conceder el permiso en Ajustes y volver: la app **empieza sola** a buscar la ubicación («Buscando tu ubicación…») ✔. Pero en el emulador **no llega ninguna posición**: ver «Pruebas finales» (requiere activar *Location Accuracy*).
  - [x] Girar el móvil con la explicación abierta: sigue abierta. Girarlo con «Sevilla» escrito en el buscador: el texto no se pierde.

---

## Paso 5 · Compartir y abrir en el mapa

### Prompt

> **Contexto:** App del tiempo en Kotlin con Compose y MVVM. La pantalla muestra la previsión de un `Place` (ciudad buscada o «Mi ubicación» con coordenadas redondeadas). Ya distingue cuándo el permiso de ubicación se ha denegado para siempre (`LocationMessage.PERMISSION_PERMANENTLY_DENIED`).
>
> **Tarea:** Conectar la app con otras apps del móvil:
> 1. Botón **Compartir**: envía el resumen del día con el selector de apps del sistema.
> 2. Botón **Ver en el mapa**: abre las coordenadas del lugar en la app de mapas que tenga el usuario, sea cual sea.
> 3. Si el permiso de ubicación se denegó para siempre, un botón que lleve a los ajustes de la app.
> 4. Explícame cuáles de esos intents son implícitos y cuáles explícitos.
>
> **Restricciones:** Sin librerías nuevas. Si no hay app de mapas, la app no puede cerrarse. El texto compartido sale de `strings.xml` con argumentos (es/en) y lleva solo lo necesario. Los intents se lanzan desde la UI (necesitan `Context`), no desde el ViewModel.
>
> **Formato:** Solo los archivos nuevos o cambiados con su ruta, y para cada intent su acción, sus datos y qué pasa si nadie lo atiende.

### Qué generó

- `ui/weather/ExternalIntents.kt`:

| Función | Intent | Datos | Si nadie lo atiende |
|---|---|---|---|
| `shareText()` | `ACTION_SEND`, `type = "text/plain"`, envuelto en `Intent.createChooser(...)` | `EXTRA_TEXT` con el resumen | `false` → Snackbar «No hay ninguna app con la que compartir» |
| `openInMap()` | `ACTION_VIEW` | `geo:0,0?q=lat,lon(Nombre)` | `false` → Snackbar «No hay ninguna app de mapas instalada» |
| `openAppSettings()` | `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` | `package:com.example.apptiempo` | `false` → Snackbar |

- `buildShareText()`: arma el texto con `share_text` y 6 argumentos (lugar, cielo, temperatura actual, máxima, mínima y lluvia). Si falta la lluvia usa `share_text_no_rain`, y si no hay días, `share_text_now_only`.
- `WeatherScreen`:
  - Botones «Compartir» y «Ver en el mapa» bajo los días, como en el diseño.
  - `SnackbarHost` en el `Scaffold` para los avisos.
  - `LifecycleResumeEffect`: al volver a la app, si antes se había denegado el permiso y ahora está concedido, usa la ubicación.
- `PlaceSection`: botón «Abrir ajustes de la app» que solo aparece con `PERMISSION_PERMANENTLY_DENIED`.

**¿Implícitos o explícitos?** Los tres son **implícitos**: dicen *qué* quiero hacer (enviar texto, ver un lugar, ver ajustes) y Android busca qué app lo resuelve. Un intent **explícito** nombra la clase concreta, como `Intent(context, MainActivity::class.java)`. Lo usaré en el paso 7 para que la notificación abra nuestra app.

### Revisa antes de seguir

- **Si no hay app de mapas, ¿la app no se cierra?** No se cierra. `startActivity()` lanza `ActivityNotFoundException` cuando ninguna app atiende el intent. `startSafely()` la captura y devuelve `false`, y la pantalla muestra un Snackbar. No uso `resolveActivity()` para comprobarlo antes, porque desde Android 11 (*package visibility*) devuelve `null` aunque haya apps, salvo que declares `<queries>` en el manifiesto. Capturar la excepción es más sencillo y no hay que declarar nada.
- **¿El texto compartido sale de `strings.xml` con argumentos?** Sí: `%1$s` lugar, `%2$s` cielo, `%3$d` ahora, `%4$d` máxima, `%5$d` mínima y `%6$d` lluvia. Los argumentos van numerados para que cada idioma pueda ordenarlos a su manera. Ejemplo: «El tiempo hoy en Valencia: Parcialmente nuboso, 18° ahora (máx. 21° / mín. 12°), 10 % de probabilidad de lluvia. Datos: Open-Meteo.com».
- **¿Hacen falta las coordenadas exactas?** **No**:
  - El texto compartido **no lleva coordenadas**, solo el nombre del lugar (o «Mi ubicación»). Mandar mi posición a un chat no aporta nada a la previsión y descubre dónde estoy.
  - Para el mapa sí hacen falta, porque es su función. Las de «Mi ubicación» ya vienen **redondeadas a 2 decimales** (~1 km) desde el paso 4, y las de una ciudad buscada son públicas.

### Qué estaba mal o no entendía

- Sin protección, llamar a `startActivity()` con un `geo:` en un móvil sin app de mapas (por ejemplo, un emulador sin Google Play) **cierra la app** con `ActivityNotFoundException`.
- **Los decimales dependen del idioma.** `String.format("%.4f", 39.47)` con el móvil en español da `"39,4700"`, y `geo:0,0?q=39,4700,-0,3800` es un URI roto: la coma separa latitud y longitud. Lo comprobé con un programa Java:
  - con `es-ES`: `39,4700`
  - con `Locale.ROOT`: `39.4700`
- El nombre del lugar va en el URI, así que hay que codificarlo con `Uri.encode()`. «Mi ubicación» lleva espacio y tilde, y un nombre con paréntesis rompería el formato.
- **No entendía** por qué al volver de Ajustes, después de activar el permiso, la app seguía mostrando «permiso denegado»: nadie volvía a comprobarlo.
- Lint recomendaba `String.toUri()` (KTX) en vez de `Uri.parse()`.

### Qué cambié y por qué

- `startSafely()`: captura `ActivityNotFoundException` y avisa con un Snackbar en vez de cerrar la app.
- `String.format(Locale.ROOT, ...)` para las coordenadas y `Uri.encode()` para la etiqueta.
- `LifecycleResumeEffect`: al volver a la app comprueba el permiso, y si ahora está concedido usa la ubicación directamente.
- `createChooser`: siempre sale el selector, aunque el usuario tenga una app «por defecto» para compartir.
- `toUri()` en vez de `Uri.parse()`.

### Qué probé

- `./gradlew assembleDebug assembleRelease lintDebug`: compila, lint da 0 errores y ningún aviso aparte de los de versiones nuevas.
- Formato de decimales: la comprobación de `es-ES` frente a `Locale.ROOT` de la sección anterior.
- **En el emulador (el «Funciona si»):**
  - [x] **Compartir** → selector del sistema con el texto «El tiempo hoy en Madrid: Nublado, 10 °C ahora (máx. 11 °C / mín. 6 °C), 95 % de probabilidad de lluvia. Datos: Open-Meteo.com» (sin coordenadas) → Mensajes lo recibe y pide destinatario.
  - [x] **Ver en el mapa** → Google Maps abre la chincheta «Madrid» en **40.4165, -3.7026** (con punto aunque la app esté en español).
  - [x] Con Google Maps desactivado: aparece «No hay ninguna app de mapas instalada.» y la app sigue abierta (mismo proceso).
  - [x] Denegar dos veces → «Abrir ajustes de la app» → abre «App info» de la app → conceder Ubicación → volver: empieza a buscar la ubicación sola (la posición no llega en el emulador, ver paso 4).
  - [x] Con la app en inglés: «Weather today in Valencia: Cloudy, 17°C now (high 17°C / low 10°C), 8% chance of rain…».

---

## Paso 6 · Agitar para actualizar

### Prompt

> **Contexto:** App del tiempo en Kotlin con Compose y MVVM. `WeatherViewModel.loadForecast()` recarga la previsión y la pantalla pasa por «cargando». La pantalla (`WeatherScreen`) es la única de la app.
>
> **Tarea:** Que la app reaccione al movimiento: al agitar el móvil se recarga la previsión.
> 1. Acelerómetro con `SensorManager`. Detecta una sacudida con un **umbral** de fuerza y un **tiempo mínimo** entre sacudidas. Explícame cómo se calcula la fuerza.
> 2. El listener se registra cuando la pantalla se muestra y se quita al salir (ciclo de vida).
> 3. Feedback inmediato al detectarla: vibración o animación.
> 4. Opcional: si el móvil tiene barómetro, mostrar la presión.
>
> **Restricciones:** Sin librerías nuevas. La lógica de detección, separada de Android para poder probarla. Sin permisos nuevos si se pueden evitar. Si el móvil no tiene acelerómetro (o barómetro), la app funciona igual. Textos en `strings.xml` (es/en).
>
> **Formato:** Solo los archivos nuevos o cambiados con su ruta, los valores elegidos (umbral, tiempo, frecuencia de muestreo) y por qué.

### Qué generó

- `ui/sensors/ShakeDetector.kt`: la lógica pura, sin Android.
  - Fuerza = `√(x² + y² + z²) / 9,80665`, en «g»: el móvil quieto marca 1 g, la gravedad, esté como esté orientado.
  - Es una sacudida si la fuerza llega a **2,5 g** y han pasado al menos **1000 ms** desde la anterior.
- `ui/sensors/SensorEffects.kt`:
  - `ShakeEffect(onShake)`: registra el acelerómetro con `SENSOR_DELAY_UI` (~16 lecturas/s) dentro de `LifecycleResumeEffect`, y lo quita en `onPauseOrDispose`. Usa `rememberUpdatedState` para llamar siempre al `onShake` más reciente.
  - `rememberPressureHpa()`: el barómetro (`TYPE_PRESSURE`) con el mismo ciclo de vida, redondeado a hPa enteros.
  - `hasAccelerometer()`.
- `WeatherViewModel.onShake()`: recarga, salvo que ya esté cargando.
- `WeatherScreen`:
  - Al detectar la sacudida: `LocalHapticFeedback.performHapticFeedback(LongPress)` (vibración corta) y una animación de «temblor» horizontal de 400 ms (`Animatable` + `keyframes` + `graphicsLayer { translationX }`).
  - La presión «Presión: 1013 hPa» bajo el estado del cielo.
  - La pista «Agita el móvil para actualizar», como en el diseño.

**Valores elegidos:**

| Valor | Por qué |
|---|---|
| Umbral 2,5 g | En reposo hay 1 g; andar o dejar el móvil en la mesa no pasa de ~1,5 g. Una sacudida voluntaria pasa de 2,5 g, así que no salta sin querer. |
| 1000 ms entre sacudidas | Una sacudida dura entre 0,5 y 1 s, y todas sus lecturas fuertes cuentan como una sola. |
| `SENSOR_DELAY_UI` (~60 ms) | Con ~16 lecturas por segundo basta para notar el movimiento, y gasta menos que `SENSOR_DELAY_GAME` o `FASTEST`. |

### Revisa antes de seguir

- **Sin el tiempo mínimo, ¿cuántas recargas lanza una sacudida?** Lo medí con un test temporal que simula el acelerómetro: lecturas cada 60 ms, gravedad en Z y una oscilación de ±30 m/s² a 4 Hz en X durante 1 s.

| Caso simulado | Recargas |
|---|---|
| Una sacudida de 1 s **sin** tiempo mínimo | **8** |
| Una sacudida de 1 s **con** 1 s mínimo | **1** |
| Dos sacudidas separadas 3 s, con mínimo | 2 |
| Móvil en reposo 5 s | 0 |
| Andando (±4 m/s², 2 Hz) 5 s | 0 |

  Sin el tiempo mínimo, cada lectura que pasa del umbral (dos por cada vaivén) lanzaría una recarga: 8 peticiones a la API por una sola sacudida. Además, como `loadForecast()` cancela la anterior, la pantalla parpadearía en «cargando».

### Qué estaba mal o no entendía

- **No entendía** por qué el móvil quieto no marca 0: el acelerómetro mide también la gravedad (9,8 m/s²). Por eso se usa el **módulo** del vector dividido entre g: da 1 en reposo, esté como esté orientado el móvil, y se puede comparar con un umbral fijo.
- Sin el tiempo mínimo salían 8 recargas por sacudida (ver tabla).
- Para vibrar con `Vibrator` hace falta declarar el permiso `VIBRATE`. En el paso 8 hay que revisar que el manifiesto solo pida lo necesario.
- Si el listener se registra una vez (por ejemplo en `onCreate`) y no se quita, sigue leyendo el sensor con la app en segundo plano: gasta batería y podría recargar sin que nadie mire.
- Al detectar la sacudida, la pantalla cambia a «cargando», así que una animación sobre la previsión no se vería. La animación tiene que ir sobre el contenedor.
- Si `onShake` cambiara y el listener guardara la versión vieja, llamaría a una función desactualizada. `rememberUpdatedState` lo evita sin volver a registrar el listener.

### Qué cambié y por qué

- Tiempo mínimo de 1 s entre sacudidas: 8 recargas → 1.
- **Vibración con la háptica de Compose** (`LocalHapticFeedback`), que usa la del sistema y **no necesita permiso**, más la animación de temblor en el `Box` que contiene el estado.
- `LifecycleResumeEffect`: el sensor solo se lee con la pantalla visible (`ON_RESUME` → registrar, `ON_PAUSE` → quitar). Lo mismo con el barómetro.
- `ShakeDetector` no depende de Android (copia la constante de la gravedad), así que se puede probar sin móvil.
- `onShake()` no recarga si ya está cargando.
- Si no hay acelerómetro, `ShakeEffect` no hace nada y se oculta la pista: queda el botón «Actualizar». Si no hay barómetro, no se muestra la presión.
- La presión se guarda redondeada: si solo cambian las décimas, no se vuelve a dibujar la pantalla.

### Qué probé

- `./gradlew assembleDebug assembleRelease lintDebug`: compila, con 0 errores y sin avisos de código.
- La simulación de la tabla anterior, con un test temporal que después borré junto con JUnit.
- `git diff` del manifiesto: no se ha añadido ningún permiso.
- **En el emulador (el «Funciona si»):** en *Extended controls → Virtual sensors → Device pose*, mover el teléfono virtual rápido de un lado a otro.
  - [x] Simulando el acelerómetro (`adb emu sensor set acceleration`, 6 picos de ±30 m/s² en < 1 s): **1 sola recarga**. La vibración no se puede comprobar en el emulador.
  - [x] Otra sacudida 1,5 s después: recarga otra vez (1). Movimiento suave de ~1,3 g: 0 recargas.
  - [x] Con la app en segundo plano y agitando: **0** recargas (el listener está quitado).
  - [x] Cambiar la presión del sensor virtual a 987,6 hPa: «Presión: 1013 hPa» pasa a «Presión: 988 hPa» en directo.
  - [x] No hizo falta: con el sensor virtual por comandos se llega al umbral.

---

## Paso 7 · Aviso de lluvia

### Prompt

> **Contexto:** App del tiempo en Kotlin con Compose y MVVM. `OpenMeteoWeatherRepository` descarga la previsión de un `Place` y el ViewModel la muestra con 4 estados. Las dependencias están en `AppContainer`, creado en `WeatherApplication`.
>
> **Tarea:** Avisar aunque la app esté cerrada si mañana va a llover, y funcionar sin conexión:
> 1. Guarda la última previsión en **Room** y muéstrala al abrir, sin esperar a la red. Si la red falla, sigue mostrándola con un aviso.
> 2. Una tarea periódica con **WorkManager** que solo se ejecute con conexión, programada una sola vez aunque se abra la app muchas veces.
> 3. Si la probabilidad de lluvia de mañana supera un umbral, una **notificación**. Al tocarla se abre la app con un intent **explícito**. Que no repita el aviso del mismo día.
> 4. El permiso de notificaciones en Android 13 o superior, pedido cuando el usuario quiere el aviso.
>
> **Restricciones:** Solo Room (con KSP) y WorkManager como librerías nuevas. El worker no usa la ubicación en segundo plano. El intervalo, 15 minutos o más. Textos en `strings.xml` (es/en). El ViewModel y el worker solo hablan con el repositorio.
>
> **Formato:** Solo los archivos nuevos o cambiados con su ruta, las dependencias y permisos nuevos, y el esquema de las tablas.

### Qué generó

- **Dependencias:**

| Dependencia | Para qué |
|---|---|
| `room-runtime` y `room-ktx` 2.8.5 | Base de datos con funciones `suspend`. |
| `room-compiler` (con `ksp(...)`) | Genera en compilación la implementación del DAO y comprueba el SQL. |
| Plugin `com.google.devtools.ksp` 2.3.16 | Procesador de anotaciones de Kotlin. |
| `work-runtime-ktx` 2.11.2 | `CoroutineWorker` y la programación de tareas. |

- **Permiso:** `POST_NOTIFICATIONS`.
- **Room** (`data/local/`):
  - `CachedForecastEntity`, tabla `cached_forecast`, **una sola fila** con `id = 0`: lugar, tiempo actual, `days` (lista guardada como JSON por un `@TypeConverter`) y `updatedAtMillis`.
  - `RainAlertEntity`, tabla `rain_alert`: `notifiedForDate`, la fecha ya avisada.
  - `WeatherDao`, con `@Query` y `@Upsert`.
  - `WeatherDatabase` (versión 1) y `CacheMapper` (modelo ↔ entidad).
- **Repositorio:** `getForecast()` guarda en Room cada previsión descargada **bien** (un error nunca borra la buena). Además: `getCachedForecast()`, `wasRainAlertSentFor()` y `markRainAlertSent()`.
- **Modelo:** `Forecast.updatedAt: Instant`.
- **ViewModel:**
  - Al arrancar, muestra la caché y después pide a la red.
  - `Success` tiene ahora `isRefreshing` y `refreshError`. Si falla la red con una previsión del mismo lugar en pantalla, **la mantiene** y avisa, en vez de pasar a error.
- **Pantalla:** barra de progreso fina al actualizar, «Actualizado: 18:45», un aviso «No se ha podido actualizar. Estás viendo la previsión guardada (18:45)» con «Reintentar», y el botón «☂ Avisarme si mañana va a llover».
- **`work/RainCheckWorker`** (`CoroutineWorker`):
  1. Lee el último lugar guardado y descarga su previsión (de paso, actualiza la caché).
  2. Si `days[1]` (mañana) tiene ≥ **70 %** de lluvia y no se ha avisado ya para esa fecha, notifica.
  3. Sin red devuelve `Result.retry()`; con error del servidor, `Result.failure()`.
  4. `schedule()` usa `enqueueUniquePeriodicWork("rain_check", KEEP, …)` con `NetworkType.CONNECTED`.
- **`work/RainNotifier`:** el canal «Avisos de lluvia» y la notificación «Mañana lloverá (80 %)» / «Coge el paraguas ☂ · Valencia», con `PendingIntent.getActivity(..., Intent(context, MainActivity::class.java), FLAG_IMMUTABLE)`.
- **`WeatherApplication.onCreate()`:** crea el canal y llama a `RainCheckWorker.schedule()`.
- **`res/drawable/ic_notification_rain.xml`:** icono de paraguas, de un solo color.

### Revisa antes de seguir

- **¿El intervalo es de 15 minutos o más?** Sí. **15 min en debug**, para poder probarlo, y **3 horas en release** (`BuildConfig.DEBUG`). 15 minutos es el mínimo que permite WorkManager: si pides menos, lo sube a 15 solo. Para avisar de la lluvia de mañana bastan unas pocas comprobaciones al día, y menos ejecuciones = menos batería.
- **¿Se programa una sola vez aunque se abra la app muchas veces?** Sí. `schedule()` se llama en cada arranque, pero `enqueueUniquePeriodicWork` con el nombre `"rain_check"` y `ExistingPeriodicWorkPolicy.KEEP` mira si ya hay una tarea con ese nombre: si la hay, **no hace nada**. Con `REPLACE` (o un `enqueue` normal) cada apertura reiniciaría el contador o crearía tareas duplicadas.
- **¿El intent de la notificación es explícito?** Sí: `Intent(context, MainActivity::class.java)` nombra la clase exacta, así que solo puede abrir nuestra app, nunca otra que se declare capaz de atenderlo. Va dentro de un `PendingIntent` con `FLAG_IMMUTABLE`, obligatorio desde Android 12: nadie puede modificar el intent.

### Qué estaba mal o no entendía

- **KSP 2.2.10-2.0.2** (la versión «a juego» con Kotlin 2.2.10) **no compilaba** con AGP 9: *«Using kotlin.sourceSets DSL to add Kotlin sources is not allowed with built-in Kotlin»*. AGP 9 trae Kotlin integrado, y las versiones viejas de KSP añaden su código generado como no está permitido.
- Si el worker notificara cada vez que encuentra lluvia, con 15 minutos de intervalo saldría el mismo aviso hasta 4 veces por hora, aunque el usuario lo quitara.
- Al pulsar «Actualizar» o agitar, el ViewModel pasaba a `Loading` y la previsión desaparecía. Con modo avión, en vez de la previsión guardada se veía un error: justo lo contrario del «Funciona si».
- **No entendía** cómo sabría el worker de qué lugar avisar. Con la ubicación del usuario haría falta `ACCESS_BACKGROUND_LOCATION`, un permiso mucho más delicado. Usa las coordenadas de la última previsión guardada.
- Room no sabe guardar una `List<...>` en una columna: necesita un `@TypeConverter`.
- Si el JSON guardado estuviera dañado, leer la caché lanzaría una excepción al abrir la app.
- El manifiesto **final** (el que mezcla el de las librerías) tiene permisos que yo no puse, de WorkManager: `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED` y `FOREGROUND_SERVICE`. Lo vi en el manifiesto combinado de release.

### Qué cambié y por qué

- KSP a **2.3.16**: desde la 2.3, KSP ya no va atado a la versión de Kotlin y soporta el Kotlin integrado de AGP 9.
- Tabla `rain_alert`: guarda la fecha ya avisada, así hay como mucho un aviso por día de lluvia.
- `loadForecast()`: si ya se ve una previsión del mismo lugar, se mantiene con `isRefreshing`; si falla, `refreshError` muestra el aviso «previsión guardada». Desde el estado de error, «Reintentar» sigue pasando por «cargando» (lo que pedía el paso 3).
- `getCachedForecast()` captura `SerializationException` y `DateTimeParseException` y devuelve `null`: con una caché dañada, se tira de la red.
- `conditionFromName()`: si en una versión futura desaparece un valor del enum, la fila vieja se lee igual.
- El botón «Avisarme si mañana va a llover» solo aparece si aún no se puede notificar.
  - Si se deniega para siempre, el Snackbar ofrece ir a **Ajustes**.
  - En Android < 13, o si el usuario apagó las notificaciones a mano, el botón lleva directamente a Ajustes, porque no hay diálogo que pedir.
- Los permisos que añade WorkManager quedan apuntados para revisarlos en el paso 8.

### Qué probé

- `./gradlew assembleDebug assembleRelease lintDebug`: compila. Lint da 0 errores; los avisos que quedan son de versiones nuevas. Dejé `work` en 2.11.2 a propósito, porque 2.12 es muy reciente.
- **Test temporal** (luego borrado junto con JUnit):

| Prueba | Resultado |
|---|---|
| `Forecast` → entidad → JSON de días → entidad → `Forecast` | idéntico (`true`) |
| JSON guardado | `[{"date":"2026-12-17","maxTemperature":21.0,…,"condition":"PARTLY_CLOUDY"}…]` |
| Mañana 80 % | avisa |
| Mañana 69 % | no avisa |
| Mañana sin dato de lluvia | no avisa |
| Solo hay un día | no avisa |

- **En el emulador:**
  - [x] Abrir con red (Madrid), cerrar la app (`force-stop`), **modo avión** y abrir: se ve **la previsión de Madrid** al instante con «No se ha podido actualizar. Estás viendo la previsión guardada (15:10)».
  - [x] Con modo avión, agitar: la previsión no desaparece y sigue el aviso. Quitar el modo avión y «Reintentar»: se actualiza y el aviso desaparece.
  - [x] Pulsar «☂ Avisarme si mañana va a llover» → diálogo del sistema → Permitir → el botón desaparece.
  - [x] Tras abrir la app 3 veces, `adb shell dumpsys jobscheduler` muestra **1 solo** trabajo `RainCheckWorker`, con la restricción **CONNECTIVITY**.
  - [x] Madrid (mañana 78 %): a los 15 min el worker se ejecutó solo y llegó «Mañana lloverá (78 %) · Coge el paraguas ☂ · Madrid». Al tocarla se abrió `MainActivity` y la notificación desapareció. En la tabla `rain_alert` quedó `2026-12-19`, así que no se repite para ese día. (Forzarlo antes de hora no funciona: WorkManager responde «being executed before schedule».)

---

## Paso 8 · Revisión de seguridad

### Prompt

> **Contexto:** App del tiempo terminada en Kotlin con Compose y MVVM: Retrofit/OkHttp contra Open-Meteo, ubicación COARSE, intents, sensores, Room como caché y WorkManager para el aviso de lluvia. Las dependencias están en `AppContainer`.
>
> **Tarea:** Repasar la app antes de darla por terminada:
> 1. Guarda en **DataStore** las preferencias: unidades (°C o °F) y la última ciudad elegida. Al abrir la app se usa esa ciudad, y la unidad se aplica a todas las temperaturas, también al texto compartido.
> 2. Revisa el **manifiesto final** (el combinado con las librerías): que solo pida los permisos que se usan, y qué componentes quedan exportados.
> 3. Comprueba que **no hay claves ni secretos** en el código.
> 4. Comprueba que **Logcat no muestra coordenadas ni datos personales**.
> 5. Dime si hay algún otro sitio por donde se puedan escapar datos del usuario.
>
> **Restricciones:** Solo DataStore Preferences como librería nueva. Las temperaturas se siguen guardando en °C (caché y API). Textos en `strings.xml` (es/en).
>
> **Formato:** Solo los archivos nuevos o cambiados con su ruta, y una lista de comprobaciones con qué miré y qué salió.

### Qué generó

- **Dependencia:** `androidx.datastore:datastore-preferences` 1.2.1.
- `data/model/TemperatureUnit.kt`: el enum `CELSIUS`/`FAHRENHEIT` y `Double.toUnit(unit)` (°F = °C × 9/5 + 32, redondeado).
- `data/preferences/UserPreferencesRepository.kt`:
  - `preferences: Flow<UserPreferences>`; si el archivo no se puede leer, usa los valores por defecto en vez de cerrar la app.
  - `setTemperatureUnit()` y `setLastPlace()`, que guarda nombre, coordenadas, región e `isCurrentLocation`.
- `AppContainer`: `Context.userPreferencesDataStore by preferencesDataStore("user_prefs")`, una sola instancia por proceso.
- **ViewModel:**
  - `temperatureUnit: StateFlow` (con `stateIn`) y `onTemperatureUnitChange()`.
  - Al arrancar: el último lugar de DataStore (o Valencia), y la caché de Room solo si es de ese lugar.
  - `changePlace()` guarda cada lugar nuevo.
- **Worker:** avisa del último lugar de DataStore (o, si no hay, del de la caché).
- **Pantalla:** selector °C/°F (`SingleChoiceSegmentedButtonRow`) junto al nombre del lugar. La temperatura actual, las máximas y las mínimas se convierten con `toUnit()`. El texto compartido usa «18 °C» / «64 °F».
- **Manifiesto:** `FOREGROUND_SERVICE` con `tools:node="remove"`.
- **`data_extraction_rules.xml` y `backup_rules.xml`:** excluyen `weather.db` y `datastore/user_prefs.preferences_pb` de la copia de seguridad.

### Revisa antes de seguir

**1. ¿El manifiesto solo pide los permisos que se usan?** Revisé el manifiesto **final** de release (`app/build/intermediates/merged_manifest/release/.../AndroidManifest.xml`), no solo el mío, porque las librerías añaden los suyos:

| Permiso | Lo añade | ¿Se usa? |
|---|---|---|
| `INTERNET` | yo | Sí: Open-Meteo. |
| `ACCESS_COARSE_LOCATION` | yo | Sí: «Usar mi ubicación». FINE no, porque no hace falta (paso 4). |
| `POST_NOTIFICATIONS` | yo | Sí: aviso de lluvia (Android 13+). |
| `WAKE_LOCK` | WorkManager | Sí: mantiene la CPU despierta mientras se ejecuta el worker. |
| `ACCESS_NETWORK_STATE` | WorkManager | Sí: comprueba la restricción `NetworkType.CONNECTED`. |
| `RECEIVE_BOOT_COMPLETED` | WorkManager | Sí: vuelve a programar la tarea periódica tras reiniciar el móvil. Sin él, el aviso se pararía hasta abrir la app. |
| `FOREGROUND_SERVICE` | WorkManager | **No**: solo para `setForeground()` (trabajos largos), que no uso. **Lo quito** con `tools:node="remove"`. |
| `…DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | androidx.core | Interno, con nivel de firma: solo lo puede tener nuestra propia app. Protege los receivers dinámicos. |

No hay `ACCESS_FINE_LOCATION`, `ACCESS_BACKGROUND_LOCATION` ni `VIBRATE` (en el paso 6 usé la vibración háptica, que no necesita permiso).

**Componentes exportados** (que otras apps pueden abrir):
- `MainActivity`: obligatorio, es la del lanzador.
- `SystemJobService` (WorkManager): protegido con `BIND_JOB_SERVICE`, así que solo lo puede llamar el sistema.
- `DiagnosticsReceiver` y `ProfileInstallReceiver`: protegidos con `DUMP`, solo `adb` y el sistema.

Además: `usesCleartextTraffic` no está activado, así que todo va por https (paso 3), y el `PendingIntent` de la notificación es `FLAG_IMMUTABLE` (paso 7).

**2. ¿Hay claves o secretos en el código?** No. Busqué `api_key`, `secret`, `token`, `password`, `bearer` y `authorization` en el código, en `gradle.properties` y en `build.gradle.kts`. Solo aparecía `CancellationToken` (de la ubicación), que no es un secreto. Open-Meteo **no necesita clave**. Si algún día hiciera falta una, no debería ir en el código ni en git: en `local.properties` (ignorado por git) y pasada con `BuildConfig`, o mejor detrás de un servidor propio, porque cualquier clave dentro de un APK se puede extraer.

**3. ¿Logcat muestra coordenadas o datos personales?** No:
- No hay ningún `Log.x(…)`, `println`, `printStackTrace` ni `System.out` en el código (lo busqué).
- El único log es el `HttpLoggingInterceptor`. Solo existe en debug (`if (BuildConfig.DEBUG)`), y en ese log `latitude`, `longitude` y `name` (lo que busca el usuario) salen como `██` (lo probé en el paso 3).
- En release el interceptor ni se añade.
- Los mensajes de `WeatherException` («Error HTTP 400»…) no llevan datos del usuario y no se escriben en ningún sitio.

**4. Otro sitio por donde se escapaban datos: la copia de seguridad.** Las reglas de la plantilla estaban vacías, así que Android **subía todo a la copia de Google Drive**: `weather.db` y `user_prefs`, con las coordenadas de «Mi ubicación». Ahora se excluyen de la copia en la nube y de la transferencia entre dispositivos. Solo se pierde la unidad elegida al restaurar, y la previsión se vuelve a descargar.

### Qué estaba mal o no entendía

- **No sabía** que el manifiesto final no es el mío: las librerías añaden permisos y componentes al compilar. Hay que mirar el manifiesto combinado, o la pestaña *Merged Manifest* de Android Studio.
- WorkManager declaraba `FOREGROUND_SERVICE` aunque la app no lo usa.
- `allowBackup="true"` con reglas vacías: copia de seguridad completa en la nube, ubicación incluida.
- El texto compartido decía «18°». Con el selector de unidades, quien lo recibe no sabe si son °C o °F.
- Si la unidad se pidiera a la API (`temperature_unit=fahrenheit`), al cambiarla habría que volver a descargar, y la caché de Room tendría valores en unidades distintas según el día.
- Leer DataStore puede lanzar `IOException` si el archivo está dañado, y sin protección la app se cerraría al arrancar.
- El primer test temporal falló con `initializationError`: la función de test devolvía un `Boolean` (el último `file.delete()`), y JUnit exige que devuelva `void`.

### Qué cambié y por qué

- `FOREGROUND_SERVICE` fuera del manifiesto final con `tools:node="remove"`.
- `weather.db` y `user_prefs` excluidos de la copia de seguridad (Android 12+ y anteriores).
- **Temperaturas siempre en °C** en la API, en Room y en el modelo. Solo se convierten al mostrarlas. Cambiar de unidad es instantáneo y no gasta red.
- Texto compartido con la unidad («18 °C», «64 °F»), con `share_text` cambiado a argumentos `%s`.
- `catch` de `IOException` en el `Flow` de DataStore: con un archivo dañado se usan los valores por defecto.
- Al arrancar, la caché solo se muestra si es del mismo lugar que el guardado en DataStore.

### Qué probé

- `./gradlew assembleDebug assembleRelease lintDebug`: compila, lint da 0 errores y los únicos avisos son de versiones nuevas.
- Manifiesto final de release, con un script que lee el XML: la tabla de permisos y los componentes exportados de arriba.
- **Test temporal** (luego borrado junto con JUnit):

| Prueba | Resultado |
|---|---|
| 0 °C / 100 °C / −40 °C / 18 °C / 21,4 °C | 32 °F / 212 °F / −40 °F / 64 °F / 71 °F |
| DataStore vacío | `CELSIUS`, sin lugar |
| Guardar °F y «Madrid» | se lee igual |
| **Nueva instancia sobre el mismo archivo** (= reabrir la app) | sigue `FAHRENHEIT` y «Madrid» |

- Búsquedas de secretos, de `Log`/`println` y de `"http://"` en el código: ninguna coincidencia.
- **En el emulador:**
  - [x] Cambiar a **°F**: todo cambia al momento (10 °C → 51 °F, máx. 11 → 52) y **0 peticiones** de red.
  - [x] Con Madrid elegida, cerrar la app del todo y abrirla: sale **Madrid** y en **°F**.
  - [x] Compartir en °F: «El tiempo hoy en Madrid: Nublado, 51 °F ahora (máx. 52 °F / mín. 43 °F…».
  - [x] Logcat durante «Usar mi ubicación» y búsquedas: la app no escribe coordenadas (0 líneas con su PID); el log de red muestra `latitude=██`, `longitude=██` y `name=██`.
  - [x] Manifiesto final revisado (con un script sobre el manifiesto combinado de release): los permisos de la tabla, sin `FOREGROUND_SERVICE`.

---

## Pruebas finales en el emulador

Probé la app completa en un emulador Pixel con Android API 37 y Google Play, controlándolo con `adb`: capturas, toques, `adb emu geo fix` para la posición, `adb emu sensor set` para el acelerómetro y el barómetro, modo avión con `cmd connectivity` y `dumpsys` para permisos, trabajos y notificaciones. Los resultados están marcados en la lista «En el emulador» de cada paso.

### Qué falló y qué cambié

| Problema | Causa | Cambio |
|---|---|---|
| «Usar mi ubicación» se quedaba ~15 s en «Buscando tu ubicación…» y acababa en «No hemos podido obtener tu ubicación». | `PRIORITY_BALANCED_POWER_ACCURACY` solo usa Wi-Fi y antenas (proveedor de red). En el emulador está apagado (`location_providers_allowed=gps`), y lo mismo pasa en un móvil con la «Precisión de la ubicación de Google» desactivada. | `FusedLocationProvider` prueba primero BALANCED; si no da posición, la última conocida (`lastLocation`); y si tampoco, `PRIORITY_HIGH_ACCURACY`. |
| La explicación del permiso decía «No la guardamos ni la compartimos». | Desde el paso 7 la previsión de «Mi ubicación» se guarda en Room, desde el paso 8 el lugar en DataStore, y las coordenadas se envían a Open-Meteo para pedir el tiempo. El texto prometía algo falso. | Ahora dice: «Usamos tu ubicación aproximada solo para pedir a Open-Meteo el tiempo de tu zona. Se guarda únicamente en este móvil, para recordar el último lugar…». |

### Lo que no se pudo probar en el emulador

- **Recibir la posición real con «Usar mi ubicación».** Aunque se añadió `HIGH_ACCURACY`, Google Play Services **no enciende el GPS para una app que solo tiene el permiso COARSE**: `dumpsys location` muestra el GPS en `ProviderRequest[OFF]`. En el emulador solo funciona si se activa *Ajustes → Ubicación → Servicios de ubicación → Location Accuracy*, que pide aceptar el consentimiento de Google. En un móvil real esa opción suele venir activada. Comprobado hasta ahí: la petición del permiso, la explicación, la denegación una y dos veces, el botón a Ajustes y la vuelta automática a buscar la ubicación.
- **La vibración de la sacudida**: el emulador no vibra. La recarga sí se comprobó.
