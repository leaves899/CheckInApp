package com.checkin.app.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.checkin.app.data.model.TaskCategory

/**
 * Markdown解析器单元测试
 * 测试解析Markdown表格为任务列表
 */
class MarkdownParserTest {

    private lateinit var parser: MarkdownParser

    @Before
    fun setUp() {
        parser = MarkdownParser()
    }

    // ==================== 基础解析测试 ====================

    @Test
    fun `parse should extract tasks from markdown table`() {
        // Given
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 周一 | 深蹲 | □ | |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        assertNotNull(result)
        assertEquals(1, result.size)
        assertNotNull(result[1])
        assertEquals(1, result[1]?.size)
        assertEquals("深蹲", result[1]?.first()?.taskName)
    }

    @Test
    fun `parse should handle empty markdown`() {
        // Given
        val markdown = ""

        // When
        val result = parser.parse(markdown)

        // Then
        assertNotNull(result)
        assertEquals(0, result.size)
    }

    @Test
    fun `parse should handle blank markdown`() {
        // Given
        val markdown = "   \n   \n   "

        // When
        val result = parser.parse(markdown)

        // Then
        assertNotNull(result)
        assertEquals(0, result.size)
    }

    // ==================== 两层结构解析测试 ====================

    @Test
    fun `parse should extract detailed tasks from action tables`() {
        // Given - 包含周打卡总表和详细动作的完整模板
        val markdown = """
            # 薄肌身材训练计划

            | 星期 | 训练内容 | 完成 ✅ | 备注 |
            |------|----------|--------|------|
            | 周一 | 薄肌全身力量A + 腹肌8分钟 | □ | 每组次数≥20 |
            | 周二 | 慢跑35分钟 | □ | 距离____km |

            ### 🔵 薄肌全身力量A（周一/周六）

            | 动作 | 第1轮 | 第2轮 | 第3轮 | 技巧提示 |
            |------|-------|-------|-------|----------|
            | 1. 深蹲（快速） | □ | □ | □ | 蹲起时加速 |
            | 2. 俯卧撑（全程控制） | 完成___个 | 完成___个 | 完成___个 | 下落慢2秒 |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then - 周一应该有详细动作
        assertNotNull(result[1])
        assertEquals(2, result[1]?.size)
        assertEquals("深蹲（快速）", result[1]?.get(0)?.taskName)
        assertEquals("俯卧撑（全程控制）", result[1]?.get(1)?.taskName)
    }

    @Test
    fun `parse should use summary as fallback when no detailed section`() {
        // Given - 只有周打卡总表，没有详细动作
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注 |
            |------|----------|--------|------|
            | 周日 | 主动拉伸 / 散步 | □ | 放松 |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then - 应该从标题中拆分任务
        assertNotNull(result[7])
        assertTrue(result[7]!!.size >= 1)
    }

    @Test
    fun `parse should match section keywords to correct days`() {
        // Given
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注 |
            |------|----------|--------|------|
            | 周一 | 力量A | □ | |
            | 周三 | 力量B | □ | |
            | 周四 | 腹肌训练 | □ | |

            ### 🔵 力量A

            | 动作 | 完成 |
            |------|------|
            | 深蹲 | □ |

            ### 🔵 力量B

            | 动作 | 完成 |
            |------|------|
            | 弓箭步 | □ |

            ### 🟢 腹肌训练

            | 动作 | 完成 |
            |------|------|
            | 卷腹 | □ |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then - 每个部分应该匹配到正确的星期
        assertNotNull(result[1]) // 力量A → 周一
        assertNotNull(result[3]) // 力量B → 周三
        assertNotNull(result[4]) // 腹肌 → 周四
    }

    // ==================== 任务类型解析测试 ====================

    @Test
    fun `parse should identify checkbox task type`() {
        // Given
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 周一 | 深蹲 | □ | |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        val task = result[1]?.first()
        assertNotNull(task)
        assertEquals("CHECKBOX", task?.taskType)
    }

    @Test
    fun `parse keeps checkbox type when completion column is checkbox with number note`() {
        // Given - 完成列是勾选框，备注列带数值提示 → 仍为勾选任务
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 周一 | 俯卧撑 | □ | 最多___个 |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        val task = result[1]?.first()
        assertNotNull(task)
        assertEquals("CHECKBOX", task?.taskType)
        assertEquals("个", task?.unit)
    }

    // ==================== 星期解析测试 ====================

    @Test
    fun `parse should identify multiple days`() {
        // Given
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 周一 | 全身力量A | □ | |
            | 周二 | 跑步 | □ | 距离___km |
            | 周三 | 休息 | □ | |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        assertEquals(3, result.size)
        assertNotNull(result[1])
        assertNotNull(result[2])
        assertNotNull(result[3])
    }

    @Test
    fun `parse should parse all days of week`() {
        // Given
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 周一 | 任务1 | □ | |
            | 周二 | 任务2 | □ | |
            | 周三 | 任务3 | □ | |
            | 周四 | 任务4 | □ | |
            | 周五 | 任务5 | □ | |
            | 周六 | 任务6 | □ | |
            | 周日 | 任务7 | □ | |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        assertEquals(7, result.size)
        assertEquals("任务1", result[1]?.first()?.taskName)
        assertEquals("任务2", result[2]?.first()?.taskName)
        assertEquals("任务3", result[3]?.first()?.taskName)
        assertEquals("任务4", result[4]?.first()?.taskName)
        assertEquals("任务5", result[5]?.first()?.taskName)
        assertEquals("任务6", result[6]?.first()?.taskName)
        assertEquals("任务7", result[7]?.first()?.taskName)
    }

    @Test
    fun `parse should set correct day of week`() {
        // Given
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 周五 | 卧推 | □ | |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        val task = result[5]?.first()
        assertNotNull(task)
        assertEquals(5, task?.dayOfWeek)
    }

    @Test
    fun `parse should set template id to zero`() {
        // Given
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 周一 | 深蹲 | □ | |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        val task = result[1]?.first()
        assertNotNull(task)
        assertEquals(0L, task?.templateId)
    }

    // ==================== 单位解析测试 ====================

    @Test
    fun `parse keeps checkbox type when completion column is checkbox with km note`() {
        // Given - 完成列是勾选框，备注列带距离提示 → 仍为勾选任务
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 周二 | 跑步 | □ | 距离___km |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        val task = result[2]?.first()
        assertNotNull(task)
        assertEquals("CHECKBOX", task?.taskType)
        assertEquals("km", task?.unit)
    }

    @Test
    fun `parse should identify seconds unit as timer`() {
        // Given
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 周三 | 平板支撑 | ___秒 | 目标：60 |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        val task = result[3]?.first()
        assertNotNull(task)
        assertEquals("TIMER", task?.taskType)
        assertEquals("秒", task?.unit)
        assertEquals(60, task?.targetValue)
    }

    @Test
    fun `parse should identify minutes unit as timer`() {
        // Given
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 周四 | 跑步 | ___分钟 | 目标：30 |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        val task = result[4]?.first()
        assertNotNull(task)
        assertEquals("TIMER", task?.taskType)
        assertEquals("分钟", task?.unit)
        assertEquals(30, task?.targetValue)
    }

    @Test
    fun `parse keeps checkbox when completion column is checkbox with time note`() {
        // Given - 完成列是勾选框，备注列带时间单位 → 仍为勾选任务
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 周三 | 平板支撑 | □ | 坚持___秒 |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        val task = result[3]?.first()
        assertNotNull(task)
        assertEquals("CHECKBOX", task?.taskType)
        assertEquals("秒", task?.unit)
    }

    @Test
    fun `parse identifies timer for hours min and hour units`() {
        // Given - 各时间单位均解析为 TIMER
        val markdown = """
            | 星期 | 训练内容 | 完成 | 备注 |
            |------|----------|------|------|
            | 周一 | 拉伸 | ___小时 | 目标：1 |
            | 周二 | 慢跑 | ___min | 目标：30 |
            | 周三 | 骑行 | ___hour | 目标：1 |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        assertEquals("TIMER", result[1]!!.first().taskType)
        assertEquals("小时", result[1]!!.first().unit)
        assertEquals("TIMER", result[2]!!.first().taskType)
        assertEquals("min", result[2]!!.first().unit)
        assertEquals("TIMER", result[3]!!.first().taskType)
        assertEquals("hour", result[3]!!.first().unit)
    }

    @Test
    fun `parse identifies custom units as number`() {
        // Given - 自定义非时间单位仍是 NUMBER 数值任务
        val markdown = """
            | 星期 | 训练内容 | 完成 | 备注 |
            |------|----------|------|------|
            | 周一 | 深蹲 | ___组 | 目标：5 |
            | 周二 | 跳绳 | ___圈 | 目标：100 |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        assertEquals("NUMBER", result[1]!!.first().taskType)
        assertEquals("组", result[1]!!.first().unit)
        assertEquals("NUMBER", result[2]!!.first().taskType)
        assertEquals("圈", result[2]!!.first().unit)
    }

    @Test
    fun `parse should extract explicit category and target`() {
        val markdown = """
            | 星期 | 训练内容 | 完成 | 备注/成绩 |
            |------|----------|------|-----------|
            | 周一 | [力量] 俯卧撑 | ___个 | 目标：20 |
            | 周二 | [跑步] 跑步 | ___km | 目标: 5 |
        """.trimIndent()

        val result = parser.parse(markdown)

        val strength = result[1]!!.first()
        val running = result[2]!!.first()
        assertEquals("俯卧撑", strength.taskName)
        assertEquals(TaskCategory.STRENGTH, strength.category)
        assertEquals(20, strength.targetValue)
        assertEquals(TaskCategory.RUNNING, running.category)
        assertEquals(5, running.targetValue)
    }

    @Test
    fun `parse should keep legacy tasks compatible`() {
        val markdown = """
            | 星期 | 训练内容 | 完成 | 备注/成绩 |
            |------|----------|------|-----------|
            | 周一 | 俯卧撑 | ___个 | |
        """.trimIndent()

        val task = parser.parse(markdown)[1]!!.first()

        assertEquals(TaskCategory.OTHER, task.category)
        assertEquals("个", task.unit)
        assertEquals(null, task.targetValue)
    }

    // ==================== 边界情况测试 ====================

    @Test
    fun `parse should handle task without note column`() {
        // Given
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ |
            |------|----------|--------|
            | 周一 | 深蹲 | □ |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        val task = result[1]?.first()
        assertNotNull(task)
        assertEquals("深蹲", task?.taskName)
        assertEquals("CHECKBOX", task?.taskType)
        assertNull(task?.unit)
        assertNull(task?.description)
    }

    @Test
    fun `parse should handle markdown with extra whitespace`() {
        // Given
        val markdown = """
            |  星期  |  训练内容  |  完成 ✅  |  备注/成绩  |
            |--------|------------|----------|--------------|
            |  周一  |  深蹲  |  □  |  |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        assertNotNull(result[1])
        assertEquals("深蹲", result[1]?.first()?.taskName)
    }

    @Test
    fun `parse should ignore invalid day text`() {
        // Given
        val markdown = """
            | 星期 | 训练内容 | 完成 ✅ | 备注/成绩 |
            |------|----------|--------|------------|
            | 无效 | 深蹲 | □ | |
            | 周一 | 卧推 | □ | |
        """.trimIndent()

        // When
        val result = parser.parse(markdown)

        // Then
        assertEquals(1, result.size)
        assertNotNull(result[1])
        assertEquals("卧推", result[1]?.first()?.taskName)
    }

    // ==================== 标题提取测试 ====================

    @Test
    fun `extractTitle should extract title from markdown`() {
        // Given
        val markdown = """
            # 薄肌身材训练计划

            > 目标：低体脂
        """.trimIndent()

        // When
        val title = parser.extractTitle(markdown)

        // Then
        assertNotNull(title)
        assertTrue(title!!.contains("薄肌身材"))
    }

    @Test
    fun `extractDescription should extract description`() {
        // Given
        val markdown = """
            # 薄肌身材训练计划

            > 目标：低体脂、紧实线条

            | 星期 | 训练内容 |
        """.trimIndent()

        // When
        val description = parser.extractDescription(markdown)

        // Then
        assertNotNull(description)
        assertTrue(description!!.contains("目标"))
    }

    // ==================== v1.0.1 edge cases ====================

    @Test
    fun `parse empty table header only returns empty map`() {
        val markdown = """
            | 星期 | 训练内容 | 完成 |
            |------|----------|------|
        """.trimIndent()
        val result = parser.parse(markdown)
        assertTrue(result.isEmpty())
    }

    @Test
    fun `parse invalid weekday is skipped without dropping valid rows`() {
        val markdown = """
            | 星期 | 训练内容 | 完成 |
            |------|----------|------|
            | 周八 | 无效 | □ |
            | 周一 | 深蹲 | □ |
        """.trimIndent()
        val result = parser.parse(markdown)
        assertEquals(1, result.size)
        assertEquals("深蹲", result[1]!!.first().taskName)
    }

    @Test
    fun `parse allows duplicate task names on same day`() {
        val markdown = """
            | 星期 | 训练内容 | 完成 |
            |------|----------|------|
            | 周一 | 深蹲 | □ |
            | 周一 | 深蹲 | □ |
        """.trimIndent()
        val result = parser.parse(markdown)
        assertEquals(2, result[1]!!.size)
    }

    @Test
    fun `parse numeric units 个 km 秒 分钟`() {
        val markdown = """
            | 星期 | 训练内容 | 完成 | 备注 |
            |------|----------|------|------|
            | 周一 | 俯卧撑 | ___个 | 目标：20 |
            | 周二 | 跑步 | ___km | 目标：5 |
            | 周三 | 平板 | ___秒 | 目标：60 |
            | 周四 | 慢跑 | ___分钟 | 目标：30 |
        """.trimIndent()
        val result = parser.parse(markdown)
        assertEquals("个", result[1]!!.first().unit)
        assertEquals("km", result[2]!!.first().unit)
        assertEquals("秒", result[3]!!.first().unit)
        assertEquals("分钟", result[4]!!.first().unit)
        assertEquals(20, result[1]!!.first().targetValue)
        assertNull(result[1]!!.first().targetValue?.takeIf { it <= 0 })
    }

    @Test
    fun `parse number without target keeps null target`() {
        val markdown = """
            | 星期 | 训练内容 | 完成 | 备注 |
            |------|----------|------|------|
            | 周一 | 俯卧撑 | ___个 | |
        """.trimIndent()
        val task = parser.parse(markdown)[1]!!.first()
        assertEquals("NUMBER", task.taskType)
        assertNull(task.targetValue)
    }

    @Test
    fun `parse multi layer plan prefers detailed section tasks`() {
        val markdown = """
            | 星期 | 训练内容 | 完成 |
            |------|----------|------|
            | 周一 | 力量A | □ |

            ### 力量A

            | 动作 | 完成 |
            |------|------|
            | 深蹲 | □ |
            | 硬拉 | □ |
        """.trimIndent()
        val monday = parser.parse(markdown)[1]!!
        assertEquals(2, monday.size)
        assertEquals("深蹲", monday[0].taskName)
        assertEquals("硬拉", monday[1].taskName)
    }
}
