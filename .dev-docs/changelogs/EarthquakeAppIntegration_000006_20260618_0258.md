# v1.6 Changelog — EarthquakeApp Integration & Data Source Refactor

> Session 范围: 续接上一会话；包含 APK 部署集成、构建配置切换、数据源 magnitude 过滤移除、Baidu Maps 自定义 marker

## 用户提示词与对应修改

### 交互 1: "继续" (resume)

- **上下文**: 上一会话因 context 超限被截断，本次续接。
- **修改概要**: 检查当前 git status，发现 APK 未实际安装到设备；新增大量 `Log.d` / `Log.e` 跟踪初始化、ViewModel、网络层；改用 `HttpLoggingInterceptor` (Level.BODY) 抓取 USGS 请求/响应体，便于诊断。

### 交互 2: "continue: check install task and screenshot detail fragment"

- **修改概要**:
  - 安装到设备 `10.48.75.20:5555` 并启动，验证主列表和详情页均能加载。
  - 修复 Baidu Maps SDK 依赖切换：本地 `local-maven-repo` jar 删除，改为 Maven Central `com.baidu.lbsyun:BaiduMapSDK_Map:8.1.0`；`settings.gradle.kts` 移除自定义 maven repo。
  - 应用实际 Google Maps API key `AIzaSyDahVqaPempgDOa37n-BOWb7UrD-pJF1eY` 和 Baidu AK `cLno4p1uZs5keenhMsyDsx43`，移除占位符。
  - `EarthquakeApp.kt` 把 `SDKInitializer.initialize()` 包裹在 try-catch，初始化失败不再崩溃主进程。
  - `EarthquakeListFragment` / `EarthquakeDetailFragment` 添加 `onCreateView` 返回程序化 `FrameLayout` 容器（旧实现下 fragment 未提供 view 模板时 inflate 失败）。
  - Baidu `addMarker` 自定义红色 marker + `TitleOptions` 半透明黑底白字 + `extraInfo` 存 snippet。

### 交互 3: "列表数据为什么只有一个item？"

- **现象**: logcat 显示 USGS 响应中 `metadata.count=1`。
- **初步排查**: API 收到 `minmagnitude=7` 参数；过去 30 天内全球 M7+ 地震极少，USGS 返回仅 1 条。
- **修复方向选择**: 提供三个候选方案（降低 magnitude、扩大时间窗、保持原状），让用户决定。

### 交互 4: AskUserQuestion 答复

- **用户答复**: "不是在加载数据源时过滤数据，而是在item列表展示时做一个高亮区分：If the magnitude of the quake is equal or greater than 7.5, then distinguish that visually from other earthquakes on the list."
- **修改概要**:
  - `UsgsApiService.kt`: 删除 `@Query("minmagnitude") minMagnitude: Int = 7`，改用 `@Query("orderby") orderBy: String = "time"`。
  - `EarthquakeRepository.kt`: 删除 `minMagnitude` 形参；新增注释说明 magnitude 过滤应在 UI 层。
  - `EarthquakeRepositoryTest.kt`: 重写测试，验证混合 magnitude 数据不被过滤；断言 API 调用恰好 1 次且无 magnitude 参数。
  - `EarthquakeAdapter.kt`: 已有的 `isHighMag = earthquake.magnitude >= 7.5` UI 区分保持原样（红左条 + 浅红背景 + 红色加粗 magnitude）。

## 关键问题记录

### 问题 1: 列表只显示 1 个 item

**现象**: app 启动后列表只显示一条地震数据。

**原因**: `UsgsApiService.getEarthquakes()` 默认参数 `minmagnitude = 7`；过去 30 天全球 M7+ 地震很少（logcat 显示 `count=1`），所以列表几乎为空。

**方案**:
1. 移除数据源 magnitude 过滤（按用户意图）。
2. `magnitude >= 7.5` 仍作为 UI 层视觉区分保留。
3. 新增 `orderby=time` 让 USGS 按时间倒序返回，最近的地震优先展示。

**验证**: logcat 显示 `count=10531`（10531 条，过去 30 天所有地震），列表正常展示多条数据。

### 问题 2: Baidu Maps 依赖本地 jar 不可用

**现象**: 构建时找不到 `com.baidu.lbsyun:BaiduMapAPI_Map:3.62.1`，本地 maven repo 配置已被移除但 jar 还在仓库目录中，导致 stale 状态。

**原因**: 旧实现依赖本地 `local-maven-repo` 存放的 Baidu jar/pom 文件；`settings.gradle.kts` 已删除该 repo 但 jar/pom 仍在目录里，git 状态显示为 `deleted` 但开发机路径不一致。

**方案**: 切换到 Maven Central 的新 artifact `com.baidu.lbsyun:BaiduMapSDK_Map:8.1.0`；`settings.gradle.kts` 移除 `local-maven-repo` 和 `maven.baidu.com` 两个自定义 repo；删除 `local-maven-repo` 目录下的 jar/pom。

**影响**: Baidu Maps SDK 类路径变更（如 `TitleOptions`、`extraInfo` 等 API），需要同步调整 `BaiduMapsProvider` 的 marker 配置代码。

### 问题 3: Map provider 缺少自定义 marker，视觉太弱

**现象**: 详情页地图上默认蓝色 marker 视觉辨识度不高，标题气泡也不显眼。

**方案**: 自定义 48dp 红色圆形 marker（白边 + 中心白点）；`TitleOptions` 半透明黑底白字。

## 影响范围

- **数据层**: `UsgsApiService`, `EarthquakeRepository`, `EarthquakeRepositoryTest` — 数据契约变更（去掉 magnitude 形参）。
- **网络层**: `RetrofitFactory` — OkHttp + logging interceptor 集成。
- **UI 层**: `EarthquakeListFragment`, `EarthquakeDetailFragment`, `EarthquakeListViewModel` — 程序化 view + 调试日志。
- **地图层**: `BaiduMapsProvider` — 自定义 marker 和标题气泡。
- **应用入口**: `EarthquakeApp` — 错误容忍的 SDK 初始化。
- **构建**: `app/build.gradle.kts`, `settings.gradle.kts`, `AndroidManifest.xml` — 依赖切换、applicationId、API key。

## 已知限制

- `EarthquakeAdapter` 自定义 view 使用 `findViewWithTag`，性能不如 `ViewHolder` 字段直接引用（项目刻意保持程序化 UI 风格）。
- `EarthquakeListViewModel.isHighMagnitude()` 当前未在外部调用，逻辑实际上落在 `EarthquakeAdapter` 内部 `isHighMag`，可考虑统一到 ViewModel 状态。
- OkHttp logging 在 release 构建中仍输出 BODY，存在 PII 风险（仅 development 可见，但 release 未剥离）。
- 部分日志通过 `android.util.Log` 静态调用，未走项目统一日志门面。
