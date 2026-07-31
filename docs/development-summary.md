# CheckInApp 开发总结（v1.0.1）

## 已实现功能

### 1. 项目基础
- Kotlin + Jetpack Compose + Material 3 + Hilt + Room（DB version 3，含 `1→2`、`2→3` Migration）
- 单模块 `:app`，包名 `com.checkin.app`（不变更）
- minSdk 26 / targetSdk 34 / versionName **1.0.1** / versionCode **2**
- 深色主题与 DataStore 外观开关

### 2. 数据层
- 实体：`PlanTemplate`、`DailyTask`（含 `category` / `stableKey` / `isArchived`）、`CheckInRecord`、`WeeklySummary`、`ReminderSetting`
- Repository：Template / Task / Record
- 默认 Markdown 模板初始化（assets）
- **备份**：`BackupCodec`（纯校验/序列化）+ `BackupService`（导出/导入）
  - 导入前完整校验；失败不写库
  - 导入前自动写入 `filesDir/backup-recovery/` 恢复快照
  - 设置页确认对话框 + 导入后刷新提醒调度

### 3. Markdown 解析
- 扁平表 + 多层计划（周总表 + 分日详细动作）
- 星期 1–7；CHECKBOX / NUMBER；单位 个/km/秒/分钟；`[分类]` 与 `目标：N`
- `TemplateEditorValidator` 统一名称/Markdown/任务合法性

### 4. 模板编辑
- 列表、新建、编辑、删除、激活当前计划
- 编辑器：校验状态文案、`canSave` 控制保存按钮、未保存修改确认（BackHandler + 对话框）
- 保存编辑使用 `replaceTasksPreservingHistory` / `TaskHistoryMerge`，匹配任务保留 id/stableKey，避免历史打卡丢失

### 5. 每日打卡与统计
- 首页：今日任务、勾选/数值打卡、分类进度环、完成率
- `CheckInLogic` 纯函数构建打卡记录；`HomeViewModel` 注入 `Clock`（可测）
- `StatsCalculator`：日完成率、区间汇总、连续打卡（跳过无任务休息日）

### 6. 提醒
- AlarmManager + `ReminderReceiver` + 开机 `BootReceiver`
- 设置页开关与时间；导入后重新 `scheduleDailyReminders`

### 7. 测试与 CI
- JVM 单测覆盖：解析边界、模板生命周期、打卡、统计、备份编解码、历史合并、编辑器校验、打包资源
- GitHub Actions：`.github/workflows/android-ci.yml` — push/PR 运行 `test`、`lint`、`assembleDebug`、`assembleRelease`

## 非目标（保持）
- 无账号、无云同步、无广告/分析 SDK
- 不提交 `local.properties`、keystore、APK 与 build 产物

## 相关文档
- 需求：`docs/requirements.md`
- 发布验收：`docs/release-checklist.md`
- 待办：`docs/backlog.md`
