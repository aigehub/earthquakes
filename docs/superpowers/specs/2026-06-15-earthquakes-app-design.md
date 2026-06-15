# Earthquakes App 设计文档

## 概述

Android 应用，从 USGS 地震 API 读取数据，展示地震列表，点击查看详情及地图位置。

- **平台**: Android (Kotlin)
- **最低 SDK**: API 26 (Android 8.0)
- **架构**: MVVM + 传统 Fragment
- **UI**: 纯代码创建，无 Xibs/Storyboards
- **第三方库**: 允许使用

---

## 架构

### 整体分层

```
┌─────────────────────────────────────────────────────┐
│                   MainActivity                       │
│                 (NavHostFragment 容器)                │
│  ┌────────────────────────────────────────────────┐  │
│  │         Jetpack Navigation Controller          │  │
│  │  ┌──────────────────┐  ┌───────────────────┐   │  │
│  │  │ EarthquakeList   │  │ EarthquakeDetail  │   │  │
│  │  │ Fragment         │→│ Fragment           │   │  │
│  │  └──────────────────┘  └───────────────────┘   │  │
│  └────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────┘
```

### 层级职责

| 层 | 职责 | 关键类 |
|---|---|---|
| **UI 层** | Fragment + 纯代码 View | `EarthquakeListFragment`, `EarthquakeDetailFragment` |
| **ViewModel 层** | 持有 UI 状态，处理业务逻辑 | `EarthquakeListViewModel`, `EarthquakeDetailViewModel` |
| **Repository 层** | 数据源抽象，屏蔽网络细节 | `EarthquakeRepository` |
| **Network 层** | Retrofit 接口 + DTO | `UsgsApiService`, DTO 类 |
| **Map 层** | 地图适配器接口 + 各平台实现 | `IMapProvider`, `GoogleMapsProvider`, `BaiduMapsProvider` |

### 数据流

```
Fragment → ViewModel.earthquakes (StateFlow)
               ↓
       EarthquakeRepository.fetchEarthquakes()
               ↓
       Retrofit → USGS API → GeoJSON
               ↓
       DTO → Domain Model (Earthquake) 映射
               ↓
       ViewModel 暴露 UiState 给 Fragment
```

---

## 领域模型

```kotlin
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
    val url: String           // USGS 详情页 URL
)
```

---

## 列表页 (EarthquakeListFragment)

### 展示属性

每条地震显示 3 个属性：

| 属性 | 示例 | 说明 |
|---|---|---|
| 震级 | `7.1` | Double，保留一位小数 |
| 地点 | `118 km S of Isangel, Vanuatu` | 原始 place 字段 |
| 时间 | `2023-12-07 14:16` | 格式化为本地日期时间 |

### 震级 >= 7.5 视觉区分

- 整行背景色高亮为浅红色 (`#FFEBEE`)
- 左侧添加 4dp 宽红色竖条 (`#D32F2F`)
- 震级文字颜色改为红色 (`#D32F2F`) 加粗

### 列表实现

- `RecyclerView` + 自定义 `EarthquakeAdapter`
- Item 布局纯代码创建（`LinearLayout` 水平排列：竖条 + 文字区）
- `DiffUtil.ItemCallback<Earthquake>` 优化刷新

### UI 状态

```kotlin
sealed interface EarthquakeListUiState {
    data object Loading : EarthquakeListUiState
    data class Success(val earthquakes: List<Earthquake>) : EarthquakeListUiState
    data class Error(val message: String) : EarthquakeListUiState
}
```

---

## 详情页 (EarthquakeDetailFragment)

### 信息展示

地震详细信息卡片：

| 字段 | 示例 |
|---|---|
| 震级 | 7.8 |
| 地点 | Pazarcik, Turkey |
| 时间 | 2023-02-06 01:17:34 |
| 深度 | 18.0 km |
| 海啸 | 是/否 |
| 警报等级 | red |
| USGS 链接 | 可点击跳转 |

### 地图展示

- 详情页上方嵌入地图，占屏幕约 40% 高度
- 地图显示标记点（地震经纬度），InfoWindow 显示标题
- 地图下方为信息卡片

### 地图切换

- 地图区域右上角有"切换地图"按钮
- 点击弹出 `BottomSheetDialog`，列出所有已注册地图平台
- 选中后切换地图实现，并持久化选择

---

## 地图适配器设计

### 核心接口 IMapProvider

```kotlin
interface IMapProvider {
    val mapType: MapType
    val displayName: String

    fun initialize(container: ViewGroup, lifecycleOwner: LifecycleOwner)
    fun addMarker(latitude: Double, longitude: Double, title: String, snippet: String? = null)
    fun moveCamera(latitude: Double, longitude: Double, zoomLevel: Float)
    fun onDestroy()
}
```

### MapType 枚举

```kotlin
enum class MapType(val key: String, val label: String) {
    GOOGLE_MAPS("google_maps", "Google Maps"),
    BAIDU_MAPS("baidu_maps", "百度地图")
}
```

### 工厂 + 注册表

```kotlin
object MapProviderFactory {
    private val registry = mutableMapOf<MapType, () -> IMapProvider>()

    fun register(mapType: MapType, providerCreator: () -> IMapProvider) {
        registry[mapType] = providerCreator
    }

    fun create(mapType: MapType): IMapProvider {
        return registry[mapType]?.invoke()
            ?: throw IllegalArgumentException("未注册的地图类型: $mapType")
    }

    fun availableProviders(): List<MapType> = registry.keys.toList()
}
```

### 已实现平台

| 平台 | 实现类 | 坐标系转换 |
|---|---|---|
| Google Maps | `GoogleMapsProvider` | 无需转换 (WGS84) |
| 百度地图 | `BaiduMapsProvider` | WGS84 → BD09 (`CoordinateConverter`) |

### 扩展新地图步骤

1. `MapType` 枚举添加新值
2. 新建 `XxxProvider` 实现 `IMapProvider`
3. `EarthquakeApp` 中 `MapProviderFactory.register(...)` 注册
4. 完成——UI 自动出现新选项

### 用户偏好

```kotlin
object MapPreference {
    fun getSelectedMapType(context: Context): MapType
    fun saveSelectedMapType(context: Context, mapType: MapType)
}
```

- `SharedPreferences` 持久化
- 默认选择 `GOOGLE_MAPS`

---

## 导航

- **Jetpack Navigation Component**
- 导航图: `nav_graph.xml`
- 列表 → 详情：传递 `earthquakeId` (String) 作为参数
- 详情页 Toolbar 返回按钮

---

## 网络层

### Retrofit 配置

```kotlin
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

- Base URL: `https://earthquake.usgs.gov/fdsnws/event/1/`
- `converter-gson` 解析 JSON
- Retrofit 原生 suspend 函数支持协程（无需额外 adapter）

### DTO 类

```kotlin
data class EarthquakeResponse(
    val type: String,
    val metadata: Metadata,
    val features: List<Feature>
)

data class Feature(
    val id: String,
    val properties: FeatureProperties,
    val geometry: FeatureGeometry
)

data class FeatureProperties(
    val mag: Double,
    val place: String,
    val time: Long,
    val tsunami: Int,
    val alert: String?,
    val url: String,
    val title: String
)

data class FeatureGeometry(
    val type: String,
    val coordinates: List<Double>  // [lng, lat, depth]
)
```

### DTO → Domain 映射

在 `EarthquakeRepository` 中完成：

```kotlin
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

---

## 依赖库

| 库 | 用途 |
|---|---|
| `androidx.core:core-ktx` | Kotlin 扩展 |
| `androidx.appcompat:appcompat` | 兼容性支持 |
| `androidx.constraintlayout:constraintlayout` | 布局 |
| `androidx.lifecycle:lifecycle-viewmodel-ktx` | ViewModel |
| `androidx.lifecycle:lifecycle-livedata-ktx` | LiveData |
| `androidx.lifecycle:lifecycle-runtime-ktx` | Lifecycle Scope |
| `androidx.navigation:navigation-fragment-ktx` | Fragment 导航 |
| `androidx.navigation:navigation-ui-ktx` | Navigation UI |
| `androidx.recyclerview:recyclerview` | 列表 |
| `com.squareup.retrofit2:retrofit` | HTTP 客户端 |
| `com.squareup.retrofit2:converter-gson` | JSON 解析 |
| `com.google.android.gms:play-services-maps` | Google 地图 |
| `com.baidu.lbsyun:BaiduMapAPI_Map` | 百度地图 |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 协程 |
| `junit:junit` | 单元测试 |
| `io.mockk:mockk` | Mock 框架 |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 协程测试 |
| `androidx.arch.core:core-testing` | LiveData 测试 |

---

## 单元测试策略

### 测试矩阵

| 测试目标 | 测试类 | 测试内容 |
|---|---|---|
| `EarthquakeRepository` | `EarthquakeRepositoryTest` | API 调用返回正确 Domain Model；映射逻辑正确；异常处理 |
| `EarthquakeListViewModel` | `EarthquakeListViewModelTest` | 加载状态流转 (Loading→Success)；>=7.5 筛选逻辑；错误状态 |
| `EarthquakeDetailViewModel` | `EarthquakeDetailViewModelTest` | 根据 ID 获取地震详情；切换地图平台 |
| DTO 映射 | `EarthquakeMappingTest` | `Feature.toDomain()` 转换正确性；坐标顺序 |
| `MapProviderFactory` | `MapProviderFactoryTest` | 注册/创建/未注册异常 |
| `MapPreference` | `MapPreferenceTest` | 存取偏好；默认值 |

### 测试原则

- ViewModel 测试不依赖 Android Framework（纯 JVM）
- Repository 测试使用 MockK 模拟 `UsgsApiService`
- 协程测试使用 `TestDispatcher` 控制执行时机
- `InstantTaskExecutorRule` 确保 LiveData 即时执行

---

## 项目包结构

```
com.example.earthquakes/
├── EarthquakeApp.kt                     # Application，注册地图 Provider
├── data/
│   ├── api/
│   │   ├── UsgsApiService.kt            # Retrofit 接口
│   │   └── RetrofitFactory.kt           # Retrofit 实例构建
│   ├── dto/
│   │   ├── EarthquakeResponse.kt        # API 响应 DTO
│   │   ├── Feature.kt
│   │   ├── FeatureProperties.kt
│   │   └── FeatureGeometry.kt
│   └── repository/
│       └── EarthquakeRepository.kt      # 数据仓库 + DTO→Domain 映射
├── domain/
│   └── model/
│       └── Earthquake.kt                # 领域模型
├── ui/
│   ├── list/
│   │   ├── EarthquakeListFragment.kt    # 列表 Fragment
│   │   ├── EarthquakeListViewModel.kt   # 列表 ViewModel
│   │   ├── EarthquakeListUiState.kt     # 列表 UI 状态
│   │   └── EarthquakeAdapter.kt         # RecyclerView Adapter
│   └── detail/
│       ├── EarthquakeDetailFragment.kt  # 详情 Fragment
│       ├── EarthquakeDetailViewModel.kt # 详情 ViewModel
│       └── EarthquakeDetailUiState.kt   # 详情 UI 状态
├── map/
│   ├── IMapProvider.kt                  # 地图适配器接口
│   ├── MapType.kt                       # 地图类型枚举
│   ├── MapProviderFactory.kt            # 地图 Provider 工厂+注册表
│   ├── MapPreference.kt                 # 地图偏好持久化
│   ├── google/
│   │   └── GoogleMapsProvider.kt        # Google Maps 实现
│   └── baidu/
│       └── BaiduMapsProvider.kt         # 百度地图实现
└── util/
    └── DateUtils.kt                     # 日期格式化工具
```