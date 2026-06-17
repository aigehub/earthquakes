# Earthquakes App — Changelog

> **变更时间轴**: 所有变更追加记录在此文件。禁止创建临时 `summary_*.md` 文件。

## v1.0 — 2026-06-18  EarthquakeApp Integration & Data Source Refactor

**摘要**: 移除数据源层 magnitude 过滤；注入 OkHttp BODY 级 logging；程序化 Fragment 容器；Baidu Maps 自定义 marker；应用真实 API key；切换 Baidu 依赖到 Maven Central。

### 新增 / 变更

- **数据层**: 移除 `UsgsApiService.minmagnitude` 和 `EarthquakeRepository.minMagnitude` 形参；新增 `orderby=time`。
- **网络层**: `RetrofitFactory` 引入 `HttpLoggingInterceptor` (Level.BODY) + OkHttp timeout 配置。
- **应用层**: `EarthquakeApp.onCreate` 增加日志；`SDKInitializer.initialize()` 包裹 try-catch 不再因 Baidu SDK 失败崩溃主进程。
- **UI 层**: `EarthquakeListFragment` / `EarthquakeDetailFragment` 显式实现 `onCreateView` 返回程序化 `FrameLayout`；ViewModel 和 Fragment 加调试 Log.d。
- **地图层**: `BaiduMapsProvider.addMarker` 自定义红色圆形 marker + `TitleOptions` 半透明黑底白字标题气泡；`onDestroy` 回收 BitmapDescriptor。
- **构建**: `applicationId` 改为 `com.jayl.earthquakes`；Baidu Maps 依赖从本地 `BaiduMapAPI_Map:3.62.1` 切到 Maven Central `BaiduMapSDK_Map:8.1.0`；移除 `local-maven-repo` 自定义 maven repo；应用真实 Google Maps API key 和 Baidu AK。
- **测试**: `EarthquakeRepositoryTest` 重写 `fetchEarthquakes does not filter by magnitude at the data source` 测试，构造 mag=2.5 + mag=7.8 混合数据，断言数据透传且 API 调用无 magnitude 参数。

### 修复

- **列表只显示 1 个 item**: 过去 30 天 M7+ 地震稀少，API 默认 `minmagnitude=7` 导致列表几乎为空。已按用户意图移除数据源过滤，仅 UI 层高亮 magnitude ≥ 7.5。
- **Fragment 缺少 onCreateView**: 项目保持程序化 UI 风格，两个 Fragment 必须显式实现 `onCreateView` 返回 View 容器。

### 验证

- `./gradlew :app:assembleDebug` → BUILD SUCCESSFUL
- `./gradlew :app:testDebugUnitTest` → BUILD SUCCESSFUL（含新增测试）
- `adb install -r` → Success
- logcat: USGS `metadata.count=10531` (过去 30 天 10531 条地震)
- 截图 `/tmp/screen_list_all.png` 显示正常列表

**快照归档**:
- 设计/代码: [.dev-docs/archive/EarthquakeAppIntegration_000006_20260618_0258.md](.dev-docs/archive/EarthquakeAppIntegration_000006_20260618_0258.md)
- 变更日志: [.dev-docs/changelogs/EarthquakeAppIntegration_000006_20260618_0258.md](.dev-docs/changelogs/EarthquakeAppIntegration_000006_20260618_0258.md)
- 功能详情: [.dev-docs/functions/EarthquakeAppIntegration_000006_20260618_0258.md](.dev-docs/functions/EarthquakeAppIntegration_000006_20260618_0258.md)

---