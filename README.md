# CheckInApp（打卡助手）

纯本地数据的 Android 健身打卡应用：用 Markdown 管理周训练计划，支持每日勾选/数值打卡、进度环、统计与本地提醒。

## 技术栈

- Kotlin + Jetpack Compose (Material 3)
- Room + Hilt + Coroutines / Flow
- minSdk 26 / targetSdk 34

## 环境要求

- JDK 17 推荐（AGP 8.x）
- Android SDK（`local.properties` 中配置 `sdk.dir`，勿提交该文件）
- 本仓库已包含 Gradle Wrapper（Gradle 8.5）

## 构建

在仓库根目录执行：

```powershell
# Debug APK
.\gradlew.bat assembleDebug

# Release APK（默认未开启 minify；未配置正式签名时使用 debug 签名以便本地安装）
.\gradlew.bat assembleRelease
```

Release 产物路径：

```
app/build/outputs/apk/release/app-release.apk
```

（文件名以 `app/build/outputs/apk/release/` 目录下实际 APK 为准。）

Unix / macOS：

```bash
./gradlew assembleDebug
./gradlew assembleRelease
```

### 自定义签名（可选）

不要把 keystore 或密码提交进仓库。可在本机 `~/.gradle/gradle.properties` 或 CI 密钥中配置，再在 `app/build.gradle.kts` 的 `signingConfigs` 中引用。当前仓库默认生成可安装的 release 产物，适合本地分发与验收。

## 测试

```powershell
.\gradlew.bat test
```

仅 Debug 单元测试：

```powershell
.\gradlew.bat testDebugUnitTest
```

Lint：

```powershell
.\gradlew.bat lint
```

## 应用标识

| 字段 | 值 |
|------|-----|
| applicationId | `com.checkin.app` |
| versionName | `1.0` |
| versionCode | `1` |
| 启动名 | 打卡助手 |

## 项目结构（简）

```
app/src/main/java/com/checkin/app/
  data/     # Room 实体、DAO、Repository、备份
  domain/   # Markdown 解析、提醒、统计
  ui/       # Compose 屏幕与 ViewModel
  di/       # Hilt 模块
docs/       # 需求与设计说明
```

更多协作约定见 [AGENTS.md](AGENTS.md)。

## 许可证与隐私

应用数据默认仅存于本机；不包含云同步账号体系。发布到应用商店前请自行补充隐私政策与商店素材（本仓库不包含上架流程）。
