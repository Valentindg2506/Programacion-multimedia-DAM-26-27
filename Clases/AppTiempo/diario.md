# Diario de desarrollo · App del tiempo

App del tiempo en Kotlin con Jetpack Compose. Tarea del Tema 2.
Una entrada por paso: qué pedí, qué generó, qué estaba mal o no entendía y qué cambié.

## Resumen

| Paso | Qué pedí (resumen) | Qué generó | Qué estaba mal o no entendía | Qué cambié y por qué |
|---|---|---|---|---|
| 1 | Esqueleto Compose + MVVM con modelo de previsión, ViewModel con `StateFlow`, 4 estados con datos falsos y textos en `strings.xml` (es/en). | Proyecto copiado de la plantilla de Android Studio: `minSdk 24`, dependencias de test (JUnit, Espresso, ui-test), colores dinámicos y un `Text("Hello Android")` en `MainActivity`. | `LocalDate` (`java.time`) no existe por debajo de la API 26. Las dependencias de test no se usan. Los colores dinámicos cambian el diseño según el fondo de pantalla. Si el modelo guarda textos, no se traducen al cambiar el idioma. | `minSdk 26`; quito las dependencias de test; tema sin color dinámico; el modelo usa el enum `WeatherCondition` y el error guarda un `ErrorType`, y la UI elige el texto con `stringResource`. (Diapos 7-13, 20-21) |
| 2 | Pedir la previsión a Open-Meteo con Retrofit + OkHttp + conversor JSON desde una corrutina del ViewModel, para coordenadas fijas, y traducir el código del tiempo a texto e icono propios. | `OpenMeteoApi` (Retrofit), DTOs `@Serializable`, mapper, `OpenMeteoWeatherRepository`, permiso INTERNET e icono dibujado con `Canvas`. | El ViewModel solo capturaba `IOException`: un error 500 (`HttpException`) o un JSON raro (`SerializationException`) cerrarían la app. La API puede devolver `null` en la probabilidad de lluvia. El JSON trae campos que no están en los DTO. | El repositorio convierte esas excepciones en `IOException` (así el ViewModel no conoce Retrofit). `List<Int?>` para la lluvia. `ignoreUnknownKeys = true`. `timezone=auto` para que los días sean los locales. (Diapos 6, 9, 11) |
| 3 | Distinguir sin conexión, tiempo agotado, error del servidor y respuesta mal formada, con un mensaje para cada caso en `strings.xml` y botón Reintentar; tiempos de espera en OkHttp y logs solo en debug. | `WeatherException` (sealed) con un caso por error, el repositorio traduce cada excepción, `ErrorType` en la UI, timeouts y `HttpLoggingInterceptor` con `BuildConfig.DEBUG`. | El paso 2 lo convertía todo en `IOException`: un mensaje para todo. El orden de los `catch` importa (`SocketTimeoutException` es una `IOException`). Si las listas del JSON tenían distinto tamaño, el mapper lanzaba `IndexOutOfBounds` sin capturar. El log `BASIC` escribe la URL con las coordenadas. | Un tipo propio por caso, sin `catch (e: Exception)`. El mapper valida tamaños y fechas. `redactQueryParams` tapa `latitude` y `longitude` (requiere OkHttp 5). `buildConfig = true` (en AGP 8+ viene apagado). (Diapos 10, 12) |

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
  - [ ] Al abrir sale «Cargando…» y después la previsión real de Valencia. La temperatura coincide con open-meteo.com.
  - [ ] «Actualizar» vuelve a pedir los datos.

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
  - [ ] Abrir la app en **modo avión**: aparece «No hay conexión a internet…».
  - [ ] Quitar el modo avión y pulsar **Reintentar**: sale «Cargando…» y después la previsión.
  - [ ] Girar la pantalla con el error visible: el error se mantiene.
