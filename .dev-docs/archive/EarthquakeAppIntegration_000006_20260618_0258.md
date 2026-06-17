# v1.6 Archive — EarthquakeApp Integration & Bug Fixes

> Date: 2026-06-18 02:58
> Session: continuation session from previous compaction
> Scope: integrate on-device installation, fix list-only-one-item issue, harden build/runtime

## 关联交互

| # | 用户提示词 | 修改概要 |
|---|------------|----------|
| 1 | "继续" (resume) | 续接上一会话；发现 APK 未安装到设备 |
| 2 | "continue: check install task and screenshot detail fragment" | 检查安装任务，截图详情 Fragment |
| 3 | "列表数据为什么只有一个item？" | 调查列表只有 1 个 item 的问题 |
| 4 | AskUserQuestion 答复: "不是在加载数据源时过滤数据，而是在item列表展示时做一个高亮区分：If the magnitude of the quake is equal or greater than 7.5, then distinguish that visually from other earthquakes on the list." | 将 `minmagnitude` 从数据源层移除；magnitude ≥ 7.5 仅作为 UI 高亮保留 |

## 代码修改记录

### 1. Gradle & 构建配置

| 文件 | 修改点 | 关联交互 |
|------|--------|----------|
| `app/build.gradle.kts` | `applicationId` 从 `com.example.earthquakes` 改为 `com.jayl.earthquakes`；`manifestPlaceholders["BAIDU_MAP_AK"]` 从 `YOUR_BAIDU_MAP_AK` 改为 `cLno4p1uZs5keenhMsyDsx43`；新增依赖 `com.squareup.okhttp3:logging-interceptor:4.12.0`；Baidu Maps 依赖从本地 `com.baidu.lbsyun:BaiduMapAPI_Map:3.62.1` 改为 Maven Central `com.baidu.lbsyun:BaiduMapSDK_Map:8.1.0` | 1, 2 |
| `settings.gradle.kts` | 移除 `local-maven-repo` 和 `https://maven.baidu.com/repository/baidu-map/` 两个自定义 maven repo | 1, 2 |
| `local-maven-repo/com/baidu/lbsyun/BaiduMapAPI_Map/3.62.1/*.jar/pom` | 删除本地 Baidu jar/pom 文件（已切到 Maven Central） | 1, 2 |
| `app/src/main/AndroidManifest.xml` | `com.google.android.geo.API_KEY` 从占位符 `YOUR_GOOGLE_MAPS_API_KEY` 改为实际值 `AIzaSyDahVqaPempgDOa37n-BOWb7UrD-pJF1eY` | 1, 2 |

### 2. 运行时加固 (Logging)

| 文件 | 修改点 | 关联交互 |
|------|--------|----------|
| `app/src/main/java/com/example/earthquakes/EarthquakeApp.kt` | 新增 `Log.d` 跟踪 `onCreate` 入口；`SDKInitializer.initialize()` 包裹在 try-catch 中，失败仅记录 Log.e 不抛出 | 1, 2 |
| `app/src/main/java/com/example/earthquakes/data/api/RetrofitFactory.kt` | 注入 `HttpLoggingInterceptor` (Level.BODY)，OkHttp 设置 `connectTimeout=15s`、`readTimeout=20s`、`writeTimeout=20s`；日志桥接到 `Log.d("RetrofitFactory", msg)` | 1, 2 |
| `app/src/main/java/com/example/earthquakes/ui/list/EarthquakeListViewModel.kt` | `init`/`loadEarthquakes` 各处加 `Log.d`/`Log.e` (TAG=`EarthquakeVM`)，输出 startTime/endTime/success count/exception | 1, 2 |
| `app/src/main/java/com/example/earthquakes/ui/list/EarthquakeListFragment.kt` | 新增 `onCreateView` 返回程序化 `FrameLayout`；`onViewCreated` 加 `Log.d("EarthquakeList", "onViewCreated"/"viewModel created")` | 1, 2 |
| `app/src/main/java/com/example/earthquakes/ui/detail/EarthquakeDetailFragment.kt` | 新增 `onCreateView` 返回程序化 `FrameLayout`；`onViewCreated` 加 `Log.d("EarthquakeDetail", "onViewCreated")` | 1, 2 |

### 3. 数据源去除 magnitude 过滤 (核心 bug 修复)

| 文件 | 修改点 | 关联交互 |
|------|--------|----------|
| `app/src/main/java/com/example/earthquakes/data/api/UsgsApiService.kt` | 移除 `@Query("minmagnitude") minMagnitude: Int = 7` 参数；新增 `@Query("orderby") orderBy: String = "time"`；注释说明 magnitude ≥ 7.5 仅为 UI 高亮 | 3, 4 |
| `app/src/main/java/com/example/earthquakes/data/repository/EarthquakeRepository.kt` | 移除 `minMagnitude: Int = 7` 形参；`fetchEarthquakes(startTime, endTime)` 不再向 API 传 minmagnitude；注释明确"the filter lives there [in UI], not here" | 3, 4 |
| `app/src/test/java/com/example/earthquakes/data/repository/EarthquakeRepositoryTest.kt` | 第一个测试 `coEvery` 移除 `minMagnitude = 7`；第二个测试改名为 `fetchEarthquakes does not filter by magnitude at the data source`，构造低/高 magnitude 各一个 feature，断言 `assertEquals(2, result.size)` 并 `coVerify` API 调用恰好 1 次且无 magnitude 参数 | 3, 4 |

### 4. Baidu Maps Provider 视觉优化

| 文件 | 修改点 | 关联交互 |
|------|--------|----------|
| `app/src/main/java/com/example/earthquakes/map/baidu/BaiduMapsProvider.kt` | 新增 `defaultMarkerIcon()` 自定义红色圆形 marker（白边 + 中心白点）；`addMarker` 改用自定义 icon + `TitleOptions`(半透明黑底白字) + `extraInfo` 存 snippet；`onDestroy` 增加 `markerIcon?.recycle()` 释放位图 | 2 |

### 5. 未改动但已验证

| 文件 | 状态 |
|------|------|
| `app/src/main/java/com/example/earthquakes/ui/list/EarthquakeAdapter.kt` | 已实现 magnitude ≥ 7.5 UI 高亮（红左侧条 + 浅红背景 + 红色加粗 magnitude），符合用户最终意图，无需改动 |

## Git 状态

- 当前分支: `master`
- 未提交变更: 14 个文件修改 (含本次会话所有增量) + 2 个 Baidu jar/pom 删除
- 建议 commit 拆分:
  1. `feat(debug): 增加 OkHttp logging + EarthquakeVM/Fragment 日志` (调试可见性)
  2. `fix(data): 移除 USGS API minmagnitude 查询参数，magnitude 过滤改为 UI 层`
  3. `chore(build): 切换 Baidu Maps 依赖到 Maven Central，应用 Google Maps API key`
  4. `feat(baidu-map): 自定义红色 marker 图标和 TitleOptions`

## 验证结果

| 阶段 | 结果 |
|------|------|
| `./gradlew :app:assembleDebug` | BUILD SUCCESSFUL in 3s |
| `./gradlew :app:testDebugUnitTest` | BUILD SUCCESSFUL in 6s (含新增测试通过) |
| `adb -s 10.48.75.20:5555 install -r` | Performing Streamed Install / Success |
| logcat: USGS 请求 URL | `format=geojson&starttime=2026-05-18&endtime=2026-06-18&orderby=time` |
| logcat: API 响应 count | `metadata.count=10531` (过去 30 天 10,531 条地震) |
| 截图 | `/tmp/screen_list_all.png` (262,486 bytes) — 列表显示多条目，含 magnitude 高亮 |
