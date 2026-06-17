# Earthquakes App — Functions

> **功能矩阵**: 面向用户的功能、版本与状态。
> 严格保持 Markdown 表格格式。

## 功能总览

| 功能 | 模块 | 版本 | 状态 | 最后更新 | 说明 |
|---|---|---|---|---|---|
| 地震列表展示 | `ui.list` | v1.0 | ✅ 已完成 | 2026-06-18 | 拉取过去 30 天所有 USGS 地震数据（无 magnitude 过滤），按时间倒序展示 |
| 高 magnitude UI 高亮 | `ui.list.EarthquakeAdapter` | v1.0 | ✅ 已完成 | 2026-06-18 | magnitude ≥ 7.5 显示红左侧条 + 浅红背景 + 红色加粗 magnitude |
| 地震详情页 | `ui.detail` | v1.0 | ✅ 已完成 | 2026-06-18 | 详情卡片 + 地图 marker + 坐标 |
| 地图切换 (Google/Baidu) | `ui.detail.EarthquakeDetailFragment` | v1.0 | ✅ 已完成 | 2026-06-18 | BottomSheet 选择 map provider |
| 自定义 Baidu marker | `map.baidu.BaiduMapsProvider` | v1.0 | ✅ 已完成 | 2026-06-18 | 48dp 红色圆形 marker，半透明黑底白字标题气泡 |
| 网络层 logging | `data.api.RetrofitFactory` | v1.0 | ✅ 已完成 | 2026-06-18 | OkHttp BODY 级别日志到 logcat |
| 调试日志埋点 | `EarthquakeApp`, ViewModel, Fragments | v1.0 | ✅ 已完成 | 2026-06-18 | 关键生命周期和数据加载路径埋点 |

## 数据契约

| 接口 | 端点 | 参数 | 变更记录 |
|---|---|---|---|
| `UsgsApiService.getEarthquakes()` | `GET /query` | `format`, `starttime`, `endtime`, `orderby` | v1.0: 移除 `minmagnitude`，新增 `orderby=time` |

## 依赖项

| 库 | 版本 | 用途 | 变更记录 |
|---|---|---|---|
| Retrofit | 2.9.0 | HTTP client | — |
| OkHttp logging-interceptor | 4.12.0 | 网络日志 | v1.0 新增 |
| Gson converter | 2.9.0 | JSON 解析 | — |
| Kotlin coroutines | 1.7.3 | 异步 | — |
| Google Play Services Maps | 18.2.0 | Google Maps SDK | — |
| Baidu Maps SDK | 8.1.0 | 百度地图 SDK | v1.0: 从本地 3.62.1 jar 切到 Maven Central 8.1.0 |
| MockK | 1.13.10 | 单元测试 mock | — |
| JUnit | 4.13.2 | 单元测试框架 | — |

## 测试覆盖

| 测试 | 文件 | 覆盖范围 |
|---|---|---|
| `fetchEarthquakes returns mapped domain models` | `EarthquakeRepositoryTest` | DTO → Domain 映射正确 |
| `fetchEarthquakes does not filter by magnitude at the data source` | `EarthquakeRepositoryTest` | v1.0: 验证混合 magnitude 数据不被过滤，API 调用无 magnitude 参数 |
| `fetchEarthquakes propagates API exceptions` | `EarthquakeRepositoryTest` | 异常透传 |
| DTO 映射测试 | `*DtoTest` | GeoJSON → Earthquake 字段映射 |
| DateUtils 单元测试 | `DateUtilsTest` | 时间格式化 |

## 部署

| 环境 | 命令 | 备注 |
|---|---|---|
| 构建 debug APK | `./gradlew :app:assembleDebug` | BUILD SUCCESSFUL in 3s |
| 单元测试 | `./gradlew :app:testDebugUnitTest` | BUILD SUCCESSFUL in 6s |
| 安装到远程设备 | `adb -s 10.48.75.20:5555 install -r` | Performing Streamed Install / Success |
| 启动 | `adb -s 10.48.75.20:5555 shell am start -n com.jayl.earthquakes/com.example.earthquakes.MainActivity` | |

## 截图

| 文件 | 内容 |
|---|---|
| `/tmp/screen_list_all.png` | 主列表页面，10531 条数据全部加载后 |
| `/tmp/screen_list_now.png` / `screen_list_now2.png` | 调试时不同帧 |
| `/tmp/screen_detail.png` | 详情页（地图 + 详情卡片） |
| `/tmp/screen_after_tap.png` | 点击列表项后跳转 |
