# 内测发布检查清单（v3.0.0）

## 0. 自动化自检（发布前必须全绿）

质量门覆盖（CI 同款）：

```powershell
.\gradlew.bat test            # 53 套件 348 用例（当前源码；debug/release 变体同一套测试）
.\gradlew.bat lint            # 0 errors（warnings allowed）
.\gradlew.bat assembleDebug   # debug APK
.\gradlew.bat assembleRelease # release APK
```

自动化契约测试（发布元数据，防止意外破坏）：
- ReleaseMetadataTest：DB schema 版本、备份 schema 版本、自动备份/崩溃日志保留数、语言代码、主题色板
- PackagingConfigTest：proguard 规则、launcher 标识资源、Manifest 引用
- AppDatabaseMigrationTest：全部迁移（1→2 … 5→6）

## 1. 构建

```powershell
.\gradlew.bat clean
.\gradlew.bat test
.\gradlew.bat lint
.\gradlew.bat assembleDebug
.\gradlew.bat assembleRelease
```

| 产物 | 路径 | 说明 |
|------|------|------|
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` | 日常调试 |
| Release APK | `app/build/outputs/apk/release/app-release.apk` | **默认 debug 密钥签名**（内测/本地安装）；配置了生产签名环境变量后自动改用生产签名，见下 |

### 生产签名（可选，密钥永不入库）

`app/build.gradle.kts` 的 release 变体读取以下环境变量；**全部提供且 keystore 文件存在**时才启用生产签名，否则回退 debug 密钥（保持内测可用）：

| 环境变量 | 说明 |
|----------|------|
| `RELEASE_KEYSTORE_PATH` | keystore 文件路径 |
| `RELEASE_KEYSTORE_PASSWORD` | keystore 密码 |
| `RELEASE_KEY_ALIAS` | 密钥别名 |
| `RELEASE_KEY_PASSWORD` | 密钥密码 |

- **本地正式包**：设置上述变量后执行 `.\gradlew.bat assembleRelease`；生产密钥放本机安全位置，不放入仓库。
- **CI 正式包**（GitHub Actions）：在仓库 Settings → Secrets and variables → Actions 配置四个 secrets：
  - `ANDROID_KEYSTORE_BASE64` — keystore 的 base64 内容（如 `base64 -w0 release.keystore`）
  - `KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`
  
  `.github/workflows/android-ci.yml` 会在 `ANDROID_KEYSTORE_BASE64` 存在时自动解码 keystore 并注入上述环境变量；未配置时跳过该步，`assembleRelease` 仍用 debug 签名（内测 CI 产物）。

## 2. 自动化测试

- [ ] `.\gradlew.bat test` 全部通过（0 failures）
- [ ] CI workflow 在 push/PR 上绿色（`.github/workflows/android-ci.yml`）

覆盖重点：Markdown 边界、模板创建/编辑/激活、勾选与数值打卡、完成率与连续打卡、备份 round-trip 与失败场景。

## 3. 通知与权限（真机）

- [ ] Android 13+ 授予 `POST_NOTIFICATIONS`
- [ ] 打开早上/晚上提醒，确认通知渠道与定时触发
- [ ] 重启设备后提醒仍生效（`BootReceiver`）

## 4. 备份与恢复（真机）

- [ ] 设置 → 数据备份，导出 JSON
- [ ] 改几条打卡数据后 → 数据恢复
- [ ] 确认对话框文案可读；取消不导入
- [ ] 确认导入成功后首页计划/记录与提醒状态正确
- [ ] 故意导入损坏 JSON → 提示失败且**原数据仍在**
- [ ] 可在应用私有目录 `files/backup-recovery/` 看到导入前自动快照（开发者选项/文件探测）

## 5. 模板与历史打卡（真机）

- [ ] 新建模板并设为当前计划
- [ ] 完成若干打卡后编辑同名任务 Markdown 并保存
- [ ] 历史记录仍对应（未整表清空）
- [ ] 编辑器未保存修改时返回弹出确认
- [ ] 无效 Markdown 时保存按钮不可用

## 6. 真实设备冷启动

- [ ] 安装 debug 或 release（debug 签名）APK
- [ ] 冷启动进入首页，默认模板或已恢复数据正常
- [ ] 无崩溃、无空白导航

## 7. 仓库卫生

- [ ] 未提交 `local.properties`、`*.jks`、`*.keystore`、APK、`build/`
- [ ] README 版本与签名说明与 `app/build.gradle.kts` 一致
