package com.checkin.app.ui.viewmodel

import com.checkin.app.data.initializer.DefaultTemplateInitializer
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.prefs.RotationRepository
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.parser.MarkdownParser
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TemplateViewModelTest {

    private lateinit var viewModel: TemplateViewModel
    private lateinit var templateRepository: TemplateRepository
    private lateinit var markdownParser: MarkdownParser
    private lateinit var defaultTemplateInitializer: DefaultTemplateInitializer
    private lateinit var rotationRepository: RotationRepository

    private val testDispatcher = StandardTestDispatcher()
    private val realParser = MarkdownParser()

    private val validMarkdown = """
        | 星期 | 训练内容 | 完成 | 备注 |
        |------|----------|------|------|
        | 周一 | [力量] 深蹲 | □ | |
    """.trimIndent()

    private val sampleTemplate = PlanTemplate(
        id = 1L,
        name = "测试模板",
        description = "测试描述",
        markdownContent = validMarkdown,
        createdAt = 1L,
        isActive = true
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        templateRepository = mockk(relaxed = true)
        markdownParser = realParser
        defaultTemplateInitializer = mockk(relaxed = true)
        rotationRepository = mockk(relaxed = true)
        every { rotationRepository.config } returns flowOf("")
        viewModel = TemplateViewModel(templateRepository, markdownParser, defaultTemplateInitializer, rotationRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadTemplates_loadsOnce() = runTest {
        every { templateRepository.getAllTemplates() } returns flowOf(listOf(sampleTemplate))
        viewModel.loadTemplates()
        viewModel.loadTemplates()
        advanceUntilIdle()
        coVerify(exactly = 1) { templateRepository.getAllTemplates() }
        assertEquals(listOf(sampleTemplate), viewModel.templates.value)
    }

    @Test
    fun initNewTemplate_resetsDirtyAndCanSave() {
        viewModel.initNewTemplate()
        assertFalse(viewModel.isEditing.value)
        assertFalse(viewModel.isDirty.value)
        assertFalse(viewModel.canSave.value)
    }

    @Test
    fun editor_marksDirtyAndCanSaveWhenValid() = runTest {
        viewModel.initNewTemplate()
        viewModel.updateEditorName("计划")
        viewModel.updateEditorMarkdown(validMarkdown)
        // 脏标记即时更新；校验（canSave）在防抖窗口后生效
        assertTrue(viewModel.isDirty.value)
        advanceTimeBy(TemplateViewModel.EDITOR_DEBOUNCE_MILLIS)
        advanceUntilIdle()
        assertTrue(viewModel.canSave.value)
        assertTrue(viewModel.validationMessage.value.contains("可保存"))
    }

    @Test
    fun editor_blocksSaveWithoutTargetOnNumberTask() = runTest {
        viewModel.initNewTemplate()
        viewModel.updateEditorName("计划")
        viewModel.updateEditorMarkdown(
            """
            | 星期 | 训练内容 | 完成 | 备注 |
            |------|----------|------|------|
            | 周一 | 俯卧撑 | ___个 | |
            """.trimIndent()
        )
        advanceTimeBy(TemplateViewModel.EDITOR_DEBOUNCE_MILLIS)
        advanceUntilIdle()
        assertFalse(viewModel.canSave.value)
        assertTrue(viewModel.validationMessage.value.contains("目标"))
    }

    @Test
    fun isDirty_updatesImmediatelyWithoutDebounce() {
        viewModel.initNewTemplate()
        assertFalse(viewModel.isDirty.value)
        viewModel.updateEditorName("计划")
        // 不推进虚拟时间，脏标记也必须已更新（支撑返回确认对话框）
        assertTrue(viewModel.isDirty.value)
    }

    @Test
    fun rapidEdits_validateOnlyOnceAfterDebounceWindow() = runTest {
        viewModel.initNewTemplate()
        viewModel.updateEditorName("计划")
        // 防抖窗口内连续输入多次
        repeat(5) { index ->
            viewModel.updateEditorMarkdown(
                validMarkdown + "\n| 周二 | 修改$index | □ | |"
            )
        }
        // 窗口未到：校验仍是初始状态（runCurrent 不推进虚拟时间）
        advanceTimeBy(TemplateViewModel.EDITOR_DEBOUNCE_MILLIS - 1)
        runCurrent()
        assertFalse(viewModel.canSave.value)
        assertFalse(viewModel.validationMessage.value.contains("可保存"))

        // 窗口结束：校验反映最后一次输入
        advanceTimeBy(1)
        runCurrent()
        assertTrue(viewModel.canSave.value)
        assertTrue(viewModel.validationMessage.value.contains("可保存"))
    }

    @Test
    fun markdownText_updatesImmediately_whileValidationLags() = runTest {
        viewModel.initNewTemplate()
        viewModel.updateEditorName("计划")
        val edited = validMarkdown + "\n| 周三 | 跑步 | □ | |"
        viewModel.updateEditorMarkdown(edited)
        // 文本框内容立即可用
        assertEquals(edited, viewModel.editorMarkdown.value)
        // 校验滞后于输入
        assertFalse(viewModel.canSave.value)
        advanceTimeBy(TemplateViewModel.EDITOR_DEBOUNCE_MILLIS)
        advanceUntilIdle()
        assertTrue(viewModel.canSave.value)
    }



    @Test
    fun setTemplateDays_savesRotationConfig() = runTest {
        coEvery { rotationRepository.saveConfig(any()) } returns Unit

        viewModel.setTemplateDays(1L, setOf(1, 3, 5))
        advanceUntilIdle()

        coVerify { rotationRepository.saveConfig("1:1,3,5") }
        assertEquals(setOf(1, 3, 5), viewModel.rotationConfig.value[1L])
    }

    @Test
    fun setTemplateDays_emptyDaysRemovesEntry() = runTest {
        coEvery { rotationRepository.saveConfig(any()) } returns Unit

        viewModel.setTemplateDays(1L, setOf(1))
        advanceUntilIdle()
        viewModel.setTemplateDays(1L, emptySet())
        advanceUntilIdle()

        assertTrue(viewModel.rotationConfig.value[1L] == null)
        coVerify { rotationRepository.saveConfig("") }
    }

    @Test
    fun deactivateTemplate_callsRepository() = runTest {
        coEvery { templateRepository.deactivateTemplate(1L) } returns Unit

        viewModel.deactivateTemplate(sampleTemplate)
        advanceUntilIdle()

        coVerify { templateRepository.deactivateTemplate(1L) }
    }


    @Test
    fun importTemplateFromText_createsInactiveTemplateWithTasks() = runTest {
        val markdown = """
            # 导入计划

            | 星期 | 训练内容 | 完成 |
            |------|----------|------|
            | 周一 | 深蹲 | □ |
        """.trimIndent()
        coEvery { templateRepository.insertTemplate(any()) } returns 42L
        coEvery { templateRepository.insertAllTasks(any()) } returns Unit

        val ok = viewModel.importTemplateFromText(markdown)
        advanceUntilIdle()

        assertTrue(ok)
        coVerify {
            templateRepository.insertTemplate(match {
                it.name == "导入计划" && !it.isActive
            })
        }
        coVerify {
            templateRepository.insertAllTasks(match { tasks ->
                tasks.isNotEmpty() && tasks.all { it.templateId == 42L }
            })
        }
    }

    @Test
    fun importTemplateFromText_rejectsUnrecognizableContent() = runTest {
        val ok = viewModel.importTemplateFromText("随便一段文字")

        assertTrue(!ok)
        assertEquals("无法识别模板内容（缺少任务表格）", viewModel.error.value)
        coVerify(exactly = 0) { templateRepository.insertTemplate(any()) }
    }

    @Test
    fun saveFromEditor_createsAndActivates() = runTest {
        viewModel.initNewTemplate()
        viewModel.updateEditorName("新模板")
        viewModel.updateEditorDescription("描述")
        viewModel.updateEditorMarkdown(validMarkdown)
        coEvery { templateRepository.insertTemplate(any()) } returns 42L
        coEvery { templateRepository.insertAllTasks(any()) } returns Unit
        coEvery { templateRepository.activateTemplate(42L) } returns Unit

        viewModel.saveFromEditor()
        advanceUntilIdle()

        assertTrue(viewModel.saveSuccess.value)
        assertFalse(viewModel.isDirty.value)
        coVerify { templateRepository.insertTemplate(any()) }
        coVerify { templateRepository.insertAllTasks(any()) }
        coVerify { templateRepository.activateTemplate(42L) }
    }

    @Test
    fun saveFromEditor_editUsesHistoryPreservingReplace() = runTest {
        viewModel.initEditTemplate(sampleTemplate)
        advanceUntilIdle()
        viewModel.updateEditorName("更新名称")
        // still valid markdown
        assertTrue(viewModel.canSave.value)
        coEvery { templateRepository.updateTemplate(any()) } returns Unit
        coEvery { templateRepository.replaceTasksPreservingHistory(any(), any()) } returns Unit

        viewModel.saveFromEditor()
        advanceUntilIdle()

        assertTrue(viewModel.saveSuccess.value)
        coVerify { templateRepository.updateTemplate(any()) }
        coVerify { templateRepository.replaceTasksPreservingHistory(sampleTemplate.id, any()) }
    }

    @Test
    fun activateTemplate_callsRepository() = runTest {
        viewModel.activateTemplate(sampleTemplate)
        advanceUntilIdle()
        coVerify { templateRepository.activateTemplate(sampleTemplate.id) }
    }

    @Test
    fun loadAndInitEditTemplate_missing_setsError() = runTest {
        coEvery { templateRepository.getTemplateById(999L) } returns null
        viewModel.loadAndInitEditTemplate(999L)
        advanceUntilIdle()
        assertEquals("模板不存在", viewModel.error.value)
    }

    @Test
    fun saveFromEditor_emptyName_setsError() {
        viewModel.initNewTemplate()
        viewModel.updateEditorMarkdown(validMarkdown)
        viewModel.saveFromEditor()
        assertEquals("请输入模板名称", viewModel.error.value)
        assertFalse(viewModel.saveSuccess.value)
    }

    @Test
    fun deleteTemplate_activatesRemainingWhenNeeded() = runTest {
        val other = sampleTemplate.copy(id = 2L, isActive = false)
        coEvery { templateRepository.deleteTemplate(sampleTemplate) } returns Unit
        coEvery { templateRepository.getAllTemplatesOnce() } returns listOf(other)
        coEvery { templateRepository.activateTemplate(2L) } returns Unit
        viewModel.selectTemplate(sampleTemplate)
        viewModel.deleteTemplate(sampleTemplate)
        advanceUntilIdle()
        assertNull(viewModel.currentTemplate.value)
        coVerify { templateRepository.activateTemplate(2L) }
    }

    @Test
    fun clearError_resetsError() {
        viewModel.initNewTemplate()
        viewModel.saveFromEditor()
        viewModel.clearError()
        assertNull(viewModel.error.value)
    }
}
