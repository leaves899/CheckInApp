# Backlog（大路线图：10 个版本里程碑 v1.1 → v3.0）

按优先级排序。本次 v1.0.1 聚焦 CI、测试、备份安全、模板编辑体验与文档同步。

## P0（影响正确性 / 数据安全）

- 增加基于 Room in-memory / 仪器测试的 `BackupService.importJson` 端到端事务测试（当前以 `BackupCodec` 纯校验 + 事务语义保证为主）
- 生产签名配置文档化（仍不入库密钥）：CI 可选 secrets 签名
- 导入后强制刷新 Home/Statistics 订阅（目前依赖 Flow 与重新进入页面；可增加全局 “dataGeneration” 事件）

## P1（体验与可维护性）

- 模板编辑器实时防抖解析（大量 Markdown 时避免每次按键全量 parse）
- 统计页图表（原计划 Vico，尚未落地）
- 备份文件选择器 MIME 兼容性（部分 ROM 仅 `*/*`）
- Instrumentation / Compose UI 冒烟（需模拟器）

## P2（增强）

- 多语言 / 无障碍标签完善
- 小部件（桌面今日进度）
- 导出 CSV 周报
- 可选生物识别锁定本地备份文件

## 已知限制（不阻塞内测）

- Release APK 默认 debug 签名，不可用于 Play 上架
- 无真机自动化 E2E 在 CI 中运行
- `exportSchema = false`，复杂迁移依赖手写 Migration + 单测

## 进度追踪（goal 驱动持续开发，v1.1 → v3.0，共 50+ 轮）

路线图（每轮一个可验证交付，质量门：`gradlew test` 全绿；UI/构建改动加 `lint`+`assembleDebug`；
质量野心：测试基线从 14 套件 106 用例增长至 **30+ 套件 300+ 用例**）：

| 版本 | 轮次 | 交付物 | 状态 |
|------|------|--------|------|
| v1.1 | R1 | 备份导入端到端事务测试（BackupServiceTest，Robolectric + Room in-memory，5 用例） | ✅ 2026-08-15 |
| v1.1 | R2 | 生产签名配置文档化（环境变量注入 + CI 可选 secrets 签名，密钥不入库） | ✅ 2026-08-15 |
| v1.1 | R3 | 导入后强制刷新（全局 DataGenerationSignal，Home 重订阅 + Statistics 重载） | ✅ 2026-08-15 |
| v1.1 | R4 | 统计图表升级 Vico（折线+柱状；ChartDataMapper 纯逻辑 + 5 用例；旧 Canvas 保留在 git 历史作回退） | ✅ 2026-08-15 |
| v1.1 | R5 | CSV 周报导出（CsvReportGenerator 纯逻辑 + 7 用例；设置页导出按钮） | ✅ 2026-08-15 |
| v1.1 | R6 | 收尾：版本 bump **1.1.0 / versionCode 3** + 全量验证 + 里程碑汇报 | ✅ 2026-08-15 |
| **v1.1** | **里程碑** | **数据安全 + 统计可视化交付完成（R1–R6）** | ✅ |
| v1.2 | R7 | 模板编辑器输入防抖（300ms；脏标记即时、校验防抖；3 新用例 + 2 用例适配） | ✅ 2026-08-15 |
| v1.2 | R8 | 补卡（Home 补卡入口 + MakeUpDialog 近 7 天选择 + checkInForDate；4 新用例） | ✅ 2026-08-15 |
| v1.1 | R3 | 导入后强制刷新（全局 dataGeneration 事件） | ✅（见上） |
| v1.2 | R9 | 备注照片【schema】（photoPath 列 + DB v4 迁移 3→4 + 备份往返 + TaskCard 备注/照片 UI + 4 测试套件扩展） | ✅ 2026-08-15 |
| v1.2 | R10 | 任务类型扩展（TIMER 计时任务：___秒/___分钟/___小时等；自定义单位 ___组/___圈；勾选列优先语义；备份/统计/CSV/校验全链路适配；+14 用例） | ✅ 2026-08-15 |
| v1.2 | R11 | 批量打卡（BatchCheckInPlanner 纯逻辑 + 一键全勾今日 + 补卡对话框连续补打 3/7 天；+12 用例） | ✅ 2026-08-15 |
| v1.2 | R12 | 多模板并行（多选启用/停用 + 今日/补卡/统计/周报任务合并；TemplateRepositoryTest 新套件；+9 用例） | ✅ 2026-08-15 |
| v1.2 | R13 | 模板分享（TemplateShareFormatter 纯逻辑 + 复制剪贴板 + ACTION_SEND 系统分享；+6 用例） | ✅ 2026-08-15 |
| v1.2 | R14 | 收尾：版本 bump **1.2.0 / versionCode 4** + 全量验证 + 里程碑汇报 | ✅ 2026-08-15 |
| v1.3 | R15 | 目标与里程碑（TrainingGoal 实体 + DB v5 迁移 4→5 + 自动进度累计 + 备份支持 + 统计页目标区块；+18 用例） | ✅ 2026-08-15 |
| v1.3 | R16 | 成就徽章（AchievementCalculator 纯逻辑 9 徽章 + 统计页徽章网格；+11 用例） | ✅ 2026-08-15 |
| v1.3 | R17 | 日历热力图（HeatmapDataMapper 纯逻辑 + 统计页 GitHub 风格热力图；+6 用例） | ✅ 2026-08-15 |
| v1.3 | R18 | 周期对比（PeriodComparisonCalculator 纯逻辑 + 统计页周/月对比卡片；+5 用例） | ✅ 2026-08-15 |
| v1.3 | R19 | 月年回顾（ReviewGenerator 纯逻辑中文摘要 + 统计页回顾卡片；+6 用例） | ✅ 2026-08-15 |
| v1.3 | R20 | 分享卡片（ShareCardGenerator 纯逻辑 + 统计页分享按钮 ACTION_SEND；+4 用例） | ✅ 2026-08-15 |
| v1.3 | R21 | 收尾：版本 bump **1.3.0 / versionCode 5** + 全量验证 + 里程碑汇报 | ✅ 2026-08-15 |
| v2.0 | R22 | 桌面小部件（CheckInWidgetProvider Hilt+goAsync + 今日进度/连续打卡 + 点击开应用；+3 用例） | ✅ 2026-08-15 |
| v2.0 | R23 | 多语言（LanguageRepository DataStore 偏好 + attachBaseContext 应用 + 中文/English 核心文案 + 设置页语言选择；+7 用例） | ✅ 2026-08-15 |
| v2.0 | R24 | 模板市场（模板导入：TemplateImportParser 纯逻辑 + 文件选择导入 + 不自动激活；+6 用例） | ✅ 2026-08-15 |
| v2.0 | R25 | 训练周期分段（TrainingCycleCalculator 纯逻辑 + CycleRepository + 首页周期进度卡 + 设置页配置；+11 用例） | ✅ 2026-08-15 |
| v2.0 | R26 | 自动备份（替代 Health Connect 决策项）：AutoBackupPolicy 纯逻辑 + AlarmManager 每日备份 + 保留 7 份 + 设置开关；+6 用例 | ✅ 2026-08-15 |
| v2.0 | R27 | 收尾：版本 bump **2.0.0 / versionCode 6** + 全量验证 + 里程碑汇报 | ✅ 2026-08-15 |
| v2.1 | R28 | 体重体脂（BodyMetric 实体 + DB v6 迁移 5→6 + 记录 CRUD + 备份支持；+9 用例） | ✅ 2026-08-15 |
| v2.1 | R29 | 自定义主题（ThemePalettes 色板纯逻辑 + 设置页主题色选择 + AppColors 动态强调色；+5 用例） | ✅ 2026-08-15 |
| v2.1 | R30 | 提醒增强（ReminderMessageBuilder 纯逻辑 + 通知嵌入今日进度 + 测试提醒按钮；+6 用例） | ✅ 2026-08-15 |
| v2.1 | R31 | 循环计划（DayRotationCalculator 纯逻辑 + 按星期轮换模板 + 模板页配置；+10 用例） | ✅ 2026-08-15 |
| v2.1 | R32 | 自动加密备份（EncryptedBackupCodec AES-256/GCM 纯逻辑 + 密码设置 + 加密导入；+8 用例） | ✅ 2026-08-15 |
| v2.1 | R33 | 生物识别应用锁（AppLockPolicy 纯逻辑 + KeyguardManager 凭据确认 + 锁定覆盖层；+4 用例） | ✅ 2026-08-15 |
| v2.1 | R34 | 收尾：版本 bump **2.1.0 / versionCode 7** + 全量验证 + 里程碑汇报 | ✅ 2026-08-15 |
| v2.2 | R35 | UI 自动化（Robolectric + Compose UI 测试：TaskCard/BottomNavBar；+3 用例） | ✅ 2026-08-15 |
| v2.2 | R36 | 性能优化（Gradle 并行/缓存 + countPerfectWeeks 分组 + LazyColumn key + 大数据回归；+3 用例） | ✅ 2026-08-15 |
| v2.2 | R37 | 本地崩溃日志（CrashLogRecorder + 格式化纯逻辑 + 设置页查看/清除；+8 用例） | ✅ 2026-08-15 |
| v2.2 | R38 | 无障碍（NumberInputChip 语义 + 触达目标审计 + AccessibilityUiTest；+3 用例） | ✅ 2026-08-15 |
| v2.2 | R39 | 测试质量提升（替代架构评估决策项）：Record/Goal/BodyMetric Repository 层测试 +12 用例，基线突破 **300+** | ✅ 2026-08-15 |
| v2.2 | R40 | 发布元数据契约测试（ReleaseMetadataTest +6 用例 + release-checklist 自检章节；替代上架准备决策项） | ✅ 2026-08-15 |
| v2.2 | R41 | 收尾：版本 bump **2.2.0 / versionCode 8** + 全量验证 + 里程碑汇报 | ✅ 2026-08-15 |
| v2.3 | R42 | 图片分享卡片（ShareCardPainter android.graphics 绘制 + FileProvider 分享 + 指标暴露；+5 用例） | ✅ 2026-08-15 |
| v2.3 | R43 | 模板二维码（ZXing 生成 + 容量校验 + 模板卡片二维码对话框；+5 用例） | ✅ 2026-08-15 |
| v2.3 | R44 | 数据导出增强（DataCsvExporter 记录/指标/目标 CSV + 设置页 3 导出；+5 用例） | ✅ 2026-08-15 |
| v2.3 | R45 | 模板导出 .md 文件（TemplateFileNaming 纯逻辑 + 模板卡片导出按钮；替代多设备迁移决策项；+5 用例） | ✅ 2026-08-15 |
| v2.3 | R46 | 收尾：版本 bump **2.3.0 / versionCode 9** + 全量验证 + 里程碑汇报 | ✅ 2026-08-15 |
| v3.0 | R47 | 本地训练建议引擎（TrainingInsights 规则引擎 + 首页建议卡；替代云同步/AI 决策项；+6 用例） | ✅ 2026-08-15 |
| v3.0 | R48 | 健康聚合（HealthAggregator 纯逻辑：体重/体脂趋势 + 统计页健康概览；+4 用例） | ✅ 2026-08-15 |
| v3.0 | R49 | 更新日志（Changelog 纯逻辑 + 设置页关于入口；+4 用例） | ✅ 2026-08-15 |
| v3.0 | R50 | 收尾：版本 bump **3.0.0 / versionCode 10** + 全量验证 + 最终里程碑汇报（**路线图全部完成**） | ✅ 2026-08-15 |

远期决策点（需产品决策，默认不做，用户可要求启用）：云同步/多端备份（违反本地优先）、社交排行榜/好友挑战（需账号）、Health Connect 集成、多设备本地迁移、Play 上架与生产密钥、AI 训练建议。

已知设计缺口（记录在案）：打卡照片文件本体（`filesDir/checkin_photos/`）不在 JSON 备份内，仅携带路径字符串——同设备恢复有效，跨设备/重装后路径可能悬空；照片纳入备份或改用相对路径需产品决策。
