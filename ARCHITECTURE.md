# Earthquakes App — Architecture

> **Single Source of Truth** for the system structure, data flow, and global versioning.
> Modify only on code structure changes or version bumps.

## Global Version

**v1.0** (2026-06-18) — Data source magnitude filter removed; OkHttp logging; programmatic fragment containers; Baidu marker customization; debug log instrumentation.

| Subsystem | Version | Notes |
|---|---|---|
| Android app | v1.0 | `versionCode=1`, `versionName="1.0"` (unchanged per project guidance) |
| USGS API integration | v1.0 | No `minmagnitude`, `orderby=time` |
| Map abstraction | v1.0 | Google + Baidu providers |
| Repository | v1.0 | Pass-through DTO → Domain mapping |

## Module Map

```
┌─────────────────────────────────────────────────────────────┐
│ MainActivity                                                │
│   └─ NavHostFragment (Jetpack Navigation)                  │
│        ├─ EarthquakeListFragment                            │
│        │    └─ EarthquakeListViewModel                      │
│        │         └─ EarthquakeRepository                    │
│        │              └─ UsgsApiService (Retrofit)          │
│        │                   └─ USGS Earthquake API           │
│        └─ EarthquakeDetailFragment                          │
│             └─ EarthquakeDetailViewModel                    │
│                  ├─ EarthquakeRepository                    │
│                  └─ IMapProvider                            │
│                       ├─ GoogleMapsProvider                 │
│                       └─ BaiduMapsProvider                  │
└─────────────────────────────────────────────────────────────┘
```

## Layer Responsibilities

| Layer | Responsibility | Key Classes |
|---|---|---|
| **UI** | Fragment + programmatic Views, observe UiState | `EarthquakeListFragment`, `EarthquakeDetailFragment`, `EarthquakeAdapter` |
| **ViewModel** | Hold UiState via StateFlow, orchestrate data fetch | `EarthquakeListViewModel`, `EarthquakeDetailViewModel` |
| **Repository** | Data source abstraction, pass-through DTO→Domain | `EarthquakeRepository` |
| **Network** | Retrofit interface, OkHttp client, DTOs | `UsgsApiService`, `RetrofitFactory`, `*Dto` |
| **Map** | Map adapter interface + platform impls | `IMapProvider`, `MapProviderFactory`, `GoogleMapsProvider`, `BaiduMapsProvider` |
| **Domain** | Pure Kotlin models, no Android deps | `Earthquake` |
| **Util** | Helpers (date formatting, etc.) | `DateUtils` |
| **App** | Application class, SDK initialization, DI | `EarthquakeApp` |

## Data Flow

```
Fragment.uiState (StateFlow)
   ↓ observes
ViewModel._uiState (MutableStateFlow)
   ↓ launches
viewModelScope.launch { repository.fetchEarthquakes() }
   ↓ suspends
EarthquakeRepository.fetchEarthquakes(startTime, endTime)
   ↓ suspends
UsgsApiService.getEarthquakes(format, startTime, endTime, orderby="time")
   ↓ HTTP GET
USGS Earthquake API → GeoJSON response
   ↓ maps
response.features.map { it.toDomain() } → List<Earthquake>
   ↓ emits
ViewModel._uiState = Success(earthquakes) | Error(msg)
   ↓
Fragment renders RecyclerView / Error / Loading
```

## USGS API Contract (v1.0)

**Endpoint**: `GET https://earthquake.usgs.gov/fdsnws/event/1/query`

| Parameter | Type | Default | Notes |
|---|---|---|---|
| `format` | String | `geojson` | |
| `starttime` | String (yyyy-MM-dd) | required | ViewModel sets to today - 30 days |
| `endtime` | String (yyyy-MM-dd) | required | ViewModel sets to today |
| `orderby` | String | `time` | New in v1.0; previously implicit |

**Removed in v1.0**: `minmagnitude` — was `7` (caused list to show only M7+ quakes, often 0–1 per month). Now all earthquakes in window are fetched. Magnitude ≥ 7.5 is a **UI-only** visual distinction in `EarthquakeAdapter`.

## Map Provider Abstraction

```
interface IMapProvider
   ├─ initialize(container, lifecycleOwner)
   ├─ addMarker(lat, lng, title, snippet)
   ├─ clearMarkers()
   ├─ cameraTo(lat, lng, zoom)
   ├─ convertCoordinates(lat, lng): LatLng   // platform-specific WGS84 transform
   ├─ type: MapType
   └─ onResume / onPause / onDestroy

MapProviderFactory.register(MapType.GOOGLE_MAPS) { ... }
MapProviderFactory.register(MapType.BAIDU_MAPS)  { ... }
```

`BaiduMapsProvider.addMarker()` (v1.0):
- Custom 48dp red circular marker (white stroke + center dot)
- `TitleOptions` semi-transparent black background, white text
- `extraInfo` Bundle stores snippet
- `onDestroy()` recycles bitmap descriptor

## Dependency Graph

```
implementation deps (app/build.gradle.kts):
  androidx.core:core-ktx
  androidx.appcompat:appcompat
  com.google.android.material:material
  androidx.constraintlayout:constraintlayout
  androidx.recyclerview:recyclerview
  androidx.lifecycle:lifecycle-viewmodel-ktx / livedata-ktx
  androidx.fragment:fragment-ktx
  androidx.navigation:navigation-fragment-ktx / navigation-ui-ktx
  com.squareup.retrofit2:retrofit:2.9.0
  com.squareup.retrofit2:converter-gson:2.9.0
  com.squareup.okhttp3:logging-interceptor:4.12.0   // NEW v1.0
  org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3
  com.google.android.gms:play-services-maps:18.2.0
  com.baidu.lbsyun:BaiduMapSDK_Map:8.1.0           // CHANGED v1.0 (was 3.62.1 local)

testImplementation:
  junit:junit:4.13.2
  io.mockk:mockk:1.13.10
  org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3
```

## Debug Instrumentation (v1.0)

| Component | TAG | What is logged |
|---|---|---|
| `EarthquakeApp` | `EarthquakeApp` | onCreate entry, Baidu SDK init success/failure |
| `RetrofitFactory` | `RetrofitFactory` | createApiService enter/done; OkHttp BODY log of all requests |
| `EarthquakeListViewModel` | `EarthquakeVM` | init, loadEarthquakes enter/request/success count/FAILED |
| `EarthquakeListFragment` | `EarthquakeList` | onViewCreated, viewModel created |
| `EarthquakeDetailFragment` | `EarthquakeDetail` | onViewCreated |

## Known Limitations

- `EarthquakeAdapter` uses `findViewWithTag` for view lookup; would benefit from explicit ViewHolder fields for perf at scale.
- `EarthquakeListViewModel.isHighMagnitude()` is dead code — the actual highlight check lives in `EarthquakeAdapter`. Consider moving to ViewModel if external use emerges.
- OkHttp BODY-level logging is active in all build variants; consider gating by `BuildConfig.DEBUG`.
- No persistent cache layer; every cold start fetches from USGS directly.
- No retry/backoff strategy on transient USGS failures.
