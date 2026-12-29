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

- 本地产物：`out/starlily-debug.apk`（12.1MB，versionCode 1 / versionName 1.0，debug 签名，Android Debug 证书 SHA-256 `1c596e335bacd56eea21ffca8e24c58771a2e9d1cb0d1d0ecf9c1a5885857e6b`）。
- 手机下载：`https://0525qiran.github.io/star-lily/apk/starlily-debug-1.0.apk`（Pages 仓库 `apk/` 目录）。
- 已验证：aapt2 badging（包名/应用名/minSdk 26/targetSdk 37/INTERNET 权限）、V2 签名、APK 内 `assets/public/` 含最新 `index.html`（loadMemoryDraft + PHOTO_SRC）、`memory-write.html`（选图 + 压缩）。
- 尚未在真机运行验证（本机无模拟器/未连手机）。

## 更新网页后重新打包

- 云端内容（草稿、照片、动态、信件、天气、时间）是运行时联网读取的，**不用重新打包**。
- 改了网页代码（`index.html` / `main3.html` 等）之后：重新跑一次 `scripts\build-local.ps1`，把新的 APK 发到手机上覆盖安装。

## 注意

- 目前是 **debug 签名**：以后做正式包要固定签名，否则覆盖安装可能提示签名不一致，只能卸载重装（云端数据不丢，本机记住的身份会重置）。
- 入口是 `www/index.html`（星河页），星页右下 `◈` 回主界面 `main3.html`。
- 手机上安装需允许浏览器/文件管理器「安装未知应用」。
