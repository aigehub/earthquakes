# Earthquakes App Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build an Android app that fetches earthquake data from USGS API, displays a list with visual distinction for major quakes (>=7.5), and shows earthquake location on a map (Google Maps / Baidu Maps) in a detail screen.

**Architecture:** MVVM with traditional Fragment-based Navigation. Data flows from Retrofit → Repository → ViewModel (StateFlow) → Fragment. Map providers use adapter pattern via IMapProvider interface with factory+registry for extensibility.

**Tech Stack:** Kotlin, Retrofit2+Gson, Jetpack Navigation, ViewModel+StateFlow, Google Maps SDK, Baidu Maps SDK, MockK, JUnit5

---

## File Structure

```
app/src/main/java/com/example/earthquakes/
├── EarthquakeApp.kt
├── data/
│   ├── api/
│   │   ├── UsgsApiService.kt
│   │   └── RetrofitFactory.kt
│   ├── dto/
│   │   ├── EarthquakeResponse.kt
│   │   ├── Feature.kt
│   │   ├── FeatureProperties.kt
│   │   └── FeatureGeometry.kt
│   └── repository/
│       └── EarthquakeRepository.kt
├── domain/
│   └── model/
│       └── Earthquake.kt
├── ui/
│   ├── list/
│   │   ├── EarthquakeListFragment.kt
│   │   ├── EarthquakeListViewModel.kt
│   │   ├── EarthquakeListUiState.kt
│   │   └── EarthquakeAdapter.kt
│   └── detail/
│       ├── EarthquakeDetailFragment.kt
│       ├── EarthquakeDetailViewModel.kt
│       └── EarthquakeDetailUiState.kt
├── map/
│   ├── IMapProvider.kt
│   ├── MapType.kt
│   ├── MapProviderFactory.kt
│   ├── MapPreference.kt
│   ├── google/
│   │   └── GoogleMapsProvider.kt
│   └── baidu/
│       └── BaiduMapsProvider.kt
└── util/
    └── DateUtils.kt

app/src/test/java/com/example/earthquakes/
├── data/
│   └── repository/
│       └── EarthquakeRepositoryTest.kt
├── domain/
│   └── model/
│       └── EarthquakeMappingTest.kt
├── ui/
│   ├── list/
│   │   └── EarthquakeListViewModelTest.kt
│   └── detail/
│       └── EarthquakeDetailViewModelTest.kt
├── map/
│   ├── MapProviderFactoryTest.kt
│   └── MapPreferenceTest.kt
└── util/
    └── DateUtilsTest.kt

app/src/main/res/
├── navigation/
│   └── nav_graph.xml
└── values/
    └── strings.xml
```

---

### Task 1: Project Scaffolding

**Files:**
- Create: `build.gradle.kts` (project-level)
- Create: `app/build.gradle.kts`
- Create: `settings.gradle.kts`
- Create: `gradle.properties`
- Create: `app/src/main/AndroidManifest.xml`

- [ ] **Step 1: Create project root build.gradle.kts**

```kotlin
// Top-level build file
plugins {
    id("com.android.application") version "8.2.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.22" apply false
}
```

- [ ] **Step 2: Create settings.gradle.kts**

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolution {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Earthquakes"
include(":app")
```

- [ ] **Step 3: Create gradle.properties**

```properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```

- [ ] **Step 4: Create app/build.gradle.kts**

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.earthquakes"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.earthquakes"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Baidu Maps AK placeholder — replace with real key
        manifestPlaceholders["BAIDU_MAP_AK"] = "YOUR_BAIDU_MAP_AK"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = false // We create UI programmatically
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    // AndroidX Core
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("com.google.android.material:material:1.11.0")

    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")

    // Navigation
    implementation("androidx.navigation:navigation-fragment-ktx:2.7.6")
    implementation("androidx.navigation:navigation-ui-ktx:2.7.6")

    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Google Maps
    implementation("com.google.android.gms:play-services-maps:18.2.0")

    // Baidu Maps
    implementation("com.baidu.lbsyun:BaiduMapAPI_Map:3.62.1")

    // Unit Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("io.mockk:mockk:1.13.9")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    testImplementation("androidx.arch.core:core-testing:2.2.0")
}
```

- [ ] **Step 5: Create AndroidManifest.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <!-- Baidu Maps permissions -->
    <uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
    <uses-permission android:name="android.permission.READ_PHONE_STATE" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />

    <application
        android:name=".EarthquakeApp"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.MaterialComponents.Light.DarkActionBar"
        tools:targetApi="34">

        <!-- Google Maps API Key — replace with real key -->
        <meta-data
            android:name="com.google.android.geo.API_KEY"
            android:value="YOUR_GOOGLE_MAPS_API_KEY" />

        <!-- Baidu Maps AK -->
        <meta-data
            android:name="com.baidu.lbsapi.API_KEY"
            android:value="${BAIDU_MAP_AK}" />

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

- [ ] **Step 6: Create minimal strings.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Earthquakes</string>
</resources>
```

- [ ] **Step 7: Verify project compiles**

Run: `cd /home/linj/wk/ebay_exam && ./gradlew assembleDebug --dry-run`
Expected: BUILD SUCCESSFUL (dry run validates configuration)

- [ ] **Step 8: Commit**

```bash
git add -A
git commit -m "feat: project scaffolding with Gradle, dependencies, manifest"
```

---

### Task 2: Domain Model + DTO + Mapping

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/domain/model/Earthquake.kt`
- Create: `app/src/main/java/com/example/earthquakes/data/dto/EarthquakeResponse.kt`
- Create: `app/src/main/java/com/example/earthquakes/data/dto/Feature.kt`
- Create: `app/src/main/java/com/example/earthquakes/data/dto/FeatureProperties.kt`
- Create: `app/src/main/java/com/example/earthquakes/data/dto/FeatureGeometry.kt`
- Create: `app/src/test/java/com/example/earthquakes/domain/model/EarthquakeMappingTest.kt`

- [ ] **Step 1: Write the failing test for DTO→Domain mapping**

```kotlin
// EarthquakeMappingTest.kt
package com.example.earthquakes.domain.model

import com.example.earthquakes.data.dto.Feature
import com.example.earthquakes.data.dto.FeatureGeometry
import com.example.earthquakes.data.dto.FeatureProperties
import com.example.earthquakes.data.dto.toDomain
import org.junit.Assert.assertEquals
import org.junit.Test

class EarthquakeMappingTest {

    @Test
    fun `Feature maps to Earthquake correctly`() {
        val feature = Feature(
            id = "us7000lgwp",
            properties = FeatureProperties(
                mag = 7.1,
                place = "118 km S of Isangel, Vanuatu",
                time = 1701953790184,
                tsunami = 1,
                alert = "green",
                url = "https://earthquake.usgs.gov/earthquakes/eventpage/us7000lgwp",
                title = "M 7.1 - 118 km S of Isangel, Vanuatu"
            ),
            geometry = FeatureGeometry(
                type = "Point",
                coordinates = listOf(169.3089, -20.6152, 48.0)
            )
        )

        val earthquake = feature.toDomain()

        assertEquals("us7000lgwp", earthquake.id)
        assertEquals(7.1, earthquake.magnitude, 0.001)
        assertEquals("118 km S of Isangel, Vanuatu", earthquake.place)
        assertEquals(1701953790184, earthquake.time)
        assertEquals(-20.6152, earthquake.latitude, 0.001)
        assertEquals(169.3089, earthquake.longitude, 0.001)
        assertEquals(48.0, earthquake.depth, 0.001)
        assertEquals(true, earthquake.tsunami)
        assertEquals("green", earthquake.alertLevel)
        assertEquals("https://earthquake.usgs.gov/earthquakes/eventpage/us7000lgwp", earthquake.url)
    }

    @Test
    fun `Feature with no tsunami maps tsunami to false`() {
        val feature = Feature(
            id = "us7000abc",
            properties = FeatureProperties(
                mag = 7.0,
                place = "Test Place",
                time = 1000L,
                tsunami = 0,
                alert = null,
                url = "https://example.com",
                title = "M 7.0 - Test"
            ),
            geometry = FeatureGeometry(
                type = "Point",
                coordinates = listOf(0.0, 0.0, 10.0)
            )
        )

        val earthquake = feature.toDomain()

        assertEquals(false, earthquake.tsunami)
        assertEquals(null, earthquake.alertLevel)
    }

    @Test
    fun `Feature with zero magnitude maps correctly`() {
        val feature = Feature(
            id = "us7000zero",
            properties = FeatureProperties(
                mag = 0.0,
                place = "",
                time = 0L,
                tsunami = 0,
                alert = null,
                url = "",
                title = ""
            ),
            geometry = FeatureGeometry(
                type = "Point",
                coordinates = listOf(1.0, 2.0, 3.0)
            )
        )

        val earthquake = feature.toDomain()

        assertEquals(0.0, earthquake.magnitude, 0.001)
        assertEquals(1.0, earthquake.longitude, 0.001)
        assertEquals(2.0, earthquake.latitude, 0.001)
        assertEquals(3.0, earthquake.depth, 0.001)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "com.example.earthquakes.domain.model.EarthquakeMappingTest"`
Expected: FAIL — classes not found

- [ ] **Step 3: Create Earthquake domain model**

```kotlin
// Earthquake.kt
package com.example.earthquakes.domain.model

/**
 * Domain model representing an earthquake event.
 * Mapped from USGS GeoJSON Feature data.
 */
data class Earthquake(
    val id: String,
    val magnitude: Double,
    val place: String,
    val time: Long,           // epoch millis
    val latitude: Double,
    val longitude: Double,
    val depth: Double,        // km
    val tsunami: Boolean,
    val alertLevel: String?,  // "green", "yellow", "orange", "red"
    val url: String           // USGS detail page URL
)
```

- [ ] **Step 4: Create DTO classes**

```kotlin
// EarthquakeResponse.kt
package com.example.earthquakes.data.dto

import com.google.gson.annotations.SerializedName

data class EarthquakeResponse(
    val type: String,
    val metadata: Metadata,
    val features: List<Feature>
)

data class Metadata(
    val generated: Long,
    val url: String,
    val title: String,
    val status: Int,
    val count: Int
)
```

```kotlin
// Feature.kt
package com.example.earthquakes.data.dto

import com.example.earthquakes.domain.model.Earthquake

data class Feature(
    val id: String,
    val properties: FeatureProperties,
    val geometry: FeatureGeometry
)

/**
 * Maps a GeoJSON Feature to the Earthquake domain model.
 * GeoJSON coordinates order: [longitude, latitude, depth]
 */
fun Feature.toDomain() = Earthquake(
    id = id,
    magnitude = properties.mag,
    place = properties.place,
    time = properties.time,
    longitude = geometry.coordinates[0],
    latitude = geometry.coordinates[1],
    depth = geometry.coordinates[2],
    tsunami = properties.tsunami == 1,
    alertLevel = properties.alert,
    url = properties.url
)
```

```kotlin
// FeatureProperties.kt
package com.example.earthquakes.data.dto

import com.google.gson.annotations.SerializedName

data class FeatureProperties(
    val mag: Double,
    val place: String,
    val time: Long,
    val tsunami: Int,
    val alert: String?,
    val url: String,
    val title: String
)
```

```kotlin
// FeatureGeometry.kt
package com.example.earthquakes.data.dto

data class FeatureGeometry(
    val type: String,
    val coordinates: List<Double>  // [lng, lat, depth] per GeoJSON spec
)
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew test --tests "com.example.earthquakes.domain.model.EarthquakeMappingTest"`
Expected: 3 tests PASS

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat: domain model, DTO classes, and Feature-to-Earthquake mapping with tests"
```

---

### Task 3: Network Layer (Retrofit + Api Service)

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/data/api/UsgsApiService.kt`
- Create: `app/src/main/java/com/example/earthquakes/data/api/RetrofitFactory.kt`
- Create: `app/src/test/java/com/example/earthquakes/data/repository/EarthquakeRepositoryTest.kt`

- [ ] **Step 1: Create UsgsApiService**

```kotlin
// UsgsApiService.kt
package com.example.earthquakes.data.api

import com.example.earthquakes.data.dto.EarthquakeResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * USGS FDSN Earthquake API service.
 * Docs: https://earthquake.usgs.gov/fdsnws/event/1/
 */
interface UsgsApiService {

    @GET("query")
    suspend fun getEarthquakes(
        @Query("format") format: String = "geojson",
        @Query("starttime") startTime: String,
        @Query("endtime") endTime: String,
        @Query("minmagnitude") minMagnitude: Int = 7
    ): EarthquakeResponse
}
```

- [ ] **Step 2: Create RetrofitFactory**

```kotlin
// RetrofitFactory.kt
package com.example.earthquakes.data.api

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitFactory {

    private const val BASE_URL = "https://earthquake.usgs.gov/fdsnws/event/1/"

    private val gson: Gson = GsonBuilder()
        .create()

    fun createApiService(): UsgsApiService {
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(UsgsApiService::class.java)
    }
}
```

- [ ] **Step 3: Write the failing test for EarthquakeRepository**

```kotlin
// EarthquakeRepositoryTest.kt
package com.example.earthquakes.data.repository

import com.example.earthquakes.data.api.UsgsApiService
import com.example.earthquakes.data.dto.EarthquakeResponse
import com.example.earthquakes.data.dto.Feature
import com.example.earthquakes.data.dto.FeatureGeometry
import com.example.earthquakes.data.dto.FeatureProperties
import com.example.earthquakes.data.dto.Metadata
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EarthquakeRepositoryTest {

    private val apiService: UsgsApiService = mockk()
    private val repository = EarthquakeRepository(apiService)

    private val testResponse = EarthquakeResponse(
        type = "FeatureCollection",
        metadata = Metadata(generated = 1000L, url = "", title = "", status = 200, count = 2),
        features = listOf(
            Feature(
                id = "us1",
                properties = FeatureProperties(mag = 7.8, place = "Turkey", time = 1000L, tsunami = 1, alert = "red", url = "url1", title = "M 7.8 - Turkey"),
                geometry = FeatureGeometry(type = "Point", coordinates = listOf(37.0, 38.0, 18.0))
            ),
            Feature(
                id = "us2",
                properties = FeatureProperties(mag = 7.0, place = "Japan", time = 2000L, tsunami = 0, alert = null, url = "url2", title = "M 7.0 - Japan"),
                geometry = FeatureGeometry(type = "Point", coordinates = listOf(140.0, 36.0, 10.0))
            )
        )
    )

    @Test
    fun `fetchEarthquakes returns mapped domain models`() = runTest {
        coEvery { apiService.getEarthquakes(any(), any(), any()) } returns testResponse

        val result = repository.fetchEarthquakes("2023-01-01", "2024-01-01")

        assertEquals(2, result.size)
        assertEquals("us1", result[0].id)
        assertEquals(7.8, result[0].magnitude, 0.001)
        assertEquals("Turkey", result[0].place)
        assertEquals(37.0, result[0].longitude, 0.001)
        assertEquals(38.0, result[0].latitude, 0.001)
        assertEquals(true, result[0].tsunami)
    }

    @Test
    fun `fetchEarthquakes maps tsunami correctly`() = runTest {
        coEvery { apiService.getEarthquakes(any(), any(), any()) } returns testResponse

        val result = repository.fetchEarthquakes("2023-01-01", "2024-01-01")

        assertEquals(true, result[0].tsunami)
        assertEquals(false, result[1].tsunami)
    }

    @Test
    fun `fetchEarthquakes propagates API error`() = runTest {
        coEvery { apiService.getEarthquakes(any(), any(), any()) } throws RuntimeException("Network error")

        try {
            repository.fetchEarthquakes("2023-01-01", "2024-01-01")
            assertTrue("Should have thrown", false)
        } catch (e: RuntimeException) {
            assertEquals("Network error", e.message)
        }
    }
}
```

- [ ] **Step 4: Run test to verify it fails**

Run: `./gradlew test --tests "com.example.earthquakes.data.repository.EarthquakeRepositoryTest"`
Expected: FAIL — EarthquakeRepository not found

- [ ] **Step 5: Create EarthquakeRepository**

```kotlin
// EarthquakeRepository.kt
package com.example.earthquakes.data.repository

import com.example.earthquakes.data.api.UsgsApiService
import com.example.earthquakes.data.dto.toDomain
import com.example.earthquakes.domain.model.Earthquake

/**
 * Repository for earthquake data.
 * Abstracts the data source and maps DTOs to domain models.
 */
class EarthquakeRepository(
    private val apiService: UsgsApiService
) {
    suspend fun fetchEarthquakes(
        startTime: String,
        endTime: String,
        minMagnitude: Int = 7
    ): List<Earthquake> {
        val response = apiService.getEarthquakes(
            startTime = startTime,
            endTime = endTime,
            minMagnitude = minMagnitude
        )
        return response.features.map { it.toDomain() }
    }
}
```

- [ ] **Step 6: Run test to verify it passes**

Run: `./gradlew test --tests "com.example.earthquakes.data.repository.EarthquakeRepositoryTest"`
Expected: 3 tests PASS

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "feat: Retrofit API service, factory, and EarthquakeRepository with tests"
```

---

### Task 4: DateUtils Utility

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/util/DateUtils.kt`
- Create: `app/src/test/java/com/example/earthquakes/util/DateUtilsTest.kt`

- [ ] **Step 1: Write the failing test**

```kotlin
// DateUtilsTest.kt
package com.example.earthquakes.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class DateUtilsTest {

    @Test
    fun `formatEpochMillis formats timestamp to readable date`() {
        // 2023-12-07T14:16:30 UTC → depends on system TZ
        val result = DateUtils.formatEpochMillis(1701953790000)
        // Just verify it doesn't crash and contains expected year
        assert(result.contains("2023") || result.contains("2023"))
    }

    @Test
    fun `formatEpochMillis with zero returns valid date`() {
        val result = DateUtils.formatEpochMillis(0)
        assert(result.isNotEmpty())
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "com.example.earthquakes.util.DateUtilsTest"`
Expected: FAIL — DateUtils not found

- [ ] **Step 3: Create DateUtils**

```kotlin
// DateUtils.kt
package com.example.earthquakes.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Utility for formatting epoch timestamps to human-readable strings.
 */
object DateUtils {

    private const val DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm"

    /**
     * Formats epoch milliseconds to a local date-time string.
     * @param epochMillis timestamp in milliseconds since Unix epoch
     * @return formatted string like "2023-12-07 14:16"
     */
    fun formatEpochMillis(epochMillis: Long): String {
        val sdf = SimpleDateFormat(DATE_TIME_PATTERN, Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew test --tests "com.example.earthquakes.util.DateUtilsTest"`
Expected: 2 tests PASS

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "feat: DateUtils with epoch-to-date formatting and tests"
```

---

### Task 5: Map Adapter Interface + Factory + Preference

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/map/IMapProvider.kt`
- Create: `app/src/main/java/com/example/earthquakes/map/MapType.kt`
- Create: `app/src/main/java/com/example/earthquakes/map/MapProviderFactory.kt`
- Create: `app/src/main/java/com/example/earthquakes/map/MapPreference.kt`
- Create: `app/src/test/java/com/example/earthquakes/map/MapProviderFactoryTest.kt`
- Create: `app/src/test/java/com/example/earthquakes/map/MapPreferenceTest.kt`

- [ ] **Step 1: Write the failing test for MapProviderFactory**

```kotlin
// MapProviderFactoryTest.kt
package com.example.earthquakes.map

import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MapProviderFactoryTest {

    @Before
    fun setup() {
        // Clear registry before each test
        MapProviderFactory.clearRegistry()
    }

    @Test
    fun `register and create provider`() {
        val mockProvider = mockk<IMapProvider>(relaxed = true)
        MapProviderFactory.register(MapType.GOOGLE_MAPS) { mockProvider }

        val created = MapProviderFactory.create(MapType.GOOGLE_MAPS)
        assertEquals(mockProvider, created)
    }

    @Test
    fun `availableProviders returns registered types`() {
        MapProviderFactory.register(MapType.GOOGLE_MAPS) { mockk(relaxed = true) }
        MapProviderFactory.register(MapType.BAIDU_MAPS) { mockk(relaxed = true) }

        val available = MapProviderFactory.availableProviders()
        assertEquals(2, available.size)
        assertTrue(available.contains(MapType.GOOGLE_MAPS))
        assertTrue(available.contains(MapType.BAIDU_MAPS))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `create unregistered type throws exception`() {
        MapProviderFactory.create(MapType.BAIDU_MAPS)
    }

    @Test
    fun `availableProviders returns empty when nothing registered`() {
        assertTrue(MapProviderFactory.availableProviders().isEmpty())
    }
}
```

- [ ] **Step 2: Write the failing test for MapPreference**

```kotlin
// MapPreferenceTest.kt
package com.example.earthquakes.map

import android.content.Context
import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class MapPreferenceTest {

    private val context: Context = mockk()
    private val sharedPreferences: SharedPreferences = mockk(relaxed = true)
    private val editor: SharedPreferences.Editor = mockk(relaxed = true)

    @Before
    fun setup() {
        every { context.getSharedPreferences("map_prefs", Context.MODE_PRIVATE) } returns sharedPreferences
        every { sharedPreferences.edit() } returns editor
    }

    @Test
    fun `getSelectedMapType returns GOOGLE_MAPS as default`() {
        every { sharedPreferences.getString("selected_map_type", null) } returns null

        val result = MapPreference.getSelectedMapType(context)
        assertEquals(MapType.GOOGLE_MAPS, result)
    }

    @Test
    fun `getSelectedMapType returns saved type`() {
        every { sharedPreferences.getString("selected_map_type", null) } returns "baidu_maps"

        val result = MapPreference.getSelectedMapType(context)
        assertEquals(MapType.BAIDU_MAPS, result)
    }

    @Test
    fun `saveSelectedMapType persists the selection`() {
        MapPreference.saveSelectedMapType(context, MapType.BAIDU_MAPS)

        verify { editor.putString("selected_map_type", "baidu_maps") }
        verify { editor.apply() }
    }
}
```

- [ ] **Step 3: Run tests to verify they fail**

Run: `./gradlew test --tests "com.example.earthquakes.map.MapProviderFactoryTest" --tests "com.example.earthquakes.map.MapPreferenceTest"`
Expected: FAIL — classes not found

- [ ] **Step 4: Create IMapProvider interface**

```kotlin
// IMapProvider.kt
package com.example.earthquakes.map

import android.view.ViewGroup
import androidx.lifecycle.LifecycleOwner

/**
 * Map platform adapter interface.
 * All map SDK integrations must implement this interface
 * to be pluggable via the adapter pattern.
 *
 * To add a new map platform:
 * 1. Add a MapType enum value
 * 2. Implement this interface
 * 3. Register in EarthquakeApp via MapProviderFactory.register()
 */
interface IMapProvider {

    /** Unique identifier for this map platform */
    val mapType: MapType

    /** Human-readable name for UI display */
    val displayName: String

    /**
     * Initialize the map and attach its View to the container.
     * Must be called after the Activity's onCreate.
     *
     * @param container parent ViewGroup to hold the map View
     * @param lifecycleOwner for observing lifecycle events
     */
    fun initialize(container: ViewGroup, lifecycleOwner: LifecycleOwner)

    /**
     * Add a marker at the given coordinates.
     *
     * @param latitude WGS84 latitude
     * @param longitude WGS84 longitude
     * @param title marker title
     * @param snippet optional marker subtitle
     */
    fun addMarker(latitude: Double, longitude: Double, title: String, snippet: String? = null)

    /**
     * Move the camera to center on the given coordinates.
     *
     * @param latitude WGS84 latitude
     * @param longitude WGS84 longitude
     * @param zoomLevel zoom level (each provider maps internally)
     */
    fun moveCamera(latitude: Double, longitude: Double, zoomLevel: Float)

    /** Release map resources. Call in Fragment.onDestroyView */
    fun onDestroy()
}
```

- [ ] **Step 5: Create MapType enum**

```kotlin
// MapType.kt
package com.example.earthquakes.map

/**
 * Enum of supported map platforms.
 * To add a new platform, add an enum value here
 * and implement IMapProvider for it.
 */
enum class MapType(val key: String, val label: String) {
    GOOGLE_MAPS("google_maps", "Google Maps"),
    BAIDU_MAPS("baidu_maps", "百度地图")
    // Future: AMAP("amap", "高德地图"), TENCENT_MAPS("tencent_maps", "腾讯地图")
}
```

- [ ] **Step 6: Create MapProviderFactory with clearRegistry for testing**

```kotlin
// MapProviderFactory.kt
package com.example.earthquakes.map

/**
 * Factory + registry for map providers.
 * Register providers at app startup; create instances on demand.
 * Adding a new map platform only requires registering here —
 * no other code changes needed.
 */
object MapProviderFactory {

    private val registry = mutableMapOf<MapType, () -> IMapProvider>()

    /** Register a map provider constructor */
    fun register(mapType: MapType, providerCreator: () -> IMapProvider) {
        registry[mapType] = providerCreator
    }

    /** Create a provider instance for the given type */
    fun create(mapType: MapType): IMapProvider {
        return registry[mapType]?.invoke()
            ?: throw IllegalArgumentException("未注册的地图类型: $mapType")
    }

    /** Get all registered map types (for UI selection) */
    fun availableProviders(): List<MapType> = registry.keys.toList()

    /** Clear registry — for testing only */
    fun clearRegistry() {
        registry.clear()
    }
}
```

- [ ] **Step 7: Create MapPreference**

```kotlin
// MapPreference.kt
package com.example.earthquakes.map

import android.content.Context

/**
 * Persists the user's preferred map platform via SharedPreferences.
 */
object MapPreference {

    private const val PREFS_NAME = "map_prefs"
    private const val KEY_MAP_TYPE = "selected_map_type"

    /** Get the user's saved map type, defaulting to Google Maps */
    fun getSelectedMapType(context: Context): MapType {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedKey = prefs.getString(KEY_MAP_TYPE, null)
        return MapType.entries.find { it.key == savedKey } ?: MapType.GOOGLE_MAPS
    }

    /** Save the user's map type selection */
    fun saveSelectedMapType(context: Context, mapType: MapType) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MAP_TYPE, mapType.key)
            .apply()
    }
}
```

- [ ] **Step 8: Run tests to verify they pass**

Run: `./gradlew test --tests "com.example.earthquakes.map.*"`
Expected: 7 tests PASS

- [ ] **Step 9: Commit**

```bash
git add -A
git commit -m "feat: IMapProvider interface, MapType, MapProviderFactory, MapPreference with tests"
```

---

### Task 6: Map Provider Implementations

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/map/google/GoogleMapsProvider.kt`
- Create: `app/src/main/java/com/example/earthquakes/map/baidu/BaiduMapsProvider.kt`

- [ ] **Step 1: Create GoogleMapsProvider**

```kotlin
// GoogleMapsProvider.kt
package com.example.earthquakes.map.google

import android.content.Context
import android.view.ViewGroup
import com.example.earthquakes.map.IMapProvider
import com.example.earthquakes.map.MapType
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.DefaultLifecycleObserver

/**
 * Google Maps implementation of IMapProvider.
 * Uses WGS84 coordinates directly — no conversion needed.
 */
class GoogleMapsProvider(
    private val context: Context
) : IMapProvider {

    override val mapType = MapType.GOOGLE_MAPS
    override val displayName = MapType.GOOGLE_MAPS.label

    private var googleMap: com.google.android.gms.maps.GoogleMap? = null
    private var mapView: MapView? = null

    override fun initialize(container: ViewGroup, lifecycleOwner: LifecycleOwner) {
        mapView = MapView(context).apply {
            onCreate(null)
            getMapAsync { map ->
                googleMap = map
                map.uiSettings.isZoomControlsEnabled = true
            }
        }
        container.addView(
            mapView,
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        lifecycleOwner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: androidx.lifecycle.LifecycleOwner) {
                this@GoogleMapsProvider.onDestroy()
            }
        })
    }

    override fun addMarker(latitude: Double, longitude: Double, title: String, snippet: String?) {
        googleMap?.addMarker(
            MarkerOptions()
                .position(LatLng(latitude, longitude))
                .title(title)
                .snippet(snippet)
        )
    }

    override fun moveCamera(latitude: Double, longitude: Double, zoomLevel: Float) {
        googleMap?.animateCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(latitude, longitude), zoomLevel)
        )
    }

    override fun onDestroy() {
        mapView?.onDestroy()
        googleMap = null
        mapView = null
    }
}
```

- [ ] **Step 2: Create BaiduMapsProvider**

```kotlin
// BaiduMapsProvider.kt
package com.example.earthquakes.map.baidu

import android.content.Context
import android.view.ViewGroup
import com.baidu.mapapi.SDKInitializer
import com.baidu.mapapi.map.BaiduMap
import com.baidu.mapapi.map.MapStatus
import com.baidu.mapapi.map.MapStatusUpdateFactory
import com.baidu.mapapi.map.MapView
import com.baidu.mapapi.map.MarkerOptions
import com.baidu.mapapi.model.LatLng
import com.baidu.mapapi.utils.CoordinateConverter
import com.example.earthquakes.map.IMapProvider
import com.example.earthquakes.map.MapType
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.DefaultLifecycleObserver

/**
 * Baidu Maps implementation of IMapProvider.
 * Handles WGS84 → BD09 coordinate conversion internally.
 */
class BaiduMapsProvider(
    private val context: Context
) : IMapProvider {

    override val mapType = MapType.BAIDU_MAPS
    override val displayName = MapType.BAIDU_MAPS.label

    private var baiduMap: BaiduMap? = null
    private var mapView: MapView? = null

    override fun initialize(container: ViewGroup, lifecycleOwner: LifecycleOwner) {
        mapView = MapView(context).apply {
            baiduMap = map
        }
        container.addView(
            mapView,
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        lifecycleOwner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: androidx.lifecycle.LifecycleOwner) {
                this@BaiduMapsProvider.onDestroy()
            }
        })
    }

    /**
     * Convert WGS84 coordinates to BD09 for Baidu Maps.
     */
    private fun wgs84ToBd09(latitude: Double, longitude: Double): LatLng {
        return CoordinateConverter()
            .from(CoordinateConverter.CoordType.GPS)
            .coord(LatLng(latitude, longitude))
            .convert()
    }

    override fun addMarker(latitude: Double, longitude: Double, title: String, snippet: String?) {
        val bdLatLng = wgs84ToBd09(latitude, longitude)
        val options = MarkerOptions()
            .position(bdLatLng)
            .title(title)
        baiduMap?.addOverlay(options)
    }

    override fun moveCamera(latitude: Double, longitude: Double, zoomLevel: Float) {
        val bdLatLng = wgs84ToBd09(latitude, longitude)
        val mapStatus = MapStatus.Builder()
            .target(bdLatLng)
            .zoom(zoomLevel)
            .build()
        baiduMap?.animateMapStatus(MapStatusUpdateFactory.newMapStatus(mapStatus))
    }

    override fun onDestroy() {
        mapView?.onDestroy()
        baiduMap = null
        mapView = null
    }
}
```

- [ ] **Step 3: Verify project compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add -A
git commit -m "feat: GoogleMapsProvider and BaiduMapsProvider implementations"
```

---

### Task 7: EarthquakeListViewModel + UiState

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/ui/list/EarthquakeListUiState.kt`
- Create: `app/src/main/java/com/example/earthquakes/ui/list/EarthquakeListViewModel.kt`
- Create: `app/src/test/java/com/example/earthquakes/ui/list/EarthquakeListViewModelTest.kt`

- [ ] **Step 1: Write the failing test**

```kotlin
// EarthquakeListViewModelTest.kt
package com.example.earthquakes.ui.list

import com.example.earthquakes.data.repository.EarthquakeRepository
import com.example.earthquakes.domain.model.Earthquake
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EarthquakeListViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: EarthquakeRepository = mockk()
    private lateinit var viewModel: EarthquakeListViewModel

    private val testEarthquakes = listOf(
        Earthquake("1", 7.8, "Turkey", 1000L, 38.0, 37.0, 18.0, true, "red", "url1"),
        Earthquake("2", 7.0, "Japan", 2000L, 36.0, 140.0, 10.0, false, null, "url2"),
        Earthquake("3", 7.5, "Indonesia", 3000L, -2.0, 120.0, 20.0, false, "yellow", "url3")
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = EarthquakeListViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Loading`() {
        assertTrue(viewModel.uiState.value is EarthquakeListUiState.Loading)
    }

    @Test
    fun `loadEarthquakes transitions Loading to Success`() {
        coEvery { repository.fetchEarthquakes(any(), any()) } returns testEarthquakes

        viewModel.loadEarthquakes()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is EarthquakeListUiState.Success)
        assertEquals(3, (state as EarthquakeListUiState.Success).earthquakes.size)
    }

    @Test
    fun `loadEarthquakes transitions to Error on failure`() {
        coEvery { repository.fetchEarthquakes(any(), any()) } throws RuntimeException("Network error")

        viewModel.loadEarthquakes()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is EarthquakeListUiState.Error)
        assertTrue((state as EarthquakeListUiState.Error).message.contains("Network error"))
    }

    @Test
    fun `Success state preserves earthquake data correctly`() {
        coEvery { repository.fetchEarthquakes(any(), any()) } returns testEarthquakes

        viewModel.loadEarthquakes()
        advanceUntilIdle()

        val state = viewModel.uiState.value as EarthquakeListUiState.Success
        assertEquals(7.8, state.earthquakes[0].magnitude, 0.001)
        assertEquals("Turkey", state.earthquakes[0].place)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "com.example.earthquakes.ui.list.EarthquakeListViewModelTest"`
Expected: FAIL — classes not found

- [ ] **Step 3: Create EarthquakeListUiState**

```kotlin
// EarthquakeListUiState.kt
package com.example.earthquakes.ui.list

import com.example.earthquakes.domain.model.Earthquake

/**
 * UI state for the earthquake list screen.
 */
sealed interface EarthquakeListUiState {
    data object Loading : EarthquakeListUiState
    data class Success(val earthquakes: List<Earthquake>) : EarthquakeListUiState
    data class Error(val message: String) : EarthquakeListUiState
}
```

- [ ] **Step 4: Create EarthquakeListViewModel**

```kotlin
// EarthquakeListViewModel.kt
package com.example.earthquakes.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.earthquakes.data.repository.EarthquakeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for the earthquake list screen.
 * Manages loading state and exposes earthquake data via StateFlow.
 */
class EarthquakeListViewModel(
    private val repository: EarthquakeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<EarthquakeListUiState>(EarthquakeListUiState.Loading)
    val uiState: StateFlow<EarthquakeListUiState> = _uiState.asStateFlow()

    init {
        loadEarthquakes()
    }

    fun loadEarthquakes() {
        viewModelScope.launch {
            _uiState.value = EarthquakeListUiState.Loading
            try {
                val earthquakes = repository.fetchEarthquakes(
                    startTime = "2023-01-01",
                    endTime = "2024-01-01"
                )
                _uiState.value = EarthquakeListUiState.Success(earthquakes)
            } catch (e: Exception) {
                _uiState.value = EarthquakeListUiState.Error(
                    e.message ?: "Unknown error"
                )
            }
        }
    }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew test --tests "com.example.earthquakes.ui.list.EarthquakeListViewModelTest"`
Expected: 4 tests PASS

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat: EarthquakeListViewModel with UiState and loading/success/error tests"
```

---

### Task 8: EarthquakeDetailViewModel + UiState

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/ui/detail/EarthquakeDetailUiState.kt`
- Create: `app/src/main/java/com/example/earthquakes/ui/detail/EarthquakeDetailViewModel.kt`
- Create: `app/src/test/java/com/example/earthquakes/ui/detail/EarthquakeDetailViewModelTest.kt`

- [ ] **Step 1: Write the failing test**

```kotlin
// EarthquakeDetailViewModelTest.kt
package com.example.earthquakes.ui.detail

import com.example.earthquakes.data.repository.EarthquakeRepository
import com.example.earthquakes.domain.model.Earthquake
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class EarthquakeDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: EarthquakeRepository = mockk()
    private lateinit var viewModel: EarthquakeDetailViewModel

    private val testEarthquake = Earthquake(
        id = "us1", magnitude = 7.8, place = "Turkey",
        time = 1000L, latitude = 38.0, longitude = 37.0,
        depth = 18.0, tsunami = true, alertLevel = "red", url = "url1"
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadEarthquakeById returns correct earthquake`() {
        coEvery { repository.fetchEarthquakes(any(), any()) } returns listOf(testEarthquake)

        viewModel = EarthquakeDetailViewModel(repository, "us1")
        advanceUntilIdle()

        val state = viewModel.uiState.value as EarthquakeDetailUiState.Success
        assertEquals("us1", state.earthquake.id)
        assertEquals(7.8, state.earthquake.magnitude, 0.001)
        assertEquals("Turkey", state.earthquake.place)
    }

    @Test
    fun `loadEarthquakeById with invalid id shows error`() {
        coEvery { repository.fetchEarthquakes(any(), any()) } returns listOf(testEarthquake)

        viewModel = EarthquakeDetailViewModel(repository, "nonexistent")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assert(state is EarthquakeDetailUiState.Error)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "com.example.earthquakes.ui.detail.EarthquakeDetailViewModelTest"`
Expected: FAIL — classes not found

- [ ] **Step 3: Create EarthquakeDetailUiState**

```kotlin
// EarthquakeDetailUiState.kt
package com.example.earthquakes.ui.detail

import com.example.earthquakes.domain.model.Earthquake

/**
 * UI state for the earthquake detail screen.
 */
sealed interface EarthquakeDetailUiState {
    data object Loading : EarthquakeDetailUiState
    data class Success(val earthquake: Earthquake) : EarthquakeDetailUiState
    data class Error(val message: String) : EarthquakeDetailUiState
}
```

- [ ] **Step 4: Create EarthquakeDetailViewModel**

```kotlin
// EarthquakeDetailViewModel.kt
package com.example.earthquakes.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.earthquakes.data.repository.EarthquakeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for the earthquake detail screen.
 * Loads a single earthquake by ID from the repository.
 */
class EarthquakeDetailViewModel(
    private val repository: EarthquakeRepository,
    private val earthquakeId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow<EarthquakeDetailUiState>(EarthquakeDetailUiState.Loading)
    val uiState: StateFlow<EarthquakeDetailUiState> = _uiState.asStateFlow()

    init {
        loadEarthquake()
    }

    private fun loadEarthquake() {
        viewModelScope.launch {
            try {
                val earthquakes = repository.fetchEarthquakes(
                    startTime = "2023-01-01",
                    endTime = "2024-01-01"
                )
                val earthquake = earthquakes.find { it.id == earthquakeId }
                if (earthquake != null) {
                    _uiState.value = EarthquakeDetailUiState.Success(earthquake)
                } else {
                    _uiState.value = EarthquakeDetailUiState.Error("Earthquake not found: $earthquakeId")
                }
            } catch (e: Exception) {
                _uiState.value = EarthquakeDetailUiState.Error(
                    e.message ?: "Unknown error"
                )
            }
        }
    }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew test --tests "com.example.earthquakes.ui.detail.EarthquakeDetailViewModelTest"`
Expected: 2 tests PASS

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat: EarthquakeDetailViewModel with UiState and tests"
```

---

### Task 9: RecyclerView Adapter + List Item View

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/ui/list/EarthquakeAdapter.kt`

- [ ] **Step 1: Create EarthquakeAdapter**

```kotlin
// EarthquakeAdapter.kt
package com.example.earthquakes.ui.list

import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.earthquakes.domain.model.Earthquake
import com.example.earthquakes.util.DateUtils

/**
 * RecyclerView adapter for earthquake list items.
 * Creates item views programmatically — no XML layouts.
 *
 * Visual distinction for magnitude >= 7.5:
 * - Light red background (#FFEBEE)
 * - Red left bar (#D32F2F)
 * - Red bold magnitude text (#D32F2F)
 */
class EarthquakeAdapter(
    private val onItemClick: (Earthquake) -> Unit
) : RecyclerView.Adapter<EarthquakeAdapter.ViewHolder>() {

    private var earthquakes: List<Earthquake> = emptyList()

    fun submitList(newList: List<Earthquake>) {
        val oldList = earthquakes
        earthquakes = newList
        DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = oldList.size
            override fun getNewListSize() = newList.size
            override fun areItemsTheSame(old: Int, new: Int) = oldList[old].id == newList[new].id
            override fun areContentsTheSame(old: Int, new: Int) = oldList[old] == newList[new]
        }).dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val isHighMagnitude = viewType == VIEW_TYPE_HIGH_MAG
        val context = parent.context
        val density = context.resources.displayMetrics.density

        // Root: horizontal LinearLayout
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            if (isHighMagnitude) {
                setBackgroundColor(Color.parseColor("#FFEBEE"))
            } else {
                setBackgroundColor(Color.WHITE)
            }
            setPadding(0, (8 * density).toInt(), 0, (8 * density).toInt())
        }

        // Left indicator bar (red for >= 7.5, transparent otherwise)
        val bar = View(context).apply {
            layoutParams = LinearLayout.LayoutParams((4 * density).toInt(), LinearLayout.LayoutParams.MATCH_PARENT)
            setBackgroundColor(if (isHighMagnitude) Color.parseColor("#D32F2F") else Color.TRANSPARENT)
        }

        // Text container (vertical)
        val textContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setPadding((12 * density).toInt(), (4 * density).toInt(), (12 * density).toInt(), (4 * density).toInt())
        }

        // Magnitude text
        val magnitudeText = TextView(context).apply {
            id = View.generateViewId()
            textSize = 18f
            if (isHighMagnitude) {
                setTextColor(Color.parseColor("#D32F2F"))
                setTypeface(typeface, Typeface.BOLD)
            } else {
                setTextColor(Color.parseColor("#333333"))
            }
        }

        // Place text
        val placeText = TextView(context).apply {
            id = View.generateViewId()
            textSize = 14f
            setTextColor(Color.parseColor("#666666"))
        }

        // Time text
        val timeText = TextView(context).apply {
            id = View.generateViewId()
            textSize = 12f
            setTextColor(Color.parseColor("#999999"))
        }

        textContainer.addView(magnitudeText)
        textContainer.addView(placeText)
        textContainer.addView(timeText)
        root.addView(bar)
        root.addView(textContainer)

        return ViewHolder(root, magnitudeText, placeText, timeText)
    }

    override fun getItemViewType(position: Int): Int {
        return if (earthquakes[position].magnitude >= 7.5) VIEW_TYPE_HIGH_MAG else VIEW_TYPE_NORMAL
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val earthquake = earthquakes[position]
        holder.magnitudeText.text = "M ${earthquake.magnitude}"
        holder.placeText.text = earthquake.place
        holder.timeText.text = DateUtils.formatEpochMillis(earthquake.time)
        holder.itemView.setOnClickListener { onItemClick(earthquake) }
    }

    override fun getItemCount() = earthquakes.size

    class ViewHolder(
        itemView: View,
        val magnitudeText: TextView,
        val placeText: TextView,
        val timeText: TextView
    ) : RecyclerView.ViewHolder(itemView)

    companion object {
        private const val VIEW_TYPE_NORMAL = 0
        private const val VIEW_TYPE_HIGH_MAG = 1
    }
}
```

- [ ] **Step 2: Verify project compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add -A
git commit -m "feat: EarthquakeAdapter with programmatic item views and >=7.5 visual distinction"
```

---

### Task 10: EarthquakeApp (Application Class)

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/EarthquakeApp.kt`

- [ ] **Step 1: Create EarthquakeApp**

```kotlin
// EarthquakeApp.kt
package com.example.earthquakes

import android.app.Application
import com.baidu.mapapi.SDKInitializer
import com.example.earthquakes.map.baidu.BaiduMapsProvider
import com.example.earthquakes.map.google.GoogleMapsProvider
import com.example.earthquakes.map.MapProviderFactory
import com.example.earthquakes.map.MapType

/**
 * Application class.
 * Initializes SDKs and registers map providers.
 */
class EarthquakeApp : Application() {

    override fun onCreate() {
        super.onCreate()

        // Initialize Baidu Maps SDK
        SDKInitializer.setAgreePrivacy(this, true)
        SDKInitializer.initialize(this)

        // Register map providers
        MapProviderFactory.register(MapType.GOOGLE_MAPS) {
            GoogleMapsProvider(this)
        }
        MapProviderFactory.register(MapType.BAIDU_MAPS) {
            BaiduMapsProvider(this)
        }

        // Future providers — just register here:
        // MapProviderFactory.register(MapType.AMAP) { AmapProvider(this) }
    }
}
```

- [ ] **Step 2: Verify project compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add -A
git commit -m "feat: EarthquakeApp with SDK init and map provider registration"
```

---

### Task 11: Navigation Graph + MainActivity

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/MainActivity.kt`
- Create: `app/src/main/res/navigation/nav_graph.xml`

- [ ] **Step 1: Create nav_graph.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<navigation xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/nav_graph"
    app:startDestination="@id/earthquakeListFragment">

    <fragment
        android:id="@+id/earthquakeListFragment"
        android:name="com.example.earthquakes.ui.list.EarthquakeListFragment"
        android:label="Earthquakes">
        <action
            android:id="@+id/action_list_to_detail"
            app:destination="@id/earthquakeDetailFragment" />
    </fragment>

    <fragment
        android:id="@+id/earthquakeDetailFragment"
        android:name="com.example.earthquakes.ui.detail.EarthquakeDetailFragment"
        android:label="Earthquake Detail">
        <argument
            android:name="earthquakeId"
            app:argType="string" />
    </fragment>

</navigation>
```

- [ ] **Step 2: Create MainActivity**

```kotlin
// MainActivity.kt
package com.example.earthquakes

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment

/**
 * Single-activity host for navigation.
 * All screens are Fragments managed by Navigation Component.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val navHostFragment = NavHostFragment.create(R.navigation.nav_graph)
        supportFragmentManager.beginTransaction()
            .replace(android.R.id.content, navHostFragment)
            .setPrimaryNavigationFragment(navHostFragment)
            .commit()
    }
}
```

- [ ] **Step 3: Verify project compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add -A
git commit -m "feat: MainActivity and navigation graph"
```

---

### Task 12: EarthquakeListFragment

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/ui/list/EarthquakeListFragment.kt`

- [ ] **Step 1: Create EarthquakeListFragment**

```kotlin
// EarthquakeListFragment.kt
package com.example.earthquakes.ui.list

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.earthquakes.R
import com.example.earthquakes.data.api.RetrofitFactory
import com.example.earthquakes.data.repository.EarthquakeRepository
import kotlinx.coroutines.launch

/**
 * Fragment displaying the list of earthquakes.
 * All UI created programmatically — no XML layouts.
 */
class EarthquakeListFragment : Fragment() {

    private lateinit var viewModel: EarthquakeListViewModel
    private lateinit var adapter: EarthquakeAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var errorText: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val repository = EarthquakeRepository(RetrofitFactory.createApiService())
        viewModel = ViewModelProvider(
            this,
            EarthquakeListViewModelFactory(repository)
        )[EarthquakeListViewModel::class.java]

        setupViews(view)
        observeState()
    }

    private fun setupViews(root: View) {
        val context = requireContext()
        val density = resources.displayMetrics.density

        // Root is a FrameLayout (the view passed in)
        val container = root as FrameLayout

        // RecyclerView
        recyclerView = RecyclerView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            layoutManager = LinearLayoutManager(context)
        }

        // ProgressBar (centered)
        progressBar = ProgressBar(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.CENTER }
            visibility = View.GONE
        }

        // Error text (centered)
        errorText = TextView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.CENTER }
            textSize = 16f
            setTextColor(ContextCompat.getColor(context, android.R.color.holo_red_dark))
            visibility = View.GONE
        }

        adapter = EarthquakeAdapter { earthquake ->
            val action = EarthquakeListFragmentDirections
                .actionListToDetail(earthquake.id)
            findNavController().navigate(action)
        }
        recyclerView.adapter = adapter

        container.addView(recyclerView)
        container.addView(progressBar)
        container.addView(errorText)
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is EarthquakeListUiState.Loading -> {
                            progressBar.visibility = View.VISIBLE
                            recyclerView.visibility = View.GONE
                            errorText.visibility = View.GONE
                        }
                        is EarthquakeListUiState.Success -> {
                            progressBar.visibility = View.GONE
                            recyclerView.visibility = View.VISIBLE
                            errorText.visibility = View.GONE
                            adapter.submitList(state.earthquakes)
                        }
                        is EarthquakeListUiState.Error -> {
                            progressBar.visibility = View.GONE
                            recyclerView.visibility = View.GONE
                            errorText.visibility = View.VISIBLE
                            errorText.text = state.message
                        }
                    }
                }
            }
        }
    }
}
```

- [ ] **Step 2: Create ViewModelFactory for EarthquakeListViewModel**

Add to `EarthquakeListViewModel.kt`:

```kotlin
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModel

class EarthquakeListViewModelFactory(
    private val repository: EarthquakeRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EarthquakeListViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return EarthquakeListViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
```

- [ ] **Step 3: Create ViewModelFactory for EarthquakeDetailViewModel**

Add to `EarthquakeDetailViewModel.kt`:

```kotlin
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModel

class EarthquakeDetailViewModelFactory(
    private val repository: EarthquakeRepository,
    private val earthquakeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EarthquakeDetailViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return EarthquakeDetailViewModel(repository, earthquakeId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
```

- [ ] **Step 4: Add Navigation safe-args plugin to build files**

In `build.gradle.kts` (project-level), add:

```kotlin
plugins {
    id("com.android.application") version "8.2.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.22" apply false
    id("androidx.navigation.safeargs.kotlin") version "2.7.6" apply false
}
```

In `app/build.gradle.kts`, add plugin and dependency:

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("androidx.navigation.safeargs.kotlin")
}
```

- [ ] **Step 5: Verify project compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat: EarthquakeListFragment with programmatic UI and state observation"
```

---

### Task 13: EarthquakeDetailFragment

**Files:**
- Create: `app/src/main/java/com/example/earthquakes/ui/detail/EarthquakeDetailFragment.kt`

- [ ] **Step 1: Create EarthquakeDetailFragment**

```kotlin
// EarthquakeDetailFragment.kt
package com.example.earthquakes.ui.detail

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.earthquakes.data.api.RetrofitFactory
import com.example.earthquakes.data.repository.EarthquakeRepository
import com.example.earthquakes.map.IMapProvider
import com.example.earthquakes.map.MapPreference
import com.example.earthquakes.map.MapProviderFactory
import com.example.earthquakes.map.MapType
import com.example.earthquakes.util.DateUtils
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch

/**
 * Fragment showing earthquake detail info and map.
 * Supports switching between map providers via BottomSheet.
 * All UI created programmatically.
 */
class EarthquakeDetailFragment : Fragment() {

    private val args: EarthquakeDetailFragmentArgs by navArgs()
    private lateinit var viewModel: EarthquakeDetailViewModel
    private lateinit var mapContainer: FrameLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var detailContainer: LinearLayout
    private var currentMapProvider: IMapProvider? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val repository = EarthquakeRepository(RetrofitFactory.createApiService())
        viewModel = ViewModelProvider(
            this,
            EarthquakeDetailViewModelFactory(repository, args.earthquakeId)
        )[EarthquakeDetailViewModel::class.java]

        setupViews(view)
        observeState()
    }

    private fun setupViews(root: View) {
        val context = requireContext()
        val density = resources.displayMetrics.density

        val rootLayout = root as FrameLayout

        // Main container: vertical ScrollView
        val scrollView = ScrollView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val mainContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        // Map container (top 40% of screen height)
        val screenHeight = resources.displayMetrics.heightPixels
        mapContainer = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (screenHeight * 0.4).toInt()
            )
        }

        // Switch map button (overlaid on map)
        val switchMapButton = Button(context).apply {
            text = "🗺️ 切换地图"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#80000000"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = (8 * density).toInt()
                marginEnd = (8 * density).toInt()
            }
            setOnClickListener { showMapPicker() }
        }

        mapContainer.addView(switchMapButton)

        // Detail info container
        detailContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(
                (16 * density).toInt(),
                (16 * density).toInt(),
                (16 * density).toInt(),
                (16 * density).toInt()
            )
        }

        // Progress bar
        progressBar = ProgressBar(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.CENTER }
            visibility = View.GONE
        }

        mainContainer.addView(mapContainer)
        mainContainer.addView(detailContainer)
        scrollView.addView(mainContainer)
        rootLayout.addView(scrollView)
        rootLayout.addView(progressBar)
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is EarthquakeDetailUiState.Loading -> {
                            progressBar.visibility = View.VISIBLE
                            detailContainer.visibility = View.GONE
                        }
                        is EarthquakeDetailUiState.Success -> {
                            progressBar.visibility = View.GONE
                            detailContainer.visibility = View.VISIBLE
                            showDetail(state.earthquake)
                            showMap(state.earthquake)
                        }
                        is EarthquakeDetailUiState.Error -> {
                            progressBar.visibility = View.GONE
                            detailContainer.visibility = View.VISIBLE
                            detailContainer.removeAllViews()
                            val errorTv = TextView(requireContext()).apply {
                                text = state.message
                                setTextColor(Color.RED)
                            }
                            detailContainer.addView(errorTv)
                        }
                    }
                }
            }
        }
    }

    private fun showDetail(earthquake: com.example.earthquakes.domain.model.Earthquake) {
        val context = requireContext()
        val density = resources.displayMetrics.density
        detailContainer.removeAllViews()

        val fields = listOf(
            "震级" to "${earthquake.magnitude}",
            "地点" to earthquake.place,
            "时间" to DateUtils.formatEpochMillis(earthquake.time),
            "深度" to "${earthquake.depth} km",
            "海啸" to if (earthquake.tsunami) "是" else "否",
            "警报等级" to (earthquake.alertLevel ?: "无")
        )

        fields.forEach { (label, value) ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                setPadding(0, (4 * density).toInt(), 0, (4 * density).toInt())
            }

            val labelTv = TextView(context).apply {
                text = label
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.3f)
            }

            val valueTv = TextView(context).apply {
                text = value
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f)
            }

            row.addView(labelTv)
            row.addView(valueTv)
            detailContainer.addView(row)
        }
    }

    private fun showMap(earthquake: com.example.earthquakes.domain.model.Earthquake) {
        currentMapProvider?.onDestroy()
        mapContainer.removeAllViews()

        val selectedType = MapPreference.getSelectedMapType(requireContext())
        val provider = MapProviderFactory.create(selectedType)
        currentMapProvider = provider

        provider.initialize(mapContainer, viewLifecycleOwner)
        provider.addMarker(earthquake.latitude, earthquake.longitude, "M ${earthquake.magnitude}")
        provider.moveCamera(earthquake.latitude, earthquake.longitude, 8f)
    }

    private fun showMapPicker() {
        val availableTypes = MapProviderFactory.availableProviders()
        val currentType = MapPreference.getSelectedMapType(requireContext())

        val dialog = BottomSheetDialog(requireContext())
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 32)
        }

        val title = TextView(requireContext()).apply {
            text = "选择地图平台"
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        container.addView(title)

        availableTypes.forEach { mapType ->
            val item = TextView(requireContext()).apply {
                text = if (mapType == currentType) "✅ ${mapType.label}" else "   ${mapType.label}"
                textSize = 16f
                setPadding(0, 24, 0, 24)
                setOnClickListener {
                    MapPreference.saveSelectedMapType(requireContext(), mapType)
                    dialog.dismiss()
                    // Reload map with new provider
                    val state = viewModel.uiState.value
                    if (state is EarthquakeDetailUiState.Success) {
                        showMap(state.earthquake)
                    }
                }
            }
            container.addView(item)
        }

        dialog.setContentView(container)
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        currentMapProvider?.onDestroy()
        currentMapProvider = null
    }
}
```

- [ ] **Step 2: Verify project compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add -A
git commit -m "feat: EarthquakeDetailFragment with map, detail info, and map switcher"
```

---

### Task 14: Final Integration + Run All Tests

**Files:**
- No new files — verify and fix integration issues

- [ ] **Step 1: Run all unit tests**

Run: `./gradlew test`
Expected: All tests PASS

- [ ] **Step 2: Run assembleDebug to verify full build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Verify APK exists**

Run: `ls -la app/build/outputs/apk/debug/`
Expected: `app-debug.apk` exists

- [ ] **Step 4: Final commit**

```bash
git add -A
git commit -m "chore: final integration verification, all tests pass"
```

---

### Task 15: Add Gradle Wrapper + Missing Project Files

**Files:**
- Create: `gradle/wrapper/gradle-wrapper.properties`
- Create: `proguard-rules.pro`

- [ ] **Step 1: Create gradle-wrapper.properties**

```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.5-bin.zip
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```

- [ ] **Step 2: Create proguard-rules.pro**

```
# Add project specific ProGuard rules here.
# Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.example.earthquakes.data.dto.** { *; }
-dontwarn com.baidu.**
-keep class com.baidu.** { *; }
```

- [ ] **Step 3: Generate Gradle wrapper**

Run: `cd /home/linj/wk/ebay_exam && gradle wrapper --gradle-version 8.5`
Expected: gradlew and gradlew.bat created

- [ ] **Step 4: Commit**

```bash
git add -A
git commit -m "chore: add Gradle wrapper and ProGuard rules"
```

---

## Spec Coverage Checklist

| Spec Requirement | Task |
|---|---|
| Read JSON from USGS API | Task 3 (Retrofit + Api Service) |
| Populate list of earthquake items | Task 9 (Adapter) + Task 12 (ListFragment) |
| Display 2-3 identifying attributes | Task 9 (magnitude, place, time) |
| Visually distinguish >= 7.5 magnitude | Task 9 (red bar, red background, red bold text) |
| Tap opens secondary screen with map | Task 11 (Navigation) + Task 13 (DetailFragment) |
| MVVM architecture | Task 7 + Task 8 (ViewModels) |
| Kotlin language | All tasks |
| Unit Tests | Tasks 2, 3, 4, 5, 7, 8 |
| No Xibs/Storyboards, UI programmatic | Tasks 9, 12, 13 |
| No third-party frameworks limit removed | Task 1 (dependencies) |
| Map adapter pattern for extensibility | Task 5 + Task 6 |
| Multiple map platforms (Google + Baidu) | Task 6 + Task 13 |
| Map switcher BottomSheet | Task 13 |
| Map preference persistence | Task 5 (MapPreference) |