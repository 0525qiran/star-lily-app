# 给你的星河 · Android APK（Capacitor 9）

把卡2 的网页（`0525qiran/star-lily`）打包成安卓 App，自带系统 WebView，不依赖 Google 服务（华为可用）。

## 组成

- `capacitor.config.json`：appId `com.starlily.app`，显示名「给你的星河」，webDir `www`，SystemBars 固定深色（浅色图标）。
- `scripts/bundle-web.mjs`：从 `../web/card2-starfield`（本地）或 `WEB_SRC`（指定的网页目录）复制上线用到的网页文件到 `www/`。
- `scripts/make-android-assets.py`：从 `icon-512.png` 生成暗色启动图标 / 启动页（已经生成好，改了图标再跑一次）。
- `scripts/build-local.ps1`：本机编译脚本（需要 JDK 21 + Android SDK，工具装在 `.cache/android-tools`）。
- `android/`：Capacitor 生成的安卓工程（minSdk 26 / Android 8+，compileSdk 37）。
- `ci-android-workflow.yml.example`：可选的 GitHub Actions 云端构建流程；要放进 `.github/workflows/` 需要 gh token 有 `workflow` 权限。

## 本地打包（Windows）

```powershell
# 依赖工具首次准备好之后：
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-local.ps1
# 产物：android\app\build\outputs\apk\debug\app-debug.apk
```

> 注意：命令是 `powershell`（Windows PowerShell 5.1），不是 `pwsh`（本机没有）。脚本只写 ASCII，避免 5.1 把无 BOM UTF-8 当 ANSI 读。

工具链（仅首次，已装在工作区 `.cache/android-tools`）：

- JDK 21（Temurin）→ `.cache/android-tools/jdk21`
- Android cmdline-tools + `platforms;android-37`、`build-tools;37.0.0`、`platform-tools` → `.cache/android-tools/android-sdk`
- Gradle 缓存 → `.cache/android-tools/gradle-home`

工具安装要点（2026-12-29）：

- D 盘根不可写，工具放在工作区 `.cache/android-tools`。
- 系统 TEMP 对 Java 进程不可写，构建脚本已把 `TEMP/TMP/TMPDIR` 指到 `.cache/android-tools/tmp`，并设了 `ANDROID_USER_HOME`。
- 2026 版 cmdline-tools 的 `android.exe` 依赖 JNA，跑不起来；经典 sdkmanager 又找不到 API 37。最后是从 Google 仓库 XML 直接下载 zip 解压：`platform-37.0_r02.zip` → `platforms/android-37.0`，`build-tools_r37_windows.zip` → `build-tools/37.0.0`，`platform-tools_r37.0.4-win.zip` → `platform-tools`。
- Gradle 9.8.2 发行包官方地址会跳 GitHub release 导致超时；已手动放到 wrapper 缓存（从华为云镜像下载的同一文件，264652692 字节）。`gradle-wrapper.properties` 超时改成了 120000ms、retries 3。
- 第一次构建 AGP 又自动补装了 `build-tools/36.0.0` 和 `platforms/android-37.0-2`（不影响结果）。

## 已构建的 APK

- 本地产物：`out/starlily-debug.apk`（13,000,369 字节，sha256 `8aca3a4c3cbeb40107c20d0d11f175dea7d58f7995bbbfac649b49d0aa56a33c`，versionCode 1 / versionName 1.0，debug 签名，Android Debug 证书 SHA-256 `1c596e335bacd56eea21ffca8e24c58771a2e9d1cb0d1d0ecf9c1a5885857e6b`）。
- 手机下载：`https://0525qiran.github.io/star-lily/apk/starlily-debug-1.0.apk`（Pages 仓库 `apk/` 目录）。
- 已验证：aapt2 badging（包名/应用名/minSdk 26/targetSdk 37/INTERNET 权限）、V2 签名、APK 内 `assets/public/` 含最新 `index.html`（loadMemoryDraft + PHOTO_SRC）、`memory-write.html`（选图 + 压缩）。
- **已在 MuMu 模拟器实测通过**（用户桌面快捷方式的 MuMu 12，实例 0：华为 nova 10 / Android 15 / WebView 110 / 480dp 宽）：
  - 冷启动：深色启动页（星河图标）→ 星河页星系；状态栏深色 + 浅色图标（最初是白底，已修）。
  - 点屏幕 → 炸开成星空；点照片星 → 卡片显示云端草稿里上传的照片、标题、那句话；点文字星 → 显示草稿里的句子；`收起` / 点文字关闭正常。
  - 右下 `◈` → 主界面 `main3.html`：手机单列布局（自然滚动、状态条 460×69、无横向溢出），天气随后正常显示 11° 阴。
  - 在 App 内打开 `memory-write.html`：10 组照片 + 12 条文字，加载云端/本机草稿，缩略图正常；点「选照片」弹出系统 Photo Picker，返回键回到编辑页。
  - logcat 无 JS 控制台错误 / 无崩溃。
  - 模拟器测试时把系统旋转临时设为竖屏锁（`accelerometer_rotation=0`、`user_rotation=0`）；App 自身已加 `screenOrientation="portrait"`。
- **未在真实华为/OPPO 手机上验证**：模拟器是 AOSP WebView 110，真机系统 WebView 版本和厂商 ROM 可能不同，需要实机再确认。

### 首版之后的修正（2026-12-29）

- 顶部状态栏原本露出白色窗口底：把 `values/styles.xml` 改为纯深色 AppCompat 主题，新增 `values/colors.xml`（`app_background=#01010A`），窗口背景、状态栏、导航栏都设成深色；状态栏/导航栏图标强制浅色；启动主题加 `windowSplashScreenBackground`。
- `AndroidManifest.xml` 的主 Activity 加 `android:screenOrientation="portrait"`，避免横屏时排版走样。
- `memory-write.html` 去掉“明天接入星河”等过期文案，按钮改名「恢复默认旧文案」并说明不会删已上传照片。

### 照片卡改版 + 清晰度（2026-12-29 晚）

- **不再裁切**：`#ph` 去掉写死的 4:3；`layoutPhotoCard()` 按原图 `naturalWidth/naturalHeight` 计算显示宽高，`background-size:100% 100%` 整张完整显示（竖图 900×1600 这类不再被裁掉大半）。
- **像素不凭空硬拉**：显示尺寸不超过「原图物理像素 ÷ devicePixelRatio」（1:1 落屏），小图（如 588×579）不会被放大到糊；卡的显示尺寸和位置由 `placeCard()` 按实际 `offsetWidth/offsetHeight` 重新夹进安全区。
- **文字在旁边透明显示**：`.card-in` 去掉毛玻璃底板/边框，改成 flex 横排：左侧圆角图片 + 右侧文字列（序号 / 小标题 / 一句话 / 收起），文字用多层 text-shadow，直接浮在星空上；窄屏文字列约 92–118px。
- **画布更清晰**：`DPR_HI` 3→4（更贴近 2K 屏原生 3.5），`Q_START` 2.2→3.0（起步就接近 native），`Q_MIN` 2.0→2.2（清晰度地板）；像素预算仍 4.8M，`?low=1`/`?dpr=`/`?high=1` 保留。
- **以后上传更清楚**：`memory-write.html` 压缩从最长边 1600px / q0.82 → **2048px / q0.86**；已上传的旧图保持原分辨率（可点「换一张」重新选原图覆盖）。
- 测试：本地 Playwright 390×844@3x（10 张全开）、360×800@3x、480×1096@1.5、桌面 1440×900 —— 比例一致、无裁切、物理像素不超过原图、文字在右、卡不超出屏幕；MuMu 模拟器重装后复测竖图/小图/横图均通过，0 报错。
- 页面上线：`0525qiran/star-lily` 的 `e0d06cc`（index + memory-write）与 `4fe39d8`（APK 重建）。

### 横屏 + 首页相册（2026-12-29 晚续）

- **横屏**：`AndroidManifest.xml` 的 `screenOrientation` 从 `portrait` 改为 `fullSensor`（手机横拿自动横屏；系统关自动旋转也会跟传感器转）。`main3.html` 加短屏横屏双栏（顶部状态条收紧，左：此刻+相册 / 右：重要日子）；`memory-write.html` 横屏底栏 4 按钮一行。Playwright 844×390/800×360/740×360 + 竖屏无回归；MuMu `adb emu rotate` 转横屏验证（密度 320 时 CSS 840×336 双栏正常，横屏星河照片卡正常）。
- **首页相册轮播**：`loadAlbum()` 改为并发读 `bag`（`__STARLILY_MEMORY_DRAFT__` 的 `photoWords[].path`，01→10，cap 用小标题）和 `photos`（section=memory，「放入首页」的照片接后面、去重），全空回退 3 张占位。大图 vei 备注显示当前小标题。已测：自动 4.5s 切换、要点/圆点、点开换图、断网回退。
- **上线**：web `42399f9`（横屏）、`eb4a3d2`（相册）；APK `7f98127`、`f82fd3c`（最新，含相册修复，sha256 `d5d365306a76bc3c…`，13,000,369 字节，同下载链接）。
- **MuMu 状态**：测试 `adb emu rotate` 后模拟器停在横屏且命令行转不回（配置文件在 Program Files 不可写）；系统旋转设置/密度已复原，模拟器与 MuMu 主程序已关闭；下次打开如仍横屏，点模拟器旋转按钮即可。App 已装在实例 0 里。

### App 内检查更新（v1.1 / versionCode 2，2026-12-29 夜）

- **APK 里**：所有页面引入 `app-update.js`（仅当 `Capacitor.isNativePlatform()` 为真时运行，网页直接跳过、不发请求）；`bundle-web.mjs` 把 `android/app/build.gradle` 的 versionCode / versionName 写成 `www/app-info.js`（`window.__STARLILY_APP_INFO__`）。
- **远端**：Pages 根目录 `app-version.js`（`window.__STARLILY_UPDATE__ = {versionCode, versionName, apk, notes}`）。App 启动时动态加载（`?t=` 防缓存）；远端 versionCode 大于本地时底部浮出更新条「发现新版本 x.y」+ 说明 +「更新」/「×」；点「更新」用 `window.open(apk, '_system')` 调起系统浏览器下载（MuMu 实测打开系统 Chrome），提示改为下载说明并展示备用链接；点「×」本次会话（sessionStorage）不再弹。版本相同 / 远端取不到：静默。
- **发版流程**：改 `android/app/build.gradle` 的 versionCode + versionName → 跑 `scripts\build-local.ps1` → 把 `app\out\starlily-debug.apk` 复制为 Pages 的 `apk/starlily-debug-<版本>.apk` → 更新 Pages 根 `app-version.js` 的 versionCode / versionName / apk / notes → 推送。
- **签名**：固定使用 `.cache/android-tools/android-user/debug.keystore`（证书 SHA-256 `1c596e33…`），备份在 `app/signing/debug.keystore`（已 gitignore，不进公开仓库）；`build-local.ps1` 在缓存丢失时自动从备份恢复。**同一签名才能覆盖安装**；换签名需卸载重装（云端数据不丢，本机身份/草稿会重置）。
- **已实测**：Playwright（模拟原生/网页）——有新版本弹、点更新调 `window.open(url,'_system')`、点稍后本次不再弹、版本相同/远端 404 不弹不报错、网页端不发请求；MuMu 模拟器——v1.1 覆盖 v1.0 成功且数据保留，本地/远端读到 2/1.1 不弹，临时把远端改成 v3 后刷新弹出「发现新版本 1.2」，点更新打开系统 Chrome，远端改回 v1.1 后不再弹（临时清单已还原）。
- **当前线上**：`apk/starlily-debug-1.1.apk`（12,716,053 字节，sha256 `4c69f25173aaf556…`，versionCode 2 / versionName 1.1）。旧的 `starlily-debug-1.0.apk` 仍在但无更新检查，需要手动安装一次 1.1，之后才能收到 App 内更新提示。

## 更新网页后重新打包

- 云端内容（草稿、照片、动态、信件、天气、时间）是运行时联网读取的，**不用重新打包**。
- 改了网页代码（`index.html` / `main3.html` 等）之后：重新跑一次 `scripts\build-local.ps1`，把新的 APK 发到手机上覆盖安装。

## 注意

- 目前是 **debug 签名**：以后做正式包要固定签名，否则覆盖安装可能提示签名不一致，只能卸载重装（云端数据不丢，本机记住的身份会重置）。
- 入口是 `www/index.html`（星河页），星页右下 `◈` 回主界面 `main3.html`。
- 手机上安装需允许浏览器/文件管理器「安装未知应用」。

## v1.2（versionCode 3）— 2026-12-31

- 含：星河洗牌顺序（一轮不重复）、全屏与炸开同步、功能区「设置」入口、设置里「纯净模式」与「安卓 App」块（网页显示下载 APK，App 内换成「检查更新」）、电脑端宽屏加宽（≥1280/≥1440/≥1800 三档）、手机端面板横向溢出修复。
- APK：out/starlily-debug.apk，12,721,065 字节，sha256 2fc14735905b850d5f2fc4745a9f0a093521c61a9d622a11a8320e1235df0740；versionCode 3 / versionName 1.2；签名证书 SHA-256 仍为 1c596e33…（可覆盖 1.0/1.1 安装，数据保留）。
- 线上：pk/starlily-debug-1.2.apk（commit 2199daa8）；main3.html（commit 02494525，设置里带下载入口，#appDownload 的 href 写死为 pk/starlily-debug-1.2.apk）；pp-version.js（commit e984e7ce7，versionCode 3 / 1.2）。
- **发版注意**：每次发新版要同步改 ① uild.gradle versionCode/versionName；② main3.html 的 #appDownload href（及 App 描述）；③ pp-version.js 的 versionCode/versionName/apk/notes；④ 上传新 APK。网页里设置→应用的下载按钮**没有走清单**，是写死的版本文件名。
- git push 在大文件（APK）上不稳时，可用 GitHub Contents API PUT 上传（见 .tmp/pw/deploy-1.2-api.py）；顺序：APK → main3 → app-version.js。
- MuMu 实测：1.1→1.2 覆盖安装成功、数据保留；App 内 3/1.2 对 3/1.2 不弹提示；设置→检查更新显示「已是最新版本（1.2）。」；纯净模式正常；星河页含洗牌与全屏同步逻辑。

## v1.3（versionCode 4）— 2027-01-01 凌晨

- 新增**区域级定位**：首页「双城」卡片头部「定位」按钮（手机上也显示头部了）；城市显示为 `城市·区`（如 `重庆·渝中`）；设置里新增「这台设备 Y/L」（`starlily-who` 存本机），定位/随笔/纪念日按它记账；身份不明确时自动定位跳过，手动点定位会打开设置提示先选身份。
- **只存城市 + 区名 + 城市中心坐标**（open-meteo），设备坐标用完即丢；反查用 BigDataCloud（`localityLanguage=zh-Hans`）；失败时 IP 兜底链 ipinfo.io → api.ip.sb → ipwho.is；拒绝授权不兜底；30 分钟节流（`starlily-loc-at`）；手动点「定位」强制新位置（maximumAge 0）。
- App：新增 `@capacitor/geolocation@9.0.1`（Android 只申请 `ACCESS_COARSE_LOCATION`，无 FINE；插件对象在 WebView 里是 `window.Capacitor.Plugins.Geolocation`，没有 `registerPlugin`）；`build.gradle` 4/1.3。APK `out/starlily-debug.apk` 22,785,652 字节，sha256 `b47b930b64e47ef98c23510206226ff7be948938e2c0e8a7216bb2681cec7a59`，证书 SHA-256 仍 `1c596e33…`。包变大（12.7→22.8MB）是定位插件带入 Play Services Location 依赖。
- 线上：`apk/starlily-debug-1.3.apk`（commit `a315d00de`）、`main3.html`（`aed5c1632`）、`app-version.js`（`6b8afa10c`，4/1.3）。**发版时记得同步改 main3 的 `#appDownload` href**。
- 测试注意：**别对真实资料跑定位测试**（第一次 App 测试因 CDP 注入的补丁被 Capacitor 重新注入覆盖，导致真实资料被改成大连，已恢复）。App 端安全测试见 `.tmp/pw/test-app-geoloc2.py`（先设 `starlily-loc-at` 节流 + 加载后 Runtime.evaluate 打 fetch 补丁 + 设 `starlily-who=me` 再点定位）。MuMu 模拟器已卸载 App 并关机。
- 使用：每台设备在 **设置 → 这台设备** 里选自己是 Y 还是 L；Y 手机选 Y、她手机选 L（一次即可，存本机）。

## v1.4（versionCode 5）— 2027-01-01

- 改名 **YL**（capacitor.config appName、strings.xml、网页标题、manifest name/short_name）；新图标「风雨兰剪影 + 星轨弧」（`web/card2-starfield/icon-512.png`，由 `.tmp/pw/make-yl-icon.py` 从 `assets/fg-alpha.webp` 裁花 + 画星轨弧生成；安卓图标/11 张 splash 由 `scripts/make-android-assets.py` 重生成）；旧图标备份 `backups/2027-01-01/_before-icon/`。
- 启动过场：`launch.js` / `launch.css` / `launch-lily.png` / `launch-arcs.png`（已加入 `scripts/bundle-web.mjs` items）。原生冷启动显示一次（sessionStorage `yl-launch-shown`）；`?launch=1` 可预览；花轻摆 1.3s → 星轨弧 1.75s 转 100° → "YL"/副标题淡入 → 1.82s 淡出，点按跳过；`prefers-reduced-motion`/矮屏适配。`index.html` 的 rAF 主循环等 `yl-launch-done` 再开始（星系诞生不丢）；main3 只覆盖。**入口顺序未改（仍 index 星河）**。
- APK：23,380,566 字节，sha256 `55706ca64415db422cda9310f5e4284d933011c5dec0a93a009ec8d0b325069e`，versionCode 5 / 1.4，label `YL`，证书不变。首版 1.4（`4f13e425…`，横屏布局未修）未发放；已用 `deploy-1.4-fix-api.py` 重传 `launch.css` + APK。
- 部署注意：逐文件 Contents API PUT 会各生成一个 commit → 多个 Pages 构建排队（13 文件 ~3–5 分钟）；建议改用 Git Data API 合并一次提交。
- MuMu 实测：冷启动过场显示并正常结束（launchShow=true, shownFlag=1），随后 phase born→galaxy；横屏 1680×720 修后不挤。模拟器已卸载 App 并关机。

## v1.5（versionCode 6）— 2027-01-01 上午

- 新增设备访问记录：`visit-log.js`（4 个页面加载）+ `visits.html`（记录页）；`bundle-web.mjs` items 加 `visit-log.js`、`visits.html`；`main3.html` 设置里加「查看设备访问记录 →」链接、下载链接 → `apk/starlily-debug-1.5.apk`。
- 记录存 `bag` 隐藏行 `__STARLILY_VISITS__`（`note={v:1,visits:[…]}`，最多 300 条；打开记一条 `open`，后台 >30 分钟回来记 `resume`；同标签会话只记一次打开；字段：t/ev/did/who/via/page/app/label/ua/w/h/dpr/tz/lang；不记录精确位置）。
- APK：23,389,462 字节，sha256 `0de7ece9b86ac87f4c5f085384d433b0c8b7de72c5a570cd1ed95dd963c13088`，versionCode 6 / 1.5，label YL，证书不变。线上 `apk/starlily-debug-1.5.apk`；`app-version.js` 6/1.5。
- 部署：`deploy-1.5-gitdata.py` 用 Git Data API 一次提交（commit `52170da0a`，一次 Pages 构建）。**以后优先用 Git Data API**，别逐文件 Contents PUT。
- 测试：`test-visits.py` 全过；伪造原生分支（via=app、label 含 YL App、app=1.5）通过；真实云端保持 2 行 bag。MuMu 1.5 实测没做成（切飞行模式后 adb 挂、重启 offline，已请求关机）。

## v1.6（versionCode 7）— 2027-01-02

- **入口顺序**：`bundle-web.mjs` items 由 `index.html` 改为 `star.html`，并在打包末尾写 `www/index.html` 为 launcher（`location.replace('main3.html')`）→ App 打开先主界面；网页根 `index.html` 是网页端的 redirect → `star.html`（不变）。`main3.html` 记忆 tile、`memory-write.html` 看星河、`subpage.html` memory 重定向都改指 `star.html`；`manifest.json` start_url → `./star.html`；`visit-log.js` 页名 `star.html → 星河`。
- **（隐性）记录页移出软件**：bundle-web 移除 `visits.html`；主界面设置删掉「查看设备访问记录 →」；上报 `visit-log.js` 保留。本机后台监控在 `tools/visit-monitor/`（不打包）。
- `main3.html` 下载链接 → `apk/starlily-debug-1.6.apk`；`app-version.js` 1.6 / versionCode 7，notes 只写入口顺序（不含隐性记录的字样）。
- 规则见 `docs/TECH-SPEC.md §7` 与 `docs/INTERNAL-LOG.md`。

## v1.7（versionCode 8）— 2027-01-02 下午

- 相册页 `album.html`（新）：上传（Storage `album/`）、浏览/删除；数据在 `bag` 隐藏行 `__STARLILY_ALBUM__`；「选择加入记忆展示」开关 → 多选/框选（最多 10）→ 逐张标签+一段话 → 写入记忆草稿 `photoWords`（选中在前 + 原有未选中的补到 10 + 空位补空）并回写相册 tag/txt；星河空位占位（`PHOTO_EMPTY`）。
- 动态配图：`subpage.html?s=mood` 可选最多 4 张 → Storage `moments/` → photos `section='moments', caption='#m<id>'` → 列表显示缩略图；删动态连带删图。
- 主界面 tile 加「相册」并重编号（相册 V / 记忆 VI / 设置 VII）；`bundle-web.mjs` items 加 `album.html`；下载链接 → `apk/starlily-debug-1.7.apk`；`app-version.js` 8/1.7。
- APK：23,393,325 字节，sha256 `b62250d1036c11557ac26a7e832d4c8af21714ec574496ef45c57dbbc19c7184`；线上 commit `508e3dd69`。测试 `test-album-mood-17.py`（mock 云端+Storage）全过。

### v1.8（versionCode 9）· 2027-01-02
- 首页「记忆相册」支持手动左右滑动（触摸 + 桌面鼠标；`dragstart` 阻止原生图片拖拽）；轻点仍打开大图，滑动后 400ms 内不误触。
- 设置打开不再自动聚焦城市输入框（不弹手机键盘）。
- 功能区收起 / 返回（`pageshow`、`popstate`、点 tile）后直接回到主界面。
- 手机端功能区展开时隐藏上方卡片/品牌字，面板上移占位。
- 相册页底部加「旧版「记忆文案」编辑页 → `memory-write.html`」入口。
- 测试 `test-main3-fixes-18.py` 全过；APK 23,394,149 字节，sha256 `e5316d6451e853165289afe2f461f5688d0a04be20bd41a2f40a4ba1845f9c6a`；线上 commit `815dfa2e3`。

### v1.9（versionCode 10）· 2027-01-02
- 相册二级分类（`albums` + 每张 `alb`，默认相册 `default`，封面 `cover` 默认第一张可在相册设置更换）、照片备注 `memo`。
- 全屏查看器：铺满、双指/双击/滚轮放大、拖动平移、上滑显示文字/下滑收起、左右滑翻页、长按照片设置（备注/设封面/移到相册/保存到手机/分享/多选/删除）；长按相册卡片或「相册设置」：改名/备注/封面/保存全部/分享/多选/删除相册。
- 新增原生插件 `AlbumNativePlugin.java`（`saveToGallery` → `Pictures/YL`（API 29+ MediaStore）；`shareImage`/`shareText` → 系统分享面板）；`MainActivity` 于 `super.onCreate` 前 `registerPlugin(AlbumNativePlugin.class)`；`AndroidManifest.xml` 加 `WRITE_EXTERNAL_STORAGE (maxSdkVersion=28)`；Web 引入 `capacitor.js`（`bundle-web.mjs` items 加 `capacitor.js`）。
- 预览干净：照片瓦片不显示文字/徽标；「已在记忆展示中」只在记忆编辑界面显示。
- 测试 `test-album-19.py` 全过；APK 23,444,409 字节，sha256 `78099bfe65627c0e680768756f2c514d4bd13fd29e6b0a28918cb3bae8b45458`；线上 commit `a4083f6f9`。

### v1.10（versionCode 11）· 2027-01-02
- 依赖新增 `@capacitor/app@9.0.3`（系统返回键 `backButton` 事件 + `exitApp`）；各页面引入 `capacitor.js` + `orientation-ask.js`；`bundle-web.mjs` items 加 `orientation-ask.js`。
- 返回主界面时回到功能区预览（`sessionStorage['yl-return-fn']`）；各页系统返回逐级（album 弹层→查看器→多选→二级→一级→上一级；main3 弹层→功能区→主界面才退出）。
- 横屏：`AndroidManifest.xml` 主 Activity `screenOrientation="portrait"`；`AlbumNativePlugin.setOrientation({mode:'portrait'|'landscape'})`；`orientation-ask.js` 监听 `deviceorientation.gamma` 显示底部确认提示（横屏查看 / 保持竖屏），回正自动回竖屏。
- 相册：查看器全净（删 vClose/vCount/vPrev/vNext/vHint）、长按直接多选、底部操作 7 项含新建相册、备注 sheet、顶栏「!」说明 sheet 与新建相册置顶、去 `.albmore`、封面 `aspect-ratio:1`、触摸长按后拖动框选（直接滑动=滚动）。
- 主界面手机端：`--dockH` 动态量测 `#rightDock` 高度，`--mobTop` 与功能区面板都排在其下；撤销 1.8 的隐藏做法。
- 测试 `test-back-orient-110.py`、`test-album-110.py` 全过；APK 23,465,697 字节，sha256 `5b836b63e10207171e2079161514eb7ef47b3e702fc9820674d4cdb8a495fbd0`；线上 commit `e61754ec0`。
