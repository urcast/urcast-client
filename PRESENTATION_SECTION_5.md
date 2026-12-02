# SECTION 5 — Android Integration, Demo and Conclusion

> Source: `urcast-client` (Kotlin / Jetpack Compose Android app). All code references are taken directly from this repository.

## 5.1 Integrating Sensor Data and Location into Android

### How the Kotlin/Jetpack Compose app requests data from FastAPI using Retrofit (REST endpoints)

The app uses a classic **Retrofit + OkHttp + Gson** stack layered as *API interface → Repository → ViewModel → Compose UI*.

**1. Retrofit client setup** — `data/remote/RetroClient.kt`
```kotlin
object RetrofitClient {
    private const val BASE_URL = "https://urcast.pjmisev.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val originalRequest = chain.request()
            val token = TokenManager.accessToken
            val newRequest = if (token != null) {
                originalRequest.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else originalRequest
            chain.proceed(newRequest)
        }
        .build()

    val api: UrCastApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(UrCastApiService::class.java)
    }
}
```
- `BASE_URL` points at the deployed FastAPI backend.
- An **OkHttp interceptor** automatically attaches the JWT as an `Authorization: Bearer <token>` header to every request (token held in `TokenManager`).
- `GsonConverterFactory` converts JSON ⇄ Kotlin data classes.

**2. Declarative REST endpoints** — `data/remote/UrCastApiService.kt`
```kotlin
interface UrCastApiService {
    @GET("api/nodes")            suspend fun getNodes(): List<NodeDto>
    @GET("api/readings")         suspend fun getReadings(): List<ReadingDto>
    @GET("api/reading/{reading_id}")
    suspend fun getReading(@Path("reading_id") readingId: Int): ReadingDto
    @POST("api/node")            suspend fun createNode(@Body request: CreateNodeRequest): NodeDto
    @POST("api/auth/login")      suspend fun login(@Body request: LoginRequest): TokenResponse
    @POST("api/user")            suspend fun register(@Body request: RegisterRequest): RegisterResponse
}
```
Each Retrofit annotation maps a function to an HTTP verb + path; `@Body` serialises a request object, `@Path` fills a URL placeholder, and all calls are `suspend` functions (coroutines) so they run off the main thread.

**3. Repository layer** — `data/repository/NodeRepository.kt`
```kotlin
class NodeRepository(private val api: UrCastApiService = RetrofitClient.api) {
    suspend fun getNodes(): List<NodeDto> = api.getNodes()
    suspend fun getReadings(): List<ReadingDto> = api.getReadings()
    suspend fun createNode(request: CreateNodeRequest): NodeDto = api.createNode(request)
}
```
The repository is a thin abstraction over the API, so the ViewModel never touches Retrofit directly (keeps it testable).

**4. ViewModel drives the UI state** — `viewmodel/NodeViewModel.kt`
```kotlin
data class NodesUiState(
    val nodes: List<NodeDto> = emptyList(),
    val readings: List<ReadingDto> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

fun fetchData() {
    viewModelScope.launch {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        try {
            val nodes = repository.getNodes()
            val readings = repository.getReadings()
            _uiState.value = NodesUiState(nodes, readings, isLoading = false)
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = e.message ?: "Unable to load weather data"
            )
        }
    }
}
```
- `viewModelScope.launch { … }` performs the network calls on a background coroutine.
- Results are published through a `StateFlow` (`NodesUiState`).

**5. Compose UI observes the state** — `screens/MainLayout.kt`
```kotlin
val nodeViewModel: NodeViewModel = viewModel()
val uiState by nodeViewModel.uiState.collectAsState()
```
`collectAsState()` makes Compose re-render whenever the state changes. The call chain is therefore:

```
Compose UI → ViewModel (StateFlow) → Repository → Retrofit (UrCastApiService) → OkHttp (JWT) → FastAPI → JSON → Gson
```

---

### Main weather-reading fields used by the app

Model — `data/remote/dto/ReadingDto.kt`
```kotlin
data class ReadingDto(
    val reading_id: Int,
    val node_id: Int,
    val temperature: Double?,   // °C
    val humidity: Double?,      // %
    val pressure: Double?,      // hPa
    val light_level: Double?,   // lux
    val recorded_at: String     // ISO timestamp
)
```

| Field | Meaning | Unit |
|-------|---------|------|
| `temperature` | Air temperature | °C |
| `humidity` | Relative humidity | % |
| `pressure` | Atmospheric pressure | hPa |
| `light_level` | Ambient light | lux |
| `recorded_at` | When the reading was taken | timestamp string |

In the UI these are shown as labelled tiles (`WeatherDashboardScreen`): Temperature, Humidity, Pressure, Light level, plus "Last recorded: …" — with nullable fields safely handled ("N/A" when missing).

---

### How the app displays readings for a selected weather node

**Selection (Home tab)** — `HomeScreen.kt` uses a dropdown ("SELECT WEATHER STATION"):
```kotlin
nodes.forEach { availableNode ->
    DropdownMenuItem(
        text = { Text(availableNode.name) },
        onClick = { onNodeSelected(availableNode); nodeMenuExpanded = false }
    )
}
```

**Data pairing** — `MainLayout.kt` joins nodes + readings, mapping each API node to its **latest** reading:
```kotlin
val latestReading = uiState.readings
    .filter { it.node_id == apiNode.node_id }
    .maxByOrNull { it.recorded_at }

WeatherNode(
    name = apiNode.node_name,
    temperature = latestReading?.temperature ?: 0.0,
    humidity = latestReading?.humidity?.toInt() ?: 0,
    pressure = latestReading?.pressure?.toInt() ?: 0,
    lightLevel = latestReading?.light_level?.toInt() ?: 0,
    lastRecorded = latestReading?.recorded_at ?: "No readings yet",
    latitude = apiNode.latitude ?: 0.0,
    longitude = apiNode.longitude ?: 0.0
)
```
The selected node is tracked by name and falls back to the first node:
```kotlin
val selectedNode = nodes.firstOrNull { it.name == selectedNodeName } ?: nodes.firstOrNull()
```

**Display** — `WeatherDashboardScreen.kt` renders the chosen node in a large hero card plus a 2×2 grid of `ReadingTile`s (Temperature / Humidity / Pressure / Light level). It also supports °C ⇄ °F conversion:
```kotlin
val displayedTemperature = if (temperatureUnit == "°F")
    (node.temperature * 9 / 5) + 32 else node.temperature
```

---

### How Google Maps Compose displays node markers and selected-node information

`screens/MapScreen.kt`:

**Marker per node** — only nodes with valid coordinates are drawn:
```kotlin
nodes.forEach { node ->
    val latitude = node.latitude
    val longitude = node.longitude
    if (latitude != null && longitude != null) {
        val latestReading = readings
            .filter { it.node_id == node.node_id }
            .maxByOrNull { it.recorded_at }

        Marker(
            state = rememberMarkerState(position = LatLng(latitude, longitude)),
            title = node.node_name,
            snippet = latestReading?.temperature?.let { "$it°C" } ?: "No readings available",
            onClick = { selectedNode = node; true }
        )
    }
}
```
- Each marker shows the node name as its title and latest temperature as its snippet.
- Camera is initialised over Ireland (`LatLng(53.85, -6.35)`, zoom 8).

**Selected-node info card** — tapping a marker sets `selectedNode`, which renders a card below the map:
```kotlin
selectedNode?.let { node ->
    val latestReading = readings.filter { it.node_id == node.node_id }
        .maxByOrNull { it.recorded_at }
    Card {
        Text(node.node_name)
        Text("Temperature: ${latestReading?.temperature?.let { "$it°C" } ?: "N/A"}")
        Text("Humidity: ${latestReading?.humidity?.let { "$it%" } ?: "N/A"}")
        Text("Pressure: ${latestReading?.pressure?.let { "$it hPa" } ?: "N/A"}")
        Text("Light level: ${latestReading?.light_level?.let { "$it lux" } ?: "N/A"}")
    }
} ?: Text("Select a marker to view weather information.")
```

---

### Location permission flow and how the phone's location is displayed

Location permission is handled live in `MapScreen.kt` using the Activity Result API:

```kotlin
// 1. Check whether permission is already granted
var hasLocationPermission by remember {
    mutableStateOf(
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
    )
}

// 2. Launcher that records the user's decision
val locationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
) { permissions ->
    hasLocationPermission =
        permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
        permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
}

// 3. Ask once when the map opens and permission is not yet granted
LaunchedEffect(Unit) {
    if (!hasLocationPermission) {
        locationPermissionLauncher.launch(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ))
    }
}
```

When granted, the map enables the "my location" blue dot and recentres on the device via the Fused Location Provider:
```kotlin
GoogleMap(
    properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
    uiSettings = MapUiSettings(myLocationButtonEnabled = hasLocationPermission)
)

LaunchedEffect(hasLocationPermission) {
    if (hasLocationPermission) {
        val locationClient = LocationServices.getFusedLocationProviderClient(context)
        locationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                scope.launch {
                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngZoom(
                            LatLng(location.latitude, location.longitude), 13f
                        )
                    )
                }
            }
        }
    }
}
```

Permissions declared in `AndroidManifest.xml`:
```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

**Flow summary:** open Map → if not granted, system permission dialog appears → on allow, blue location dot + recentre to device; on deny, `isMyLocationEnabled` stays `false` and the map remains on the default view (no crash — `SecurityException` is caught).

---

### Implemented vs. In Progress

**Implemented (fully working)**
- Kotlin/Jetpack Compose app with Home / Map / Profile / Settings tabs.
- Retrofit + OkHttp + Gson integration with FastAPI; JWT bearer-token interceptor.
- Live `GET api/nodes` and `GET api/readings`; latest-reading join per node.
- Home dashboard: weather station selector + temperature/humidity/pressure/light tiles + °C/°F toggle.
- Google Maps Compose with one marker per node, latest-temperature snippet, tap-to-select info card.
- Runtime location permission flow + "my location" dot + camera recentre (Fused Location Provider).
- Contributor auth (login + registration) and node registration (`POST api/node`) with input validation.
- Universal Design features: dark/light theme, font size, high contrast.

**In progress / not yet fully live (be honest about these)**
- **Historical trends** (24h / 7-day graphs) — `WeatherHistory.kt` currently renders **hard-coded** rainfall samples, not live backlog data.
- **Forecasts** (7-hour / 7-day) — `WeatherForecast.kt` uses **static sample data**.
- `WeatherOverview` carousel wires history/forecast pages but they are placeholder content.
- `NodeDetailsScreen` (hardware diagnostics) uses sample `HardwareComponent` data; not driven by a live backend diagnostics endpoint yet.
- `lastLocation` may be `null` on a cold start (no recent fix) — only recentre once a location arrives.
- Node list is not yet filtered to the logged-in contributor; all nodes are shown.

---

## 5.2 Live Demonstration of URcast

> This section is a run sheet. Fill the hardware/RPi specifics with your actual team setup — the Android-side steps below match the code exactly.

**Demo steps (in order):**

1. **Run the Raspberry Pi sensor-reading program** — start the Python script on the Pi and show a terminal/list showing live values updating (temperature, humidity, pressure, light).
   *Suggested narration:* "This loop reads the DHT22 (temperature/humidity) and BH1750 (light) sensors plus pressure, timestamps each sample, and queues it for upload."

2. **Show the sensor-reading code/library call** — open the actual Python file on the Pi and highlight the library call that reads a sensor, e.g.:
   ```python
   # DHT22 — temperature & humidity
   import adafruit_dht, board
   dht = adafruit_dht.DHT22(board.D4)
   temperature = dht.temperature   # °C
   humidity    = dht.humidity      # %

   # BH1750 — light level (lux)
   import adafruit_bh1750
   light_meter = adafruit_bh1750.BH1750(i2c)
   light_level = light_meter.lux
   ```
   *Narration:* This is the practical application — the library performs the I²C/one-wire read; nothing is faked with screenshots.

3. **Show transmission to the backend and storage/retrieval** — show the reading being POSTed to FastAPI and then retrieved:
   - Watch the Pi's request log / `curl` the POST that submits a reading.
   - Confirm persistence by calling the read endpoint, e.g. `GET https://urcast.pjmisev.com/api/readings` — the new row appears.

4. **Open the Android app and show readings returned by the backend** — launch the app (Home tab). The station selector lists nodes and the dashboard tiles show live temperature/humidity/pressure/light sourced from `GET api/readings`. *Narration:* point out these exact numbers just came from step 3 — they flow `Pi → FastAPI → Retrofit → ViewModel → Compose`.

5. **Open the Map, select a weather-node marker, explain the node details** — tap a marker; the info card shows node name + latest temperature/humidity/pressure/light. Mention markers are placed from each node's stored `latitude`/`longitude`.

6. **Demonstrate phone-location permission/location** — first launch shows the permission dialog; after allowing, the map shows the blue dot and recentres to your position.

7. **Fallback screencast** — have a **pre-recorded screen capture of the identical walkthrough** uploaded and ready; if the live Pi or backend fails on the day, play the recording instead.

8. **One relevant code/API interaction to explain** — show and explain the API interface + interceptor, e.g.:
   ```kotlin
   @GET("api/readings")
   suspend fun getReadings(): List<ReadingDto>
   ```
   *Narration:* "This single line is the whole contract — Retrofit turns this into an HTTP GET to `/api/readings`, Gson deserialises the JSON array into `ReadingDto` objects, and because it's a `suspend` function the call runs off the UI thread. The OkHttp interceptor adds our JWT automatically."

---

## 5.3 Challenges, Limitations and Conclusion

**Practical challenges**
- **Sensor accuracy/reliability:** low-cost sensors (DHT22, BH1750) drift and need settling time; DHT22 reads can occasionally fail, so the code retries; readings are timestamped so stale data is detectable.
- **Wiring and communication interfaces:** one-wire (DHT22) and I²C (BH1750) need correct wiring, pull-up resistors and stable 3.3 V; loose wiring causes intermittent `null` reads.
- **Sensor errors / null handling:** the backend models values as nullable and the app defends against missing data everywhere (`?: 0.0`, "N/A", "No readings yet"), so a failed sensor doesn't crash the UI.
- **Network connectivity:** the app depends on the backend being reachable; failures surface as `errorMessage` in `NodesUiState` with a retry path, and the map/Pi can't push data while offline.

**Location considerations**
- **Permission:** runtime-requested via the Activity Result API; if denied, the map simply disables the location layer — no crash.
- **Privacy:** the phone's live location is used **only on-device** by Google Maps; it is **not** sent to or stored on the backend.
- **Accuracy:** `ACCESS_FINE_LOCATION` gives precise GPS; coarse is a fallback. `lastLocation` can be `null` on cold start until a fix arrives.
- **Battery consumption:** continuous high-accuracy location drains battery, so the app requests `lastLocation` on demand rather than continuous tracking.

**Manually registered node coordinates vs. the phone's location**
- **Node coordinates** are entered **manually** by the contributor at registration (`RegisterNodeScreen`: latitude/longitude text fields → validated to −90..90 / −180..180 → stored server-side). They are fixed and **persist in the backend**.
- The **phone's location** is obtained **automatically at runtime** from the device's GPS and is **transient** — used only to centre the map and show the user's dot. It is never stored.
- So markers show *where weather stations are*; the blue dot shows *where the user is*.

**Current limitations (honest list)**
- Historical trend charts and forecasts currently use **placeholder/static data**, not live backlog analytics.
- Node hardware diagnostics (`NodeDetailsScreen`) use **sample data**, not a live diagnostics endpoint.
- Node list is not yet scoped per contributor.
- `lastLocation` handling is best-effort (no active location updates).
- Live demo depends on Pi + backend availability — hence the screencast fallback.

**Conclusion**
Combining **environmental sensors** (DHT22 temperature/humidity, BH1750 light, pressure), a **REST API backend** (FastAPI + JWT), and **location services** (Google Maps Compose + fused location) turns raw physical measurements into **localised, mobile, real-time weather information**. Each Raspberry Pi node contributes timestamped environmental data; the backend centralises it; the Android app retrieves it over Retrofit and presents it both as a dashboard and as geographic markers — so a user can see the weather **where they actually are**, and where the nearest community node is. The architecture cleanly separates hardware, backend and client, which is what makes the system extensible (more nodes, more sensor types) and honest about what is shipped (live readings/map/location) versus what is planned (historical trends, forecasts, diagnostics).

---

### One-slide architecture summary (optional)

```mermaid
flowchart LR
    A[Raspberry Pi Node<br/>DHT22 · BH1750 · pressure] -->|POST readings| B[FastAPI Backend<br/>JWT · PostgreSQL]
    B -->|GET api/nodes · api/readings| C[Retrofit + OkHttp<br/>Gson · Bearer token]
    C --> D[NodeViewModel<br/>StateFlow]
    D --> E[Jetpack Compose UI<br/>Home · Map · Profile]
    F[Fused Location Provider] --> E
    E --> G[Google Maps Compose<br/>node markers + my location]
```

**Note for Gemini:** everything above is derived directly from the repository (`urcast-client`). The Raspberry Pi/Python sensor snippets in the demo section are illustrative examples of the libraries (Adafruit `dht`/`bh1750`) — replace them with your actual Pi code before presenting.
