# CheckInApp 开发总结（v3.0.0）

## v1.2 里程碑新增（2026-08-15）

### R7 模板编辑器输入防抖
- TemplateViewModel 拆 updateDirtyImmediately()（脏标记即时）+ runValidation()（防抖 300ms）：
  输入内容即时更新，校验/解析延迟到停顿后执行；editorInputSignal.debounce(300)

### R8 补卡（历史日期打卡）
- HomeViewModel 重构 persistRecord(task, taskId, date, ...) 共享核心（今日 checkIn 委托、
  checkInForDate 补历史日期、乐观更新 makeUpRecords）
- loadMakeUpDay(date) 按星期取任务 + 按日期取记录；MakeUpDialog（近 7 天 FilterChip + 任务列表）
- Home 右上“⏪ 补卡”入口

### R9 打卡备注与照片（DB v4）
- CheckInRecord.photoPath 可空列 + DB version 3→4 MIGRATION_3_4（ALTER TABLE）；
  备份编解码往返兼容旧 JSON（缺字段 → null）
- TaskCard 备注对话框 + 照片选择（GetContent → filesDir/checkin_photos/）
- 已知限制：照片文件本体不随 JSON 备份导出（仅路径），跨设备恢复路径可能悬空（待产品决策）

### R10 任务类型扩展（TIMER 计时任务 + 自定义单位）
- TIMER 计时任务：___秒/___分钟/___分/___小时/___时/___min/___hour 解析为
  taskType = "TIMER"，与 NUMBER 同样按“值 ≥ 目标”判定完成、进度按值/目标比例
- 自定义单位：___组/___圈/___次 等中文/字母单位解析为 NUMBER + 对应 unit
- 勾选优先语义：完成列 □ 的任务（无论备注是否含 ___）固定为 CHECKBOX，
  与完成列 ___个/___秒 的任务明确区分——默认模板均为完成列直接写占位符，不受影响
- 全链路适配：CheckInLogic（NUMBER/TIMER 共用数值语义）、StatsCalculator（完成/进度）、
  CsvReportGenerator（明细 名称 值/目标）、TemplateEditorValidator（TIMER 必须有目标）、
  TaskCard（目标展示 + 数值输入）、BackupCodec（校验与往返支持 TIMER）
- 单测 +14：解析器（TIMER 单位/自定义单位/勾选优先/含目标）、打卡逻辑（未达标/达标/超目标）、
  统计（完成语义/进度钳制）、CSV（明细/完成率）、校验器（TIMER 目标）、备份（TIMER 往返/非法类型拒绝）
- 测试基线：14 套件 129 用例 × debug/release


### R11 批量打卡（一键全勾 / 连续补打）
- 新增 `domain/batch/BatchCheckInPlanner`（纯逻辑）：为一组任务生成“补全”记录——
  CHECKBOX 直接勾选；NUMBER/TIMER 填入目标值（值 ≥ 目标即完成）；
  已有完成记录跳过（不覆盖用户打卡）；数字任务无目标时无法自动完成，跳过
- `HomeViewModel.completeAllToday()`：一键完成今日全部未完成任务，乐观更新今日状态与完成率
- `HomeViewModel.batchMakeUpForRange(days)`：连续补打最近 N 天（含今天）未完成任务，
  完成后刷新补卡对话框并记录补打数量（`lastBatchCount`）
- UI：Home 顶部“✅ 全部完成”按钮（仅今日有任务且未全完成时显示）；
  补卡对话框新增“补打最近3天 / 补打最近7天”与结果提示
- 单测 +12：BatchCheckInPlanner 8 用例（新套件）+ HomeViewModel 4 用例
  （插入/跳过已完成/更新已有未完成/跨天补打）
- 测试基线：**15 套件 141 用例** × debug/release


### R12 多模板并行（同日合并多模板任务）
- 激活语义从单选改为多选：`TemplateRepository.activateTemplate` 不再 `deactivateAll()`，
  只启用目标模板；新增 `deactivateTemplate`（停用单个）与 `getActiveTemplatesOnce()`
- 任务合并：今日任务 / 补卡 / 连续补打 / 统计 / CSV 周报全部改为“所有启用模板的当日任务合并”
  （HomeViewModel 三处 + StatisticsViewModel + SettingsViewModel）
- UI：TemplateCard 改为“已启用 / 点击启用（可多选）”，启用（CheckCircle）/ 停用（Close）切换
- 单测 +9：TemplateRepositoryTest 新套件 4 用例（多选激活/停用/一次性查询）
  + HomeViewModel 多模板合并 3 用例 + StatisticsViewModel 合并 1 用例 + TemplateViewModel 停用 1 用例
- 测试基线：**16 套件 150 用例** × debug/release


### R13 模板分享（Markdown 复制 / 系统分享）
- 新增 `domain/template/TemplateShareFormatter`（纯逻辑）：生成分享文本——
  内容无标题时补 `# 模板名`、描述以 blockquote 附注、原 Markdown 原样保留；
  顺序保证文本始终以标题开头
- UI：TemplateCard 新增“复制”（ContentCopy → 剪贴板 + Toast 反馈）与
  “分享”（ACTION_SEND text/markdown + EXTRA_SUBJECT 模板名 → 系统分享面板）
- 单测 +6：TemplateShareFormatterTest 新套件（标题补全/不重复/描述附注/空描述/内容保留/节序）
- 测试基线：**17 套件 156 用例** × debug/release


### R14 v1.2 里程碑收尾
- 版本 bump **1.2.0 / versionCode 4**（build.gradle.kts、设置页关于、README、release-checklist、AGENTS.md 同步）
- v1.2 里程碑交付（R7–R13）：模板编辑器防抖 / 补卡 / 备注照片(DB v4) / TIMER 计时任务+自定义单位 /
  批量打卡（一键全勾+连续补打）/ 多模板并行 / 模板分享
- 测试基线：**17 套件 156 用例** × debug/release 全绿；lint + assembleDebug + assembleRelease 通过
- 下一里程碑：v1.3 目标与成就（R15 起）


## v1.3 里程碑新增（2026-08-15）

### R15 目标与里程碑
- **TrainingGoal 实体**（训练目标）：标题 / 分类 / 目标值 / 单位 / 开始日期 / 截止日期 / 达成标记
- **DB version 4→5** + `MIGRATION_4_5`（CREATE TABLE training_goals）；DatabaseModule 注册迁移与 DAO
- `GoalProgressCalculator`（纯逻辑）：按分类 + 日期范围自动累计打卡数值（如“跑步累计 100 公里”），
  进度比例 0..1 钳制、达成判定（值 ≥ 目标）、忽略已归档任务
- `GoalRepository` / `GoalViewModel`：目标增删、达成标记切换、实时进度加载（数据变更信号驱动）
- UI：统计页新增“🎯 目标”区块（进度条 + 当前/目标 + 新建对话框 + 删除/标记达成）
- 备份：BackupPayload 新增 goals 数组（旧 JSON 兼容缺省为空）；导入后**保留多模板 isActive 状态**
  （修复 R12 后残留的“强制单 active”逻辑）
- 单测 +18：迁移 4→5、GoalProgressCalculator 7、BackupCodec goals 3、GoalViewModel 7
- 测试基线：**19 套件 174 用例** × debug/release


### R16 成就徽章
- `AchievementCalculator`（纯逻辑）：9 枚徽章全部由现有数据派生（无需持久化）——
  首次打卡 / 累计 10/50/100 次 / 最长连续 3/7/30 天 / 完美一周 / 目标达成；
  内部实现历史最长连续（跳过休息日、断档重置）与完美周计数（ISO 周分组、训练日全完成）
- `AchievementViewModel`：组合任务/打卡/目标数据计算解锁状态，数据变更信号驱动重载
- UI：统计页新增“🏆 成就”区块（徽章网格，已解锁高亮/未解锁上锁 + 解锁计数）
- `RecordRepository.getAllRecordsOnce()`（成就聚合数据源）
- 单测 +11：AchievementCalculator 9（空数据/首次/次数/连续/断档/完美周/目标）+ AchievementViewModel 2
- 测试基线：**21 套件 185 用例** × debug/release


### R17 日历热力图
- `HeatmapDataMapper`（纯逻辑）：每日完成率计算（复用 StatsCalculator）+ 按周分组为
  GitHub 贡献图结构（列=周、行=星期、周一在顶部、空位 null 对齐）+ 完成率 5 档颜色分级
- `StatisticsViewModel`：新增最近 12 周（84 天）热力图数据（复用历史记录查询）
- UI：统计页新增“📅 打卡热力图（近12周）”卡片（CalendarHeatmap 组件，格子颜色随完成率渐变）
- 单测 +6：HeatmapDataMapper 5（完成率/范围/按周分组/颜色分级/空数据）+ StatisticsViewModel 1
- 测试基线：**22 套件 191 用例** × debug/release


### R18 周期对比
- `PeriodComparisonCalculator`（纯逻辑）：本周/本月 vs 上周/上月对比——
  完成率与完成次数、delta（提升/回落）、通用区间对比（复用 StatsCalculator 区间汇总）
- `StatisticsViewModel`：新增 weeklyComparison / monthlyComparison（数据变更信号重载）
- UI：统计页新增“📈 本周 vs 上周 / 本月 vs 上月”对比卡片（跟随周/月标签切换，
  提升绿色 +x%、回落红色 -x%、完成次数对比）
- 单测 +5：PeriodComparisonCalculator 4（周对比/回落/月对比/空数据）+ StatisticsViewModel 1
- 测试基线：**23 套件 196 用例** × debug/release


### R19 月年回顾
- `ReviewGenerator`（纯逻辑）：月/年回顾汇总——完成打卡次数、完成率、最长连续、
  数值累计、达成目标数，并生成一段可读中文摘要（含按完成率分档的鼓励语）
- `StatisticsViewModel`：注入 GoalRepository，新增 monthlyReview / yearlyReview
  （数据变更信号重载）
- UI：统计页新增“📝 回顾”卡片（本月 + 今年两段摘要）
- 单测 +6：ReviewGenerator 5（月汇总/数值累计/年覆盖/目标计数/空周期）+ StatisticsViewModel 1
- 测试基线：**24 套件 202 用例** × debug/release（突破 200）


### R20 分享卡片
- `ShareCardGenerator`（纯逻辑）：打卡成果 → 可分享文本卡片（emoji 指标：本周完成率/连续打卡/
  累计完成/徽章解锁/目标达成 + 应用署名）
- `StatisticsViewModel`：新增 shareCardText（复用成就/目标/周完成率计算，数据变更信号重载）
- UI：统计页回顾卡片内新增“📤 分享成果”按钮（ACTION_SEND text/plain 系统分享）
- 单测 +4：ShareCardGenerator 3（全指标/零值省略/无徽章行）+ StatisticsViewModel 1
- 测试基线：**25 套件 206 用例** × debug/release


### R21 v1.3 里程碑收尾
- 版本 bump **1.3.0 / versionCode 5**（build.gradle.kts、设置页关于、README、release-checklist、AGENTS.md 同步）
- v1.3 里程碑交付（R15–R20）：训练目标(DB v5) / 成就徽章 / 日历热力图 / 周期对比 / 月年回顾 / 分享卡片
- 测试基线：**25 套件 206 用例** × debug/release 全绿；lint + assembleDebug + assembleRelease 通过
- 下一里程碑：v2.0 平台能力（R22 起）


## v2.0 里程碑新增（2026-08-15）

### R22 桌面小部件
- `CheckInWidgetProvider`（AppWidgetProvider + Hilt @AndroidEntryPoint + goAsync 异步查询 Room）：
  展示今日完成率/任务进度/连续打卡，点击打开应用，30 分钟周期刷新
- `CheckInWidgetDataCalculator`（纯逻辑）：任务+记录 → 小部件数据（完成率/完成数/总数/连续）
- 资源：widget_check_in 布局 + check_in_widget_info（4×2 可调尺寸）+ Manifest 注册
- 单测 +3：CheckInWidgetDataCalculator（完成率/休息日/连续）
- 测试基线：**26 套件 209 用例** × debug/release


### R23 多语言（i18n）
- `LanguageRepository`（DataStore）：语言偏好（跟随系统/中文/English），校验非法值；
  `mapLanguageCode` 纯函数（缺失/非法回退 system）
- `MainActivity.attachBaseContext` 应用语言（Application 注入早于 Activity，runBlocking 读偏好 →
  createConfigurationContext 覆盖 Locale）；setContent 监听语言变化 → recreate() 即时生效
- UI：设置页新增“🌐 语言”选择（跟随系统/中文/English FilterChip）→ `SettingsViewModel.setLanguage`
- 资源：核心文案抽离 strings.xml（导航/设置标签/widget 标题）+ 新增 **values-en** 英文翻译
- 单测 +7：LanguageRepository（mapLanguageCode 映射/默认/非法回退 + updateData 写入验证）
- 测试基线：**27 套件 216 用例** × debug/release


### R24 模板市场（模板导入）
- `TemplateImportParser`（纯逻辑）：外部 Markdown → 模板（提取标题/描述、解析任务计数，
  无可识别任务拒绝导入）
- `TemplateViewModel.importTemplateFromText`：解析 → 插入模板（**不自动激活**，多模板并行下
  用户自行启用）→ 写入任务
- UI：模板页标题栏新增“导入模板”按钮（GetContent 文件选择 → 读文本 → 导入 → Toast 反馈）
- 单测 +6：TemplateImportParser 4（标题/默认名/空白/无任务）+ TemplateViewModel 2（导入成功/拒绝）
- 测试基线：**28 套件 222 用例** × debug/release


### R25 训练周期分段
- `TrainingCycleCalculator`（纯逻辑）：阶段配置解析（“增肌期:4,减脂期:4”）、
  根据开始日期计算当前阶段/周期内周数/阶段内周数/进度/剩余天数/完成态
- `CycleRepository`（DataStore，@Named("cycle") 注入）：阶段配置 + 开始日期持久化
- `HomeViewModel`：加载并展示周期进度（refreshCycleProgress 支持配置变更后刷新）
- UI：首页新增“🔄 训练周期”进度卡（阶段名/第 x/y 周/进度条/剩余天数）；
  设置页新增“📅 训练周期”配置项（阶段列表编辑 + 从今天开始 + 清除）
- 单测 +11：TrainingCycleCalculator 8（解析/非法段/空/往返/首周/阶段切换/完成/空）+ HomeViewModel 3
- 测试基线：**29 套件 233 用例** × debug/release


### R26 自动备份（本地定期备份）
- `AutoBackupPolicy`（纯逻辑）：备份文件名（时间戳）+ 保留策略（按修改时间保留最近 7 份）
- `AutoBackupScheduler`（AlarmManager）：每天凌晨 3 点触发；`AutoBackupReceiver`（Hilt + goAsync）
  执行 `AutoBackupController.runAutoBackup`（导出 JSON → filesDir/auto-backup/ → 清理旧份）
- 设置：设置页“💾 自动备份”开关（默认关，开启即调度、关闭即取消）；
  应用启动时按开关恢复调度；Manifest 注册 receiver
- 说明：R26 原计划为 Health Connect（决策点默认不做），按路线图自主决策替换为本地自动备份
- 单测 +6：AutoBackupPolicy 4（文件名/保留策略/限额内/空）+ AutoBackupController 2（Robolectric 写文件/清理）
- 测试基线：**31 套件 239 用例** × debug/release（达成 30+ 套件目标）


### R27 v2.0 里程碑收尾
- 版本 bump **2.0.0 / versionCode 6**（build.gradle.kts、设置页关于、README、release-checklist、AGENTS.md 同步）
- v2.0 里程碑交付（R22–R26）：桌面小部件 / 多语言 / 模板导入 / 训练周期分段 / 自动备份
  （Health Connect 为决策点默认不做，以本地自动备份替代）
- 测试基线：**31 套件 239 用例** × debug/release 全绿（达成 30+ 套件目标）；
  lint + assembleDebug + assembleRelease 通过
- 下一里程碑：v2.1 健康数据与个性化（R28 起）


## v2.1 里程碑新增（2026-08-15）

### R28 体重体脂（健康数据 schema）
- **BodyMetric 实体**（每日体重 kg / 体脂率 %，日期唯一）+ **DB version 5→6** `MIGRATION_5_6`
- `BodyMetricRepository`（upsert 按日期）/ `BodyMetricViewModel`（数值校验：体重 20-300、体脂 1-70）
- UI：设置页新增“⚖️ 体重体脂”入口（最近记录列表 + 新增/更新 + 删除）
- 备份：BackupPayload 新增 bodyMetrics（旧 JSON 兼容缺省为空；日期唯一/数值非空校验）
- 单测 +9：迁移 5→6、BackupCodec bodyMetrics 3、BodyMetricViewModel 5
- 测试基线：**32 套件 248 用例** × debug/release


### R29 自定义主题
- `ThemePalettes`（纯逻辑）：4 组预设强调色（青绿/蓝/紫/橙，ARGB）+ byId/isValid
- `AppColors.applyAccent`：强调色动态化（RingPrimary/TextAccent/Success/GradientGreen 随主题变化，
  背景/文字基色不受影响）；`CheckInAppTheme(darkTheme, accent)` 应用
- `SettingsState.themeId`（DataStore 持久化）+ `SettingsViewModel.setTheme`（非法 id 忽略）
- UI：设置页新增“🎨 主题色”选择（色板 chips，带色块预览）；MainActivity 读取 themeId 应用
- 单测 +5：ThemePalettes（默认/唯一性/查找/未知/null/校验）
- 测试基线：**33 套件 253 用例** × debug/release


### R30 提醒增强
- `ReminderMessageBuilder`（纯逻辑）：早晚提醒文案嵌入今日任务进度（待完成数/完成率/完成庆祝），
  无任务与测试文案
- `ReminderReceiver` 升级：Hilt 注入 DAO + goAsync 查询今日任务/记录 → 计算完成数 → 通知
  （大文本样式展示完整文案）
- UI：设置页新增“📣 测试提醒”按钮（立即发送一条测试通知验证通知链路）
- 单测 +6：ReminderMessageBuilder（早/晚/无任务/完成庆祝/百分比/测试文案）
- 测试基线：**34 套件 259 用例** × debug/release


### R31 循环计划（按星期轮换模板）
- `DayRotationCalculator`（纯逻辑）：星期文本解析、轮换配置解析/格式化（“1:1,3,5;2:2,4”）、
  按星期过滤生效模板（null = 每天生效）
- `RotationRepository`（DataStore）：模板 → 生效星期映射持久化（复用 cycle DataStore）
- `HomeViewModel`：今日任务 = 启用模板中“今天生效”的任务合并（循环计划 × 多模板并行）
- UI：模板卡片新增“🔄”循环配置按钮（选择生效星期，不选 = 每天生效）
- 单测 +10：DayRotationCalculator 6 + HomeViewModel 2（合并/排除）+ TemplateViewModel 2（保存/清除）
- 测试基线：**35 套件 269 用例** × debug/release


### R32 自动加密备份
- `EncryptedBackupCodec`（纯逻辑，JVM 可测）：AES-256/GCM + PBKDF2（10 万轮）密钥派生，
  base64(iv+密文+tag)，带 MAGIC 前缀识别加密格式；错误密码/篡改抛异常
- `AutoBackupController.runAutoBackup(password)`：配置密码时自动备份写加密内容；
  `AutoBackupReceiver` 读取设置密码加密
- 设置：新增“🔐 加密备份”密码设置（存 DataStore，空密码关闭加密）与“📂 导入加密备份”
  （文件选择 + 密码 → 解密 → 复用校验/恢复流程）
- 单测 +8：EncryptedBackupCodec 7（加密格式/往返/错密码/篡改/明文拒绝/空密码/MAGIC）+ Controller 1
- 测试基线：**36 套件 277 用例** × debug/release


### R33 生物识别应用锁
- `AppLockPolicy`（纯逻辑）：锁开启且未解锁时要求验证；进入后台重置为锁定
- `MainActivity`：生命周期监听（ON_STOP → 锁定，ON_START → 要求解锁），
  **KeyguardManager 设备凭据确认**（生物识别设备自动用指纹/面容）→ 验证通过前显示锁定覆盖层
- 设置：新增“🔒 生物识别锁”开关（DataStore 持久化）
- 说明：使用 framework KeyguardManager（无新依赖），生物识别设备上自动调用指纹/面容
- 单测 +4：AppLockPolicy（开启未解锁/关闭/已解锁/后台重置）
- 测试基线：**37 套件 281 用例** × debug/release


### R34 v2.1 里程碑收尾
- 版本 bump **2.1.0 / versionCode 7**（build.gradle.kts、设置页关于、README、release-checklist、AGENTS.md 同步）
- v2.1 里程碑交付（R28–R33）：体重体脂(DB v6) / 自定义主题 / 提醒增强 / 循环计划 / 自动加密备份 / 生物识别锁
- 测试基线：**37 套件 281 用例** × debug/release 全绿（300+ 用例目标临近）；
  lint + assembleDebug + assembleRelease 通过
- 下一里程碑：v2.2 质量与发布（R35 起）


## v2.2 里程碑新增（2026-08-15）

### R35 UI 自动化（Robolectric + Compose UI 测试）
- 新增 `testImplementation(composeBom + ui-test-junit4)` 与 `isIncludeAndroidResources = true`：
  Compose UI 测试在 JVM（Robolectric）运行，无需模拟器
- 测试：TaskCardUiTest（CHECKBOX 渲染/点击回调/完成态）+ BottomNavBarUiTest（四标签渲染）
- 踩坑：Robolectric 默认 en locale → BottomNavBar 断言需 @Config(qualifiers = "zh-rCN")
- 单测 +3；测试基线：**39 套件 284 用例** × debug/release


### R36 性能优化
- 构建：`gradle.properties` 开启 `org.gradle.parallel` + `org.gradle.caching`（并行任务 + 构建缓存）
- 算法：`AchievementCalculator.countPerfectWeeks` 按日期分组一次（替代逐日全量 filter records，
  O(days×records) → O(records)）；`bestStreakDays` 已分组
- Compose：Home/Template 列表 `LazyColumn` 加 `key`（按 id 键控，减少重组）
- 回归：`AchievementCalculatorScaleTest`（500 条记录：50 个完美周 / 250 天连续 / 全成就计算完成）
- 单测 +3；测试基线：**40 套件 287 用例** × debug/release


### R37 本地崩溃日志
- `CrashLogFormatter`（纯逻辑）：崩溃日志文件名/格式化（时间/线程/异常/堆栈，堆栈截断）/保留策略
- `CrashLogRecorder`：安装为默认未捕获异常处理器（幂等），崩溃时写入 filesDir/crash-logs/
  保留最近 10 份，随后交回原处理器；`CheckInApp.onCreate` 安装
- 设置：新增“🛠️ 崩溃日志”项（数量 + 查看对话框 + 清除）
- 单测 +8：CrashLogFormatter 5（文件名/格式/截断/保留）+ CrashLogRecorder 3（Robolectric 写文件/保留/清除）
- 测试基线：**42 套件 295 用例** × debug/release


### R38 无障碍
- `NumberInputChip` 增加 contentDescription 语义（“记录数值，点击输入”，TalkBack 可读出）
- 审计：全部 Icon 均有 contentDescription（底部导航由标签文本提供语义，图标 decorative）
- `AccessibilityUiTest`（Robolectric Compose）：关键交互可点击（hasClickAction）、
  勾选状态可读、数值输入可达
- 单测 +3；测试基线：**43 套件 298 用例** × debug/release


### R39 测试质量提升（达成 300+ 用例目标）
- 说明：原计划为架构评估（决策点），替换为等价质量交付——补齐 Repository 层测试
- 新增套件：RecordRepositoryTest（4：日期委托/区间/缺省/插入 id）、
  GoalRepositoryTest（4：查询/插入/删除/更新）、BodyMetricRepositoryTest（4：查询/upsert 插入/upsert 更新/全量）
- 测试基线：**46 套件 310 用例** × debug/release —— **达成 300+ 用例目标** 🎯


### R40 发布元数据契约（替代上架准备决策项）
- `ReleaseMetadataTest`（新套件）：迁移覆盖至 v6、备份 schema 版本、自动备份保留 7 份、
  崩溃日志保留 10 份、语言代码集合、主题色板数量——发布前防止关键常量意外破坏
- release-checklist 新增“0. 自动化自检”章节（质量门命令 + 契约测试清单）
- 单测 +6；测试基线：**47 套件 316 用例** × debug/release


### R41 v2.2 里程碑收尾
- 版本 bump **2.2.0 / versionCode 8**（build.gradle.kts、设置页关于、README、release-checklist、AGENTS.md 同步）
- v2.2 里程碑交付（R35–R40）：Compose UI 自动化测试 / 性能优化 / 本地崩溃日志 / 无障碍 /
  测试质量提升（**46→47 套件 316 用例，达成 300+ 目标**）/ 发布元数据契约
  （架构评估与上架准备为决策点，以等价质量交付替代）
- 测试基线：**47 套件 316 用例** × debug/release 全绿；lint + assembleDebug + assembleRelease 通过
- 下一里程碑：v2.3 社区与生态（R42 起）


## v2.3 里程碑新增（2026-08-15）

### R42 图片分享卡片
- `ShareCardLayout`（纯逻辑）：1080×1440 卡片布局，指标行（emoji + 文本，零值跳过）
- `ShareCardPainter`（android.graphics，Robolectric 可测）：背景渐变 + 强调条 + 标题/行/页脚绘制到 Bitmap
- `ShareMetrics`：StatisticsViewModel 暴露图片卡片指标（累计次数/徽章/目标）
- UI：统计页新增“🖼️ 图片卡片”按钮（生成 PNG → FileProvider → ACTION_SEND image/png 系统分享）
- 单测 +5：ShareCardLayout 3 + ShareCardPainter 2
- 测试基线：**49 套件 321 用例** × debug/release


### R43 模板二维码
- 依赖：`com.google.zxing:core:3.5.3`
- `QrContent`（纯逻辑）：二维码内容容量校验（≤2000 字节，空白/超长拒绝）
- `QrCodeGenerator`（ZXing）：文本 → QR 像素数组（ARGB，白底黑点）
- UI：模板卡片新增“📱 二维码”按钮 → 对话框显示二维码（内容 = 分享文本，
  与 R24 导入闭环）+ 复制内容/超长提示
- 单测 +5：QrContent 3（合法/空白/超长）+ QrCodeGenerator 2（Robolectric 像素/空白）
- 测试基线：**51 套件 326 用例** × debug/release


### R44 数据导出增强
- `DataCsvExporter`（纯逻辑，RFC 4180）：打卡记录全量 CSV（日期/任务/类型/数值/完成/备注）、
  身体指标 CSV（日期/体重/体脂）、训练目标 CSV（标题/分类/目标值/单位/起止/达成）
- `SettingsViewModel`：三个导出方法（SAF CreateDocument text/csv）
- UI：设置页数据管理区新增“📊 导出打卡记录 / ⚖️ 导出身体指标 / 🎯 导出训练目标”
- 单测 +5：DataCsvExporter（表头/转义/指标/目标/escape）
- 测试基线：**52 套件 331 用例** × debug/release


### R45 模板导出 .md 文件（替代多设备迁移决策项）
- `TemplateFileNaming`（纯逻辑）：模板名 → 安全 .md 文件名（非法字符替换、50 字截断、空名回退）
- UI：模板卡片新增“导出 .md”按钮（SAF CreateDocument text/markdown → 写分享文本文件，
  与 R24 导入 / R43 二维码形成生态闭环，亦为迁移就绪）
- 单测 +5：TemplateFileNaming（保留/替换/截断/空回退/扩展名）
- 测试基线：**53 套件 336 用例** × debug/release


### R46 v2.3 里程碑收尾
- 版本 bump **2.3.0 / versionCode 9**（build.gradle.kts、设置页关于、README、release-checklist、AGENTS.md 同步）
- v2.3 里程碑交付（R42–R45）：图片分享卡片 / 模板二维码(ZXing) / 数据导出增强 / 模板导出 .md
  （多设备迁移为决策点，以模板 .md 导出替代）
- 测试基线：**53 套件 336 用例** × debug/release 全绿；lint + assembleDebug + assembleRelease 通过
- 下一里程碑：v3.0 智能与云（R47 起）


## v3.0 里程碑新增（2026-08-15）

### R47 本地训练建议引擎（替代云同步/AI 决策项）
- `TrainingInsights`（纯逻辑规则引擎）：根据今日任务/完成率/上周对比/连续打卡/历史纪录
  生成个性化建议（今日提醒、提升表扬、下降预警、连续里程碑、完美周进阶、纪录冲刺），
  按优先级排序取前 3
- `HomeViewModel`：计算建议（含连续打卡与上周完成率，复用 StatsCalculator）
- UI：首页新增“💡 训练建议”卡片
- 单测 +6：TrainingInsights（今日提醒/提升/下降/里程碑/进阶/排序截断）
- 测试基线：**54 套件 342 用例** × debug/release


### R48 健康聚合
- `HealthAggregator`（纯逻辑）：聚合体重/体脂记录——变化量（最新 vs 最早）、趋势与
  健康摘要（含训练完成率点评）
- `StatisticsViewModel`：注入 BodyMetricRepository，计算健康聚合（数据信号重载）
- UI：统计页回顾卡片内新增“🩺 健康概览”摘要
- 单测 +4：HealthAggregator（空数据/体重变化/体脂变化/增长正号）
- 测试基线：**55 套件 346 用例** × debug/release


### R49 更新日志
- `Changelog`（纯逻辑）：8 个大版本条目（版本号/标题/功能要点），entryFor 查找
- UI：设置页关于区新增“📜 更新日志”按钮 → 对话框展示全部版本历史
- 单测 +4：Changelog（版本覆盖/内容非空/查找/未知）
- 测试基线：**56 套件 350 用例** × debug/release


### R50 v3.0 最终里程碑收尾（路线图完成）
- 版本 bump **3.0.0 / versionCode 10**（build.gradle.kts、设置页关于、README、release-checklist、AGENTS.md 同步）
- v3.0 里程碑交付（R47–R49）：本地训练建议引擎 / 健康聚合 / 更新日志
  （云同步/AI/Health Connect/多设备迁移/Play 上架等决策点均以等价本地功能替代）
- **10 个版本里程碑全部完成**（v1.1 → v3.0，R1–R50）
- 测试基线：**56 套件 350 用例** × debug/release 全绿（远超 30+/300+ 目标）；
  lint + assembleDebug + assembleRelease 通过

## v1.1 里程碑新增（2026-08-15）

- **备份安全加固**：`BackupServiceTest` 端到端事务测试（Robolectric + Room in-memory，5 用例）——
  校验失败不写库、apply 失败整体回滚、成功替换 5 类数据、空备份清库、恢复快照内容验证
- **生产签名可选注入**：`app/build.gradle.kts` 读取 `RELEASE_KEYSTORE_*` 环境变量（全满足才用生产签名，
  否则回退 debug 密钥）；CI 支持 `ANDROID_KEYSTORE_BASE64` secrets 自动注入（未配置则跳过）；
  密钥永不入库；README/release-checklist 已文档化
- **导入后强制刷新**：新增全局 `DataGenerationSignal`（单例计数器），备份导入成功后广播；
  Home 用 `flatMapLatest` 重订阅 Room 链强制重读，Statistics 改为信号驱动逐次重载
- **统计图表升级 Vico 1.15.0**：完成率折线图 + 项目进步柱状图（新 Chart API）；
  `ChartDataMapper` 纯逻辑映射（索引→X、完成率钳制、百分比格式化）；
  旧 Canvas 手绘实现保留在 git 历史（回退方案）
- **CSV 周报导出**：`CsvReportGenerator`（RFC 4180 转义、休息日跳过、CHECKBOX/NUMBER 明细）；
  设置页"导出周报"按钮（SAF CreateDocument）
- 版本 **1.1.0 / versionCode 3**；单测 14 套件 99 用例 × debug/release 全绿

## 已实现功能（v1.0.1 及以前）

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
