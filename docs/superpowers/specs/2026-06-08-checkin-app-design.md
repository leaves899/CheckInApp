# 安卓打卡App设计规范

## 1. 项目概述

### 1.1 项目名称
CheckInApp（打卡助手）

### 1.2 核心功能
- 预置训练计划模板（减脂增肌跑步版等）
- 自定义Markdown计划输入
- 卡片式每日打卡界面
- 数字输入记录（俯卧撑个数、距离等）
- 定时提醒打卡
- 周/月统计图表
- 纯本地数据存储

### 1.3 技术栈
- **语言**：Kotlin
- **UI框架**：Jetpack Compose + Material Design 3
- **数据库**：Room
- **架构**：MVVM + Clean Architecture
- **依赖注入**：Hilt
- **图表**：Vico库
- **提醒**：Android AlarmManager + NotificationManager

---

## 2. 数据模型

### 2.1 实体定义

```kotlin
// 计划模板
@Entity(tableName = "plan_templates")
data class PlanTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                    // "减脂增肌跑步版"
    val description: String,             // 模板描述
    val markdownContent: String,         // 完整Markdown内容
    val createdAt: Long,                 // 创建时间戳
    val isActive: Boolean = true         // 是否启用
)

// 每日任务
@Entity(
    tableName = "daily_tasks",
    foreignKeys = [ForeignKey(
        entity = PlanTemplate::class,
        parentColumns = ["id"],
        childColumns = ["templateId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class DailyTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    val dayOfWeek: Int,                  // 1-7（周一到周日）
    val taskName: String,                // "俯卧撑"
    val taskType: String,                // CHECKBOX / NUMBER / TIMER
    val unit: String?,                   // "个"、"km"、"秒"
    val targetValue: Int?,               // 目标值
    val sortOrder: Int,                  // 排序顺序
    val description: String?             // 动作说明
)

// 打卡记录
@Entity(
    tableName = "check_in_records",
    foreignKeys = [ForeignKey(
        entity = DailyTask::class,
        parentColumns = ["id"],
        childColumns = ["taskId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class CheckInRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val date: String,                    // "2026-06-08"
    val value: Int?,                     // 填写的数字
    val note: String?,                   // 备注
    val completedAt: Long,               // 完成时间戳
    val isCompleted: Boolean = false
)

// 每周总结
@Entity(tableName = "weekly_summaries")
data class WeeklySummary(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weekNumber: Int,                 // 第几周
    val year: Int,                       // 年份
    val waistCm: Float?,                 // 腰围
    val weightKg: Float?,                // 体重
    val bestPushUp: Int?,                // 俯卧撑最佳成绩
    val bestPlank: Int?,                 // 平板支撑最长时间
    val totalRunKm: Float?,              // 跑步累计距离
    val completionRate: Float,           // 完成率
    val note: String?                    // 改进点
)

// 提醒设置
@Entity(tableName = "reminder_settings")
data class ReminderSetting(
    @PrimaryKey val id: Long = 1,
    val morningTime: String,             // "08:00"
    val eveningTime: String,             // "21:00"
    val isEnabled: Boolean = true
)
```

### 2.2 数据库配置

```kotlin
@Database(
    entities = [
        PlanTemplate::class,
        DailyTask::class,
        CheckInRecord::class,
        WeeklySummary::class,
        ReminderSetting::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun planTemplateDao(): PlanTemplateDao
    abstract fun dailyTaskDao(): DailyTaskDao
    abstract fun checkInRecordDao(): CheckInRecordDao
    abstract fun weeklySummaryDao(): WeeklySummaryDao
    abstract fun reminderSettingDao(): ReminderSettingDao
}
```

---

## 3. Markdown解析器规范

### 3.1 解析规则

解析器需要识别以下Markdown结构：

```markdown
## 📅 周打卡总表（第____周）

| 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
|------|----------|--------|------------|
| 周一 | 全身力量A + 5分钟腹肌 | □ | 俯卧撑最多___个 |
```

### 3.2 解析逻辑

```kotlin
class MarkdownParser {
    // 解析步骤：
    // 1. 提取表格行（| 分隔）
    // 2. 识别星期字段（周一~周日）
    // 3. 提取任务名称
    // 4. 识别任务类型：
    //    - □ → CHECKBOX
    //    - ___个 → NUMBER（单位：个）
    //    - ___km → NUMBER（单位：km）
    //    - ___秒 → NUMBER（单位：秒）
    // 5. 生成DailyTask对象列表
}
```

### 3.3 任务类型映射

| 原始文本 | 任务类型 | 单位 | 说明 |
|----------|----------|------|------|
| □ | CHECKBOX | null | 纯勾选 |
| 完成___个 | NUMBER | 个 | 数字输入 |
| 距离____km | NUMBER | km | 距离 |
| ___秒 | NUMBER | 秒 | 时间 |
| ____ | TEXT | null | 文本备注 |

---

## 4. UI设计规范（小米运动健康风格）

### 4.1 设计风格概述

对标小米运动健康App，核心设计语言：
- **深色渐变背景**：主背景为深蓝黑渐变，营造沉浸感
- **圆环进度指示器**：类似Apple Watch的活动圆环，展示每日完成度
- **大字体数据展示**：关键数字用超大字号突出显示
- **圆角渐变卡片**：半透明毛玻璃效果，带圆角和微渐变
- **底部导航栏**：4个Tab（今日、统计、模板、设置），图标+文字
- **流畅动画**：卡片滑动、圆环动画、数字滚动

### 4.2 主题配色

```kotlin
// 小米运动健康风格 - 深色主题（默认）
object AppColors {
    // 主背景渐变
    val BackgroundStart = Color(0xFF0D1117)
    val BackgroundEnd = Color(0xFF161B22)
    
    // 卡片背景（半透明毛玻璃）
    val CardBackground = Color(0x1AFFFFFF)  // 10%白色透明
    val CardBorder = Color(0x33FFFFFF)      // 20%白色透明
    
    // 圆环颜色
    val RingPrimary = Color(0xFF00D4AA)     // 青绿色 - 力量训练
    val RingSecondary = Color(0xFF5B8DEF)   // 蓝色 - 跑步
    val RingTertiary = Color(0xFFFF6B6B)    // 红色 - 腹肌
    val RingBackground = Color(0x1AFFFFFF)  // 圆环底色
    
    // 文字颜色
    val TextPrimary = Color(0xFFFFFFFF)     // 纯白
    val TextSecondary = Color(0xFF8B949E)   // 灰色
    val TextAccent = Color(0xFF00D4AA)      // 青绿强调色
    
    // 状态颜色
    val Success = Color(0xFF00D4AA)
    val Warning = Color(0xFFFFB347)
    val Error = Color(0xFFFF6B6B)
    
    // 渐变色（用于卡片装饰）
    val GradientGreen = listOf(Color(0xFF00D4AA), Color(0xFF00B894))
    val GradientBlue = listOf(Color(0xFF5B8DEF), Color(0xFF3B6FD4))
    val GradientRed = listOf(Color(0xFFFF6B6B), Color(0xFFEE5A5A))
    val GradientOrange = listOf(Color(0xFFFFB347), Color(0xFFFF9A3C))
}

// 浅色主题（可选，V1.2实现）
val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00B894),
    background = Color(0xFFF8F9FA),
    surface = Color(0xFFFFFFFF)
)
```

### 4.3 页面结构

```
App
├── 底部导航栏（4个Tab）
│   ├── 🏠 今日（主页）
│   │   ├── 顶部：日期 + 问候语
│   │   ├── 核心：3个活动圆环（力量/跑步/腹肌）
│   │   ├── 中部：今日任务卡片列表（可滑动）
│   │   └── 底部：每日额外任务（真空腹）
│   ├── 📊 统计
│   │   ├── 周/月切换
│   │   ├── 完成率折线图
│   │   ├── 各项目进步柱状图
│   │   └── 连续打卡天数
│   ├── 📋 模板
│   │   ├── 预置模板列表
│   │   └── 自定义模板
│   └── ⚙️ 设置
│       ├── 提醒时间设置
│       ├── 主题切换
│       └── 数据备份
└── 详情页（模态弹出）
    ├── 任务详情（数字输入）
    └── 周总结填写
```

### 4.4 核心UI组件

#### 4.4.1 活动圆环组件

```kotlin
/**
 * 活动圆环 - 展示每日任务完成进度
 * 类似小米运动健康的三环设计
 */
@Composable
fun ActivityRings(
    strengthProgress: Float,    // 0.0~1.0
    runProgress: Float,
    absProgress: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(200.dp),
        contentAlignment = Alignment.Center
    ) {
        // 外环 - 力量训练（青绿色）
        CircularProgressIndicator(
            progress = strengthProgress,
            modifier = Modifier.size(180.dp),
            strokeWidth = 12.dp,
            color = AppColors.RingPrimary,
            trackColor = AppColors.RingBackground
        )
        
        // 中环 - 跑步（蓝色）
        CircularProgressIndicator(
            progress = runProgress,
            modifier = Modifier.size(140.dp),
            strokeWidth = 12.dp,
            color = AppColors.RingSecondary,
            trackColor = AppColors.RingBackground
        )
        
        // 内环 - 腹肌（红色）
        CircularProgressIndicator(
            progress = absProgress,
            modifier = Modifier.size(100.dp),
            strokeWidth = 12.dp,
            color = AppColors.RingTertiary,
            trackColor = AppColors.RingBackground
        )
        
        // 中心数字 - 今日完成任务数
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(strengthProgress * 100).toInt()}%",
                style = MaterialTheme.typography.headlineLarge,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "今日完成",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextSecondary
            )
        }
    }
}
```

#### 4.4.2 任务卡片组件

```kotlin
/**
 * 任务卡片 - 毛玻璃效果，带左侧彩色条纹
 */
@Composable
fun TaskCard(
    task: DailyTask,
    record: CheckInRecord?,
    accentColor: Color,
    onCheckIn: (Int?) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.CardBackground
        ),
        border = BorderStroke(1.dp, AppColors.CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧彩色条纹
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp)
                    .background(
                        accentColor,
                        RoundedCornerShape(2.dp)
                    )
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // 任务信息
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.taskName,
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                task.description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary
                    )
                }
            }
            
            // 右侧操作区
            when (task.taskType) {
                "CHECKBOX" -> {
                    Checkbox(
                        checked = record?.isCompleted ?: false,
                        onCheckedChange = { onCheckIn(null) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = accentColor,
                            uncheckedColor = AppColors.TextSecondary
                        )
                    )
                }
                "NUMBER" -> {
                    NumberInputChip(
                        value = record?.value,
                        unit = task.unit,
                        accentColor = accentColor,
                        onValueChange = { onCheckIn(it) }
                    )
                }
            }
        }
    }
}
```

#### 4.4.3 数字输入弹窗

```kotlin
/**
 * 数字输入 - 点击弹出底部弹窗输入
 */
@Composable
fun NumberInputChip(
    value: Int?,
    unit: String?,
    accentColor: Color,
    onValueChange: (Int) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    
    // 显示当前值或占位符
    Surface(
        onClick = { showDialog = true },
        shape = RoundedCornerShape(20.dp),
        color = if (value != null) accentColor.copy(alpha = 0.2f) 
                else AppColors.CardBackground,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
    ) {
        Text(
            text = if (value != null) "$value${unit ?: ""}" else "记录",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = if (value != null) accentColor else AppColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
    
    // 底部数字输入弹窗
    if (showDialog) {
        NumberInputDialog(
            currentValue = value,
            unit = unit,
            accentColor = accentColor,
            onConfirm = {
                onValueChange(it)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

/**
 * 底部数字输入弹窗
 */
@Composable
fun NumberInputDialog(
    currentValue: Int?,
    unit: String?,
    accentColor: Color,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(currentValue?.toString() ?: "") }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AppColors.BackgroundEnd
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 标题
            Text(
                text = "输入数值",
                style = MaterialTheme.typography.titleLarge,
                color = AppColors.TextPrimary
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // 数字输入框
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter { c -> c.isDigit() } },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    textAlign = TextAlign.Center
                ),
                suffix = { unit?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    cursorColor = accentColor
                ),
                shape = RoundedCornerShape(16.dp)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // 确认按钮
            Button(
                onClick = { text.toIntOrNull()?.let { onConfirm(it) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "确认",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
```

#### 4.4.4 顶部日期栏

```kotlin
/**
 * 顶部日期栏 - 显示日期、问候语、今日概览
 */
@Composable
fun TopDateBar(
    date: LocalDate,
    greeting: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // 日期
        Text(
            text = date.format(DateTimeFormatter.ofPattern("M月d日 EEEE")),
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.TextSecondary
        )
        
        Spacer(modifier = Modifier.height(4.dp))
        
        // 问候语
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineMedium,
            color = AppColors.TextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}
```

#### 4.4.5 底部导航栏

```kotlin
/**
 * 底部导航栏
 */
@Composable
fun BottomNavBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    NavigationBar(
        containerColor = AppColors.BackgroundEnd,
        tonalElevation = 0.dp
    ) {
        NavigationBarItem(
            icon = { Icon(Icons.Default.Home, contentDescription = null) },
            label = { Text("今日") },
            selected = currentRoute == "home",
            onClick = { onNavigate("home") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AppColors.RingPrimary,
                selectedTextColor = AppColors.RingPrimary,
                unselectedIconColor = AppColors.TextSecondary,
                unselectedTextColor = AppColors.TextSecondary,
                indicatorColor = AppColors.RingPrimary.copy(alpha = 0.1f)
            )
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
            label = { Text("统计") },
            selected = currentRoute == "stats",
            onClick = { onNavigate("stats") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AppColors.RingSecondary,
                selectedTextColor = AppColors.RingSecondary,
                unselectedIconColor = AppColors.TextSecondary,
                unselectedTextColor = AppColors.TextSecondary,
                indicatorColor = AppColors.RingSecondary.copy(alpha = 0.1f)
            )
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Description, contentDescription = null) },
            label = { Text("模板") },
            selected = currentRoute == "templates",
            onClick = { onNavigate("templates") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AppColors.RingTertiary,
                selectedTextColor = AppColors.RingTertiary,
                unselectedIconColor = AppColors.TextSecondary,
                unselectedTextColor = AppColors.TextSecondary,
                indicatorColor = AppColors.RingTertiary.copy(alpha = 0.1f)
            )
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text("设置") },
            selected = currentRoute == "settings",
            onClick = { onNavigate("settings") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AppColors.TextPrimary,
                selectedTextColor = AppColors.TextPrimary,
                unselectedIconColor = AppColors.TextSecondary,
                unselectedTextColor = AppColors.TextSecondary,
                indicatorColor = AppColors.TextPrimary.copy(alpha = 0.1f)
            )
        )
    }
}
```

### 4.5 页面布局示意

```
┌──────────────────────────────────┐
│  6月8日 星期日                    │
│  早上好，今天是训练日 💪          │
├──────────────────────────────────┤
│                                  │
│        ┌───────────────┐         │
│       ╱  ╲   ╱  ╲   ╱  ╲        │
│      │ 力 │ │ 跑 │ │ 腹 │       │
│      │ 量 │ │ 步 │ │ 肌 │       │
│       ╲  ╱   ╲  ╱   ╲  ╱        │
│        └───────────────┘         │
│           75% 今日完成            │
│                                  │
│  ┌────────────────────────────┐  │
│  │ ▌ 深蹲                    ☐ │  │
│  │   大腿平行地面              │  │
│  └────────────────────────────┘  │
│  ┌────────────────────────────┐  │
│  │ ▌ 俯卧撑              [8个] │  │
│  │   标准+跪姿总次数           │  │
│  └────────────────────────────┘  │
│  ┌────────────────────────────┐  │
│  │ ▌ 反向收腹                ☐ │  │
│  │   仰卧抬腿慢下              │  │
│  └────────────────────────────┘  │
│                                  │
├──────────────────────────────────┤
│  🏠今日  📊统计  📋模板  ⚙️设置  │
└──────────────────────────────────┘
```

### 4.6 动画规范

```kotlin
// 圆环进度动画 - 1秒缓入缓出
val ringAnimationSpec = tween<Float>(
    durationMillis = 1000,
    easing = FastOutSlowInEasing
)

// 卡片滑动动画 - 300ms
val cardSwipeSpec = tween<Offset>(
    durationMillis = 300,
    easing = FastOutSlowInEasing
)

// 数字滚动动画 - 500ms
val numberCountSpec = tween<Int>(
    durationMillis = 500,
    easing = LinearEasing
)
```

---

## 5. 提醒功能规范

### 5.1 提醒触发条件

```kotlin
// 每日两次提醒：
// 1. 早上8:00 - 提醒今日任务
// 2. 晚上21:00 - 检查未完成任务

class ReminderScheduler(
    private val context: Context
) {
    fun scheduleDailyReminders() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // 早上提醒
        val morningIntent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("type", "morning")
        }
        val morningPending = PendingIntent.getBroadcast(
            context, 0, morningIntent, PendingIntent.FLAG_IMMUTABLE
        )
        
        // 设置每天8:00触发
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        
        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            morningPending
        )
        
        // 晚上提醒（类似逻辑，时间改为21:00）
    }
}
```

### 5.2 通知构建

```kotlin
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra("type")
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(
                when (type) {
                    "morning" -> "🌅 早安！今日训练计划"
                    "evening" -> "🌙 晚安！检查今日完成情况"
                    else -> "打卡提醒"
                }
            )
            .setContentText(getReminderText(type))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}
```

---

## 6. 统计图表规范

### 6.1 使用Vico库

```kotlin
// build.gradle
dependencies {
    implementation("com.patrykandpatrick.vico:compose:1.13.1")
}
```

### 6.2 图表类型

```kotlin
// 1. 周完成率折线图
@Composable
fun WeeklyCompletionChart(records: List<CheckInRecord>) {
    val chartModelProducer = ChartModelProducer()
    
    LaunchedEffect(records) {
        chartModelProducer.runTransaction {
            lineSeries {
                series(
                    x = records.map { it.date.toFloat() },
                    y = records.map { it.completionRate }
                )
            }
        }
    }
    
    Chart(
        chartModelProducer = chartModelProducer,
        startAxis = rememberStartAxis(),
        bottomAxis = rememberBottomAxis(),
        modifier = Modifier.fillMaxWidth()
    )
}

// 2. 俯卧撑进步柱状图
@Composable
fun PushUpProgressChart(records: List<CheckInRecord>) {
    // 每周最佳成绩的柱状图
}
```

---

## 7. 项目结构

```
checkInApp/
├── app/
│   ├── src/main/
│   │   ├── java/com/checkin/app/
│   │   │   ├── data/
│   │   │   │   ├── database/
│   │   │   │   │   ├── AppDatabase.kt
│   │   │   │   │   └── dao/
│   │   │   │   │       ├── PlanTemplateDao.kt
│   │   │   │   │       ├── DailyTaskDao.kt
│   │   │   │   │       ├── CheckInRecordDao.kt
│   │   │   │   │       ├── WeeklySummaryDao.kt
│   │   │   │   │       └── ReminderSettingDao.kt
│   │   │   │   ├── model/
│   │   │   │   │   ├── PlanTemplate.kt
│   │   │   │   │   ├── DailyTask.kt
│   │   │   │   │   ├── CheckInRecord.kt
│   │   │   │   │   ├── WeeklySummary.kt
│   │   │   │   │   └── ReminderSetting.kt
│   │   │   │   └── repository/
│   │   │   │       ├── TemplateRepository.kt
│   │   │   │       ├── TaskRepository.kt
│   │   │   │       └── RecordRepository.kt
│   │   │   ├── domain/
│   │   │   │   ├── parser/
│   │   │   │   │   └── MarkdownParser.kt
│   │   │   │   ├── usecase/
│   │   │   │   │   ├── GetTodayTasksUseCase.kt
│   │   │   │   │   ├── CheckInUseCase.kt
│   │   │   │   │   └── GetStatisticsUseCase.kt
│   │   │   │   └── reminder/
│   │   │   │       ├── ReminderScheduler.kt
│   │   │   │       └── ReminderReceiver.kt
│   │   │   ├── ui/
│   │   │   │   ├── screen/
│   │   │   │   │   ├── HomeScreen.kt
│   │   │   │   │   ├── StatisticsScreen.kt
│   │   │   │   │   ├── TemplateScreen.kt
│   │   │   │   │   └── SettingsScreen.kt
│   │   │   │   ├── component/
│   │   │   │   │   ├── TaskCard.kt
│   │   │   │   │   ├── NumberInputField.kt
│   │   │   │   │   ├── CheckboxWithLabel.kt
│   │   │   │   │   └── SwipeableCardPager.kt
│   │   │   │   ├── viewmodel/
│   │   │   │   │   ├── HomeViewModel.kt
│   │   │   │   │   ├── StatisticsViewModel.kt
│   │   │   │   │   └── TemplateViewModel.kt
│   │   │   │   └── theme/
│   │   │   │       ├── Color.kt
│   │   │   │       ├── Theme.kt
│   │   │   │       └── Type.kt
│   │   │   ├── di/
│   │   │   │   ├── AppModule.kt
│   │   │   │   └── DatabaseModule.kt
│   │   │   └── CheckInApp.kt
│   │   ├── res/
│   │   │   ├── drawable/
│   │   │   ├── values/
│   │   │   └── xml/
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── docs/
    └── superpowers/
        └── specs/
            └── 2026-06-08-checkin-app-design.md
```

---

## 8. 依赖配置

```kotlin
// app/build.gradle.kts
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.checkin.app"
    compileSdk = 34
    
    defaultConfig {
        applicationId = "com.checkin.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    
    buildFeatures {
        compose = true
    }
    
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
}

dependencies {
    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2024.02.00")
    implementation(composeBom)
    
    // Material Design 3
    implementation("androidx.compose.material3:material3")
    
    // Navigation
    implementation("androidx.navigation:navigation-compose:2.7.7")
    
    // Room Database
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    
    // Hilt DI
    implementation("com.google.dagger:hilt-android:2.50")
    ksp("com.google.dagger:hilt-compiler:2.50")
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")
    
    // Vico Charts
    implementation("com.patrykandpatrick.vico:compose:1.13.1")
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    
    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    
    // Accompanist (for pager)
    implementation("com.google.accompanist:accompanist-pager:0.32.0")
}
```

---

## 9. 预置模板

### 9.1 减脂增肌跑步版

模板内容直接使用用户提供的完整Markdown文档，存储在 `assets/templates/` 目录下。

### 9.2 模板加载逻辑

```kotlin
class TemplateLoader(private val context: Context) {
    fun loadDefaultTemplates(): List<PlanTemplate> {
        val templates = mutableListOf<PlanTemplate>()
        
        // 读取assets中的模板文件
        val fileList = context.assets.list("templates") ?: emptyArray()
        fileList.forEach { fileName ->
            val content = context.assets.open("templates/$fileName")
                .bufferedReader().readText()
            
            templates.add(
                PlanTemplate(
                    name = fileName.removeSuffix(".md"),
                    description = extractDescription(content),
                    markdownContent = content,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
        
        return templates
    }
}
```

---

## 10. Vibe Coding规范

### 10.1 代码生成原则

1. **单一职责**：每个文件只做一件事
2. **明确类型**：所有参数和返回值必须有明确类型
3. **注释清晰**：每个公开函数都有KDoc注释
4. **错误处理**：所有可能失败的操作都有try-catch

### 10.2 命名规范

| 类型 | 规范 | 示例 |
|------|------|------|
| 类名 | PascalCase | `DailyTask` |
| 函数名 | camelCase | `getTodayTasks()` |
| 常量 | SCREAMING_SNAKE_CASE | `CHANNEL_ID` |
| 包名 | 小写 | `com.checkin.app.data` |
| 资源名 | 小写下划线 | `ic_notification.xml` |

### 10.3 文件组织规范

1. **一个文件一个类**（或紧密相关的几个类）
2. **按功能分包**：data、domain、ui、di
3. **测试文件与源文件对应**：`src/test/` 和 `src/androidTest/`

### 10.4 注释规范

```kotlin
/**
 * Markdown解析器
 * 负责将用户输入的Markdown文本解析为任务列表
 */
class MarkdownParser {
    
    /**
     * 解析Markdown内容
     * @param markdown 原始Markdown文本
     * @return 解析后的任务列表，按星期分组
     * @throws ParseException 当Markdown格式不符合预期时抛出
     */
    fun parse(markdown: String): Map<Int, List<DailyTask>> {
        // 实现...
    }
}
```

---

## 11. 测试规范

### 11.1 单元测试

```kotlin
class MarkdownParserTest {
    @Test
    fun `parse should extract tasks from markdown table`() {
        val markdown = """
            | 周一 | 全身力量A | □ | 俯卧撑最多___个 |
        """.trimIndent()
        
        val result = parser.parse(markdown)
        
        assertThat(result[1]).isNotNull()
        assertThat(result[1]?.first()?.taskName).isEqualTo("全身力量A")
    }
}
```

### 11.2 UI测试

```kotlin
class TaskCardTest {
    @Test
    fun `task card should display task name`() {
        composeTestRule.setContent {
            TaskCard(
                task = testTask,
                record = null,
                onCheckIn = {}
            )
        }
        
        composeTestRule.onNodeWithText("俯卧撑").assertIsDisplayed()
    }
}
```

---

## 12. 版本规划

### V1.0（MVP）
- [x] 项目搭建
- [ ] Markdown解析器
- [ ] 基础打卡界面
- [ ] 数据库存储
- [ ] 简单统计

### V1.1
- [ ] 提醒功能
- [ ] 图表统计
- [ ] 多模板支持

### V1.2
- [ ] 数据导出/导入
- [ ] 主题切换（深色模式）
- [ ] 更多预置模板

---

## 文档信息

- **创建日期**：2026-06-08
- **版本**：1.0
- **状态**：设计完成，待开发
