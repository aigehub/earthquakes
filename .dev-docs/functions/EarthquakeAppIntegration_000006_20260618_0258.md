# v1.6 Functions — 功能详细说明

## 1. USGS Earthquake List — 数据契约重构

**文件**:
- `app/src/main/java/com/example/earthquakes/data/api/UsgsApiService.kt`
- `app/src/main/java/com/example/earthquakes/data/repository/EarthquakeRepository.kt`
- `app/src/test/java/com/example/earthquakes/data/repository/EarthquakeRepositoryTest.kt`

**功能**: 列表请求过去 30 天所有地震；magnitude ≥ 7.5 仅作为 UI 视觉高亮，不在 API 层过滤。

**实现细节**:

- `UsgsApiService.getEarthquakes()`:
  - 删除 `@Query("minmagnitude") minMagnitude: Int = 7`
  - 新增 `@Query("orderby") orderBy: String = "time"` 让 USGS 按时间倒序返回
  - 接口注释明确"magnitude ≥ 7.5 在 `EarthquakeAdapter` 作为 UI 高亮"
- `EarthquakeRepository.fetchEarthquakes(startTime, endTime)`:
  - 删除 `minMagnitude` 形参
  - KDoc 注释说明过滤逻辑归 UI 层
- `EarthquakeRepositoryTest`:
  - 测试 1 `fetchEarthquakes returns mapped domain models`: 验证 DTO → domain 映射
  - 测试 2 `fetchEarthquakes does not filter by magnitude at the data source`: 构造 mag=2.5 + mag=7.8 两条 feature，断言 `result.size == 2` 且 `coVerify` API 调用恰好 1 次无 magnitude 参数
  - 测试 3 `fetchEarthquakes propagates API exceptions`: 验证异常透传

**设计理由**:
- 关注点分离: 数据层只做"取数据"，UI 层决定"如何呈现"
- USGS 默认 `count` 受 magnitude 影响巨大（M7+ 在 30 天内全球可能只有个位数），放在 API 层会导致产品功能（查看所有地震）失效
- `orderby=time` 让用户进入 app 时直接看到最近的地震活动，符合"地震监测"使用场景

## 2. OkHttp + Logging 拦截器

**文件**: `app/src/main/java/com/example/earthquakes/data/api/RetrofitFactory.kt`

**功能**: 注入 OkHttp client，启用 HttpLoggingInterceptor (Level.BODY) 输出请求/响应体到 logcat。

**实现细节**:
- `OkHttpClient.Builder()`
  - `connectTimeout(15s)` / `readTimeout(20s)` / `writeTimeout(20s)`
  - `.addInterceptor(HttpLoggingInterceptor { msg -> Log.d("RetrofitFactory", msg) }.apply { level = Level.BODY })`
- Retrofit builder 注入该 client
- 进入 `createApiService` 和完成时各打印一条 Log.d，方便追踪初始化时机

**设计理由**: 默认 Retrofit 不带 logging interceptor，问题定位只能看到"网络请求失败"。BODY 级别日志能直接看到 USGS 实际收到的 query string 和返回的 JSON metadata.count，便于验证参数正确性。

## 3. 程序化 Fragment 容器

**文件**:
- `app/src/main/java/com/example/earthquakes/ui/list/EarthquakeListFragment.kt`
- `app/src/main/java/com/example/earthquakes/ui/detail/EarthquakeDetailFragment.kt`

**功能**: Fragment 提供 `onCreateView` 返回一个程序化 `FrameLayout` 作为根容器，子视图在 `setupViews()` 中 addView 添加。

**实现细节**:
- `onCreateView` 直接 `return FrameLayout(requireContext()).apply { layoutParams = MATCH_PARENT × MATCH_PARENT }`
- 子视图（RecyclerView、ProgressBar、TextView 等）继续在 `setupViews(view)` 中向该 root 添加
- `onViewCreated` 开头 `Log.d` 跟踪生命周期

**设计理由**: 项目刻意保持"完全程序化 UI"风格（`buildFeatures { viewBinding = false }`），因此 fragment 不能依赖 XML inflate。`onCreateView` 必须显式返回非空 View。

## 4. 调试日志埋点

**文件**:
- `app/src/main/java/com/example/earthquakes/EarthquakeApp.kt`
- `app/src/main/java/com/example/earthquakes/ui/list/EarthquakeListViewModel.kt`
- `app/src/main/java/com/example/earthquakes/ui/list/EarthquakeListFragment.kt`
- `app/src/main/java/com/example/earthquakes/ui/detail/EarthquakeDetailFragment.kt`

**功能**: 关键生命周期和数据加载路径埋点，便于 logcat 排查。

**实现细节**:
- `EarthquakeApp.onCreate`: 入口 / Baidu SDK init 成功 / Baidu SDK init 失败 (try-catch) / 完成
- `EarthquakeListViewModel`: init / loadEarthquakes 入口 / 请求 startTime+endTime / success count / FAILED exception
- `EarthquakeListFragment`: onViewCreated / viewModel created
- `EarthquakeDetailFragment`: onViewCreated

**设计理由**: release 前这些日志应该通过 BuildConfig.DEBUG 控制或迁移到 Timber，但当前阶段先以"看见 = 能修"为优先。

## 5. Baidu Maps 自定义 Marker

**文件**: `app/src/main/java/com/example/earthquakes/map/baidu/BaiduMapsProvider.kt`

**功能**: 详情页地图 marker 替换为自定义红色圆形 + 标题气泡半透明黑底白字。

**实现细节**:
- `defaultMarkerIcon()`: 程序化绘制 48×48 ARGB_8888 Bitmap
  - 红色填充圆 (#D32F2F)
  - 白色描边 (4px stroke)
  - 中心白色小圆点 (6px 半径)
  - 缓存到 `markerIcon` 字段避免重复创建
- `addMarker()`:
  - `MarkerOptions.icon(defaultMarkerIcon())` 替换 `defaultMarker()`
  - `TitleOptions().text(title).titleBgColor(#CC000000).titleFontColor(WHITE)` 自定义气泡
  - `extraInfo` Bundle 存 snippet（替代官方 snippet，因为新版 API 推荐 extraInfo）
- `onDestroy()` 增加 `markerIcon?.recycle()` + `markerIcon = null`，避免 BitmapDescriptor 泄漏

**设计理由**: 默认蓝色 marker 视觉辨识度低；用户查看地震详情时 marker 是主要焦点，需要明显标识。
