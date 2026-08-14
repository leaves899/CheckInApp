# CheckInApp（打卡助手）v3.0.0

纯本地数据的 Android 健身打卡应用：用 Markdown 管理周训练计划，支持每日勾选/数值打卡、进度环、统计、本地提醒与 JSON 备份恢复。

## 技术栈

- Kotlin + Jetpack Compose (Material 3)
- Room + Hilt + Coroutines / Flow
- minSdk 26 / targetSdk 34
- versionName `3.0.0` / versionCode `10`

## 环境要求

- JDK 17 推荐（AGP 8.x）
- Android SDK（`local.properties` 中配置 `sdk.dir`，**勿提交**该文件）
- 本仓库已包含 Gradle Wrapper（Gradle 8.5）

## 构建

```powershell
# Debug APK（开发调试）
.\gradlew.bat assembleDebug

# Release 变体 APK（见下方签名说明）
.\gradlew.bat assembleRelease
```

| 命令 | 产物 | 签名 |
|------|------|------|
| `assembleDebug` | `app/build/outputs/apk/debug/app-debug.apk` | debug 密钥 |
| `assembleRelease` | `app/build/outputs/apk/release/app-release.apk` | **当前仓库默认使用 debug 密钥签名**，便于内测安装 |

### 本地 release（debug 签名）vs 商店正式包

- **内测 / 本地交付**：直接 `assembleRelease`，得到 debug 签名的 release 变体 APK，可安装到已允许未知来源/调试设备。**不是** Google Play 上架包。
- **正式商店签名包**：`app/build.gradle.kts` 会读取环境变量 `RELEASE_KEYSTORE_PATH` / `RELEASE_KEYSTORE_PASSWORD` / `RELEASE_KEY_ALIAS` / `RELEASE_KEY_PASSWORD`——全部提供且 keystore 存在时自动用生产签名，否则回退 debug 签名。**永远不要**把 keystore、密码或 `local.properties` 提交进 Git；CI 可用 secrets（`ANDROID_KEYSTORE_BASE64` 等）注入，详见 [docs/release-checklist.md](docs/release-checklist.md)。

Unix / macOS：

```bash
./gradlew assembleDebug
./gradlew assembleRelease
```

## 测试与 CI

```powershell
.\gradlew.bat test
.\gradlew.bat lint
```

GitHub Actions：`.github/workflows/android-ci.yml` 在 `push` / `pull_request` 上执行 `test`、`lint`、`assembleDebug`、`assembleRelease`。

## 应用标识

| 字段 | 值 |
|------|-----|
| applicationId | `com.checkin.app` |
| versionName | `3.0.0` |
| versionCode | `10` |
| 启动名 | 打卡助手 |

## 项目结构（简）

```
app/src/main/java/com/checkin/app/
  data/     # Room 实体、DAO、Repository、备份
  domain/   # Markdown 解析、提醒、统计、校验
  ui/       # Compose 屏幕与 ViewModel
  di/       # Hilt 模块
docs/       # 需求、开发总结、发布清单、backlog
```

- 协作约定：[AGENTS.md](AGENTS.md)
- 发布检查：[docs/release-checklist.md](docs/release-checklist.md)
- 待办：[docs/backlog.md](docs/backlog.md)

## 许可证与隐私

应用数据默认仅存于本机；不包含云同步账号体系。发布到应用商店前请自行补充隐私政策与商店素材。
