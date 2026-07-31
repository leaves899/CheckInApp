# CheckInApp 实现计划

## 项目概述
- **项目名称**：CheckInApp（打卡助手）
- **技术栈**：Kotlin + Jetpack Compose + Room + Hilt + Vico
- **架构**：MVVM + Clean Architecture
- **目标**：纯本地数据存储的安卓打卡App

---

## 实现阶段

### 阶段1：项目基础搭建
**目标**：创建可运行的空项目框架
**验证**：项目能在模拟器上运行，显示空白页面

| 步骤 | 任务 | 验证标准 |
|------|------|----------|
| 1.1 | 创建Android项目，配置build.gradle.kts | 项目能编译通过 |
| 1.2 | 添加所有依赖（Compose、Room、Hilt、Vico等） | 依赖导入成功 |
| 1.3 | 创建包结构（data/domain/ui/di） | 目录结构正确 |
| 1.4 | 配置Hilt Application类 | @HiltAndroidApp注解生效 |
| 1.5 | 创建基础主题（Color.kt/Theme.kt/Type.kt） | 能应用深色主题 |

### 阶段2：数据层实现
**目标**：完成数据库和DAO层
**验证**：能执行CRUD操作

| 步骤 | 任务 | 验证标准 |
|------|------|----------|
| 2.1 | 创建5个实体类（PlanTemplate/DailyTask/CheckInRecord/WeeklySummary/ReminderSetting） | 编译通过 |
| 2.2 | 创建5个DAO接口 | 编译通过 |
| 2.3 | 创建AppDatabase类 | 数据库能创建 |
| 2.4 | 创建DatabaseModule（Hilt提供Database实例） | 依赖注入成功 |
| 2.5 | 创建Repository层（TemplateRepository/TaskRepository/RecordRepository） | 能调用DAO |

### 阶段3：Markdown解析器
**目标**：解析用户输入的Markdown表格为任务列表
**验证**：能正确解析设计文档中的表格格式

| 步骤 | 任务 | 验证标准 |
|------|------|----------|
| 3.1 | 创建MarkdownParser类框架 | 编译通过 |
| 3.2 | 实现表格行提取逻辑（`\|`分隔） | 能提取行内容 |
| 3.3 | 实现星期识别（周一~周日 → 1-7） | 正确映射 |
| 3.4 | 实现任务类型识别（□/___个/___km等） | 正确识别CHECKBOX/NUMBER |
| 3.5 | 编写单元测试 | 测试通过 |

### 阶段4：UI基础组件
**目标**：创建可复用的UI组件
**验证**：组件能在Preview中正确显示

| 步骤 | 任务 | 验证标准 |
|------|------|----------|
| 4.1 | 创建AppColors对象（深色主题配色） | 颜色正确 |
| 4.2 | 创建ActivityRings组件（三环进度） | 圆环能显示 |
| 4.3 | 创建TaskCard组件（毛玻璃卡片） | 卡片能显示 |
| 4.4 | 创建NumberInputChip组件（数字输入） | 点击弹出输入框 |
| 4.5 | 创建TopDateBar组件（日期问候） | 显示日期和问候语 |
| 4.6 | 创建BottomNavBar组件（底部导航） | 4个Tab能切换 |

### 阶段5：主页功能
**目标**：完成今日打卡页面
**验证**：能显示今日任务，点击能打卡

| 步骤 | 任务 | 验证标准 |
|------|------|----------|
| 5.1 | 创建HomeViewModel（获取今日任务） | ViewModel能加载数据 |
| 5.2 | 创建HomeScreen布局（日期+圆环+任务列表） | 页面能显示 |
| 5.3 | 实现打卡逻辑（勾选/输入数字） | 数据能保存到数据库 |
| 5.4 | 实现圆环进度计算 | 进度随打卡更新 |
| 5.5 | 添加动画（圆环动画、卡片滑动） | 动画流畅 |

### 阶段6：模板管理
**目标**：实现模板的增删改查
**验证**：能创建、编辑、删除模板

| 步骤 | 任务 | 验证标准 |
|------|------|----------|
| 6.1 | 创建TemplateViewModel | ViewModel能加载模板 |
| 6.2 | 创建TemplateScreen（模板列表+新建） | 能显示模板列表 |
| 6.3 | 实现模板编辑页面（Markdown输入） | 能输入Markdown |
| 6.4 | 实现模板解析和保存 | 保存后能解析出任务 |
| 6.5 | 添加预置模板（assets/templates/） | 首次启动有默认模板 |

### 阶段7：统计图表
**目标**：实现周/月统计图表
**验证**：图表能正确显示数据

| 步骤 | 任务 | 验证标准 |
|------|------|----------|
| 7.1 | 创建StatisticsViewModel（获取统计数据） | 能计算统计数据 |
| 7.2 | 创建StatisticsScreen（周/月切换） | 能切换时间范围 |
| 7.3 | 实现周完成率折线图（Vico） | 折线图能显示 |
| 7.4 | 实现进步柱状图（俯卧撑等） | 柱状图能显示 |
| 7.5 | 显示连续打卡天数 | 数字正确 |

### 阶段8：设置和提醒
**目标**：实现设置页面和定时提醒
**验证**：能设置提醒时间，收到通知

| 步骤 | 任务 | 验证标准 |
|------|------|----------|
| 8.1 | 创建SettingsScreen（提醒设置UI） | 能选择时间 |
| 8.2 | 创建ReminderScheduler（AlarmManager） | 定时器能触发 |
| 8.3 | 创建ReminderReceiver（BroadcastReceiver） | 能收到广播 |
| 8.4 | 创建通知渠道和通知构建 | 能显示通知 |
| 8.5 | 保存提醒设置到数据库 | 设置能持久化 |

### 阶段9：导航和整合
**目标**：整合所有页面，实现完整导航
**验证**：能在4个Tab间切换，数据一致

| 步骤 | 任务 | 验证标准 |
|------|------|----------|
| 9.1 | 创建NavGraph（导航路由） | 能导航到各页面 |
| 9.2 | 整合MainActivity（底部导航+页面切换） | Tab切换正常 |
| 9.3 | 添加周总结填写功能 | 能填写周总结 |
| 9.4 | 测试完整流程 | 从创建模板到打卡到统计 |

### 阶段10：测试和优化
**目标**：完善测试，优化性能
**验证**：测试通过，无崩溃

| 步骤 | 任务 | 验证标准 |
|------|------|----------|
| 10.1 | 编写单元测试（MarkdownParser等） | 测试通过 |
| 10.2 | 编写UI测试（TaskCard等） | 测试通过 |
| 10.3 | 性能优化（数据库查询、动画） | 无卡顿 |
| 10.4 | 修复Bug | 无崩溃 |

---

## 文件清单

### 数据层（data/）
```
data/
├── database/
│   ├── AppDatabase.kt
│   └── dao/
│       ├── PlanTemplateDao.kt
│       ├── DailyTaskDao.kt
│       ├── CheckInRecordDao.kt
│       ├── WeeklySummaryDao.kt
│       └── ReminderSettingDao.kt
├── model/
│   ├── PlanTemplate.kt
│   ├── DailyTask.kt
│   ├── CheckInRecord.kt
│   ├── WeeklySummary.kt
│   └── ReminderSetting.kt
└── repository/
    ├── TemplateRepository.kt
    ├── TaskRepository.kt
    └── RecordRepository.kt
```

### 领域层（domain/）
```
domain/
├── parser/
│   └── MarkdownParser.kt
├── usecase/
│   ├── GetTodayTasksUseCase.kt
│   ├── CheckInUseCase.kt
│   └── GetStatisticsUseCase.kt
└── reminder/
    ├── ReminderScheduler.kt
    └── ReminderReceiver.kt
```

### UI层（ui/）
```
ui/
├── screen/
│   ├── HomeScreen.kt
│   ├── StatisticsScreen.kt
│   ├── TemplateScreen.kt
│   └── SettingsScreen.kt
├── component/
│   ├── ActivityRings.kt
│   ├── TaskCard.kt
│   ├── NumberInputChip.kt
│   ├── TopDateBar.kt
│   └── BottomNavBar.kt
├── viewmodel/
│   ├── HomeViewModel.kt
│   ├── StatisticsViewModel.kt
│   └── TemplateViewModel.kt
└── theme/
    ├── Color.kt
    ├── Theme.kt
    └── Type.kt
```

### 依赖注入（di/）
```
di/
├── AppModule.kt
└── DatabaseModule.kt
```

---

## 开发顺序建议

1. **先跑通再完善**：先搭建空项目，确保能运行
2. **数据优先**：先实现数据库，再实现UI
3. **核心功能**：先实现打卡功能，再实现统计
4. **逐步添加**：提醒、动画等可后续添加

---

## 注意事项

1. **Vibe Coding规范**：
   - 单一职责：每个文件只做一件事
   - 明确类型：所有参数和返回值必须有明确类型
   - 注释清晰：每个公开函数都有KDoc注释
   - 错误处理：所有可能失败的操作都有try-catch

2. **命名规范**：
   - 类名：PascalCase（DailyTask）
   - 函数名：camelCase（getTodayTasks()）
   - 常量：SCREAMING_SNAKE_CASE（CHANNEL_ID）

3. **测试要求**：
   - 单元测试：MarkdownParser等核心逻辑
   - UI测试：TaskCard等组件
