# 内测发布检查清单（v1.0.1）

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
| Release APK | `app/build/outputs/apk/release/app-release.apk` | **当前为 debug 密钥签名**，仅内测/本地安装，**不是** Play 商店正式签名包 |

正式商店包：在本机配置生产 `signingConfig`（勿提交 keystore/密码），再执行 `assembleRelease`。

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
