# DeskPulse（律动工位）Android 项目

基于 **Kotlin + Jetpack Compose + Material 3** 开发的极简办公桌伴侣，包含底部悬浮毛玻璃三栏导航：

1. **左侧 · 待办清单 (`TodoScreen`)**：Room 本地持久化、分类筛选（工作/稍后深读/个人）、优先级标签、长按拖拽排序（`sh.calvin.reorderable`）、一键钉选到中间专注计时页。
2. **中间 · 久坐提醒 (`TimerScreen` + `WorkTimerService`)**：手动点击「开始坐下」启动 1 小时倒计时；后台使用前台服务（Foreground Service）+ `AlarmManager` 精准闹钟兜底；满 1 小时震动+通知提醒起身，附带微拉伸建议与喝水打卡；手动「离开座位」后弹出今日战报并写入本地记录。
3. **右侧 · AIhot (`AihotScreen`)**：内嵌 `https://aihot.news`，切 Tab 不刷新不丢进度、自动注入底部安全留白、外链走 Chrome Custom Tabs，支持点击右下角「存为待办」直接抓取标题和链接存入左侧清单。
4. **桌面微件 (`DeskPulseWidget`)**：基于 Jetpack Glance 构建，可在桌面直接查看计时状态。

## 方式一：GitHub 云端免费自动打包 APK（推荐，免装 Android Studio）

工程已内置 `.github/workflows/build-apk.yml`：
1. 在 [GitHub](https://github.com/new) 新建一个空白仓库（公开或私有均可）。
2. 解压 `DeskPulse_Android.zip`，将 `DeskPulse` 文件夹内的**全部文件与隐藏目录**（包含 `.github` 文件夹）上传或推送到该仓库的 `main` 分支。
3. 打开仓库顶部的 **Actions** 标签页，等待 `Build DeskPulse Android APK` 运行完成（约 2–3 分钟，出现绿色对勾）。
4. 点进该次构建记录，在底部 **Artifacts** 区域点击 **`DeskPulse-Debug-APK`** 下载，解压得到 `app-debug.apk`，传到安卓手机即可直接安装。

## 方式二：在 Android Studio 中本地运行

1. 解压 `DeskPulse_Android.zip`，使用 **Android Studio Ladybug / Meerkat / Narwhal 或更新版本**（JDK 17+）打开 `DeskPulse` 文件夹。
2. 等待 Gradle 自动同步依赖（首次同步需联网拉取 `Compose BOM`、`Haze`、`Reorderable`、`Room` 等库）。
3. 连接安卓真机（Android 8.0+ / API 26+）或启动模拟器，点击 **Run** 即可安装体验。

## 实机保活建议（国产 ROM）

首次启动请允许通知权限；若在小米/华为/荣耀/OPPO/vivo 等设备上长时间熄屏使用，建议在系统设置中为 DeskPulse 开启「允许自启动」并将电池优化设为「无限制」，确保 1 小时久坐提醒准时触发。
