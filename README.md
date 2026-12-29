# 给你的星河 · Android APK（Capacitor 9）

把卡2 的网页（`0525qiran/star-lily`）打包成安卓 App，自带系统 WebView，不依赖 Google 服务（华为可用）。

## 组成

- `capacitor.config.json`：appId `com.starlily.app`，显示名「给你的星河」，webDir `www`，SystemBars 固定深色（浅色图标）。
- `scripts/bundle-web.mjs`：从 `../web/card2-starfield`（本地）或 `WEB_SRC`（CI 里的 star-lily checkout）复制上线用到的网页文件到 `www/`。
- `scripts/make-android-assets.py`：从 `icon-512.png` 生成暗色启动图标 / 启动页（已经生成好，改了图标再跑一次）。
- `android/`：Capacitor 生成的安卓工程（minSdk 26 / Android 8+，compileSdk 37）。
- `.github/workflows/android.yml`：GitHub Actions 云端构建 debug APK，产物 artifact 名 `starlily-debug-apk`。

## 本地

```powershell
D:\npm.cmd ci
node scripts/bundle-web.mjs
D:\npx.cmd cap sync android
```

本机没有 JDK / Android SDK，所以**编译在 GitHub Actions 里做**：

```powershell
gh workflow run android.yml -R 0525qiran/star-lily-app
gh run watch -R 0525qiran/star-lily-app
gh run download -R 0525qiran/star-lily-app -n starlily-debug-apk -D out
```

## 更新网页后重新打包

- 云端内容（草稿、照片、动态、信件、天气、时间）是运行时联网读取的，**不用重新打包**。
- 改了网页代码（`index.html` / `main3.html` 等）之后：push 到 `0525qiran/star-lily` 的 main，再 `gh workflow run android.yml` 重新构建，手机上覆盖安装新 APK。

## 注意

- 目前是 **debug 签名**（每次 CI 可能是新 keystore）：以后做正式包要固定签名，否则覆盖安装会提示签名不一致，只能卸载重装（云端数据不丢，本机记忆的身份会重置）。
- 入口是 `www/index.html`（星河页），星页右下 `◈` 回主界面 `main3.html`。
- 手机上安装需允许浏览器/文件管理器「安装未知应用」。
