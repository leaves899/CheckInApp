package com.checkin.app.ui.viewmodel

import com.checkin.app.data.initializer.DefaultTemplateInitializer
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * TemplateViewModel 单元测试
 * 测试模板管理逻辑
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TemplateViewModelTest {

    private lateinit var viewModel: TemplateViewModel
    private lateinit var templateRepository: TemplateRepository
    private lateinit var markdownParser: MarkdownParser
    private lateinit var defaultTemplateInitializer: DefaultTemplateInitializer

    private val testDispatcher = StandardTestDispatcher()

    private val sampleTemplate = PlanTemplate(
        id = 1L,
        name = "测试模板",
        description = "测试描述",
        markdownContent = "| 周一 | 深蹲 | □ |",
        createdAt = System.currentTimeMillis(),
        isActive = true
    )

    private val sampleTasks = mapOf(
        1 to listOf(
            DailyTask(
                id = 1L,
                templateId = 1L,
                dayOfWeek = 1,
                taskName = "深蹲",
                taskType = "CHECKBOX",
                unit = null,
                targetValue = null,
                sortOrder = 0,
                description = null
            )
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        templateRepository = mockk(relaxed = true)
        markdownParser = mockk(relaxed = true)
        defaultTemplateInitializer = mockk(relaxed = true)
        viewModel = TemplateViewModel(templateRepository, markdownParser, defaultTemplateInitializer)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ==================== loadTemplates 测试 ====================

    @Test
    fun `loadTemplates should load templates from repository`() = runTest {
        // Given
        val templates = listOf(sampleTemplate)
        every { templateRepository.getAllTemplates() } returns flowOf(templates)

        // When
        viewModel.loadTemplates()
        advanceUntilIdle()

        // Then
        assertEquals(templates, viewModel.templates.value)
    }

    @Test
    fun `loadTemplates should only load once due to lazy loading`() = runTest {
        // Given
        every { templateRepository.getAllTemplates() } returns flowOf(listOf(sampleTemplate))

        // When - 调用两次
        viewModel.loadTemplates()
        viewModel.loadTemplates()
        advanceUntilIdle()

        // Then - getAllTemplates 只应被调用一次
        coVerify(exactly = 1) { templateRepository.getAllTemplates() }
    }

    // ==================== parseMarkdown 测试 ====================

    @Test
    fun `parseMarkdown should parse markdown and update parsedTasks`() = runTest {
        // Given
        val markdown = "| 周一 | 深蹲 | □ |"
        every { markdownParser.parse(markdown) } returns sampleTasks

        // When
        viewModel.parseMarkdown(markdown)
        advanceUntilIdle()

        // Then
        assertEquals(sampleTasks, viewModel.parsedTasks.value)
        assertFalse(viewModel.isPreviewLoading.value)
        assertNull(viewModel.error.value)
    }

    @Test
    fun `parseMarkdown should set error on exception`() = runTest {
        // Given
        val markdown = "invalid"
        every { markdownParser.parse(markdown) } throws RuntimeException("解析错误")

        // When
        viewModel.parseMarkdown(markdown)
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.error.value?.contains("解析失败") == true)
        assertFalse(viewModel.isPreviewLoading.value)
    }

    // ==================== deleteTemplate 测试 ====================

    @Test
    fun `deleteTemplate should delete template from repository`() = runTest {
        // Given
        coEvery { templateRepository.deleteTemplate(sampleTemplate) } returns Unit

        // When
        viewModel.deleteTemplate(sampleTemplate)
        advanceUntilIdle()

        // Then
        coVerify { templateRepository.deleteTemplate(sampleTemplate) }
        assertFalse(viewModel.isLoading.value)
    }

    @Test
    fun `deleteTemplate should clear current template if deleted`() = runTest {
        // Given
        viewModel.selectTemplate(sampleTemplate)
        coEvery { templateRepository.deleteTemplate(sampleTemplate) } returns Unit

        // When
        viewModel.deleteTemplate(sampleTemplate)
        advanceUntilIdle()

        // Then
        assertNull(viewModel.currentTemplate.value)
    }

    @Test
    fun `deleteTemplate should set error on exception`() = runTest {
        // Given
        coEvery { templateRepository.deleteTemplate(sampleTemplate) } throws RuntimeException("删除失败")

        // When
        viewModel.deleteTemplate(sampleTemplate)
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.error.value?.contains("删除失败") == true)
    }

    // ==================== selectTemplate 测试 ====================

    @Test
    fun `selectTemplate should update current template`() {
        // When
        viewModel.selectTemplate(sampleTemplate)

        // Then
        assertEquals(sampleTemplate, viewModel.currentTemplate.value)
    }

    // ==================== initNewTemplate 测试 ====================

    @Test
    fun `initNewTemplate should reset editor state`() {
        // Given - 先设置一些状态
        viewModel.selectTemplate(sampleTemplate)
        viewModel.updateEditorName("旧名称")

        // When
        viewModel.initNewTemplate()

        // Then
        assertFalse(viewModel.isEditing.value)
        assertEquals("", viewModel.editorName.value)
        assertEquals("", viewModel.editorDescription.value)
        assertEquals("", viewModel.editorMarkdown.value)
        assertEquals(emptyMap<Int, List<DailyTask>>(), viewModel.parsedTasks.value)
        assertFalse(viewModel.saveSuccess.value)
        assertNull(viewModel.error.value)
    }

    // ==================== initEditTemplate 测试 ====================

    @Test
    fun `initEditTemplate should set editor state from template`() {
        // Given
        val markdown = "| 周一 | 深蹲 | □ |"
        val template = sampleTemplate.copy(markdownContent = markdown)
        every { markdownParser.parse(markdown) } returns sampleTasks

        // When
        viewModel.initEditTemplate(template)

        // Then
        assertTrue(viewModel.isEditing.value)
        assertEquals(template, viewModel.currentTemplate.value)
        assertEquals(template.name, viewModel.editorName.value)
        assertEquals(template.description, viewModel.editorDescription.value)
        assertEquals(template.markdownContent, viewModel.editorMarkdown.value)
    }

    // ==================== loadAndInitEditTemplate 测试 ====================

    @Test
    fun `loadAndInitEditTemplate should init editor when template exists`() = runTest {
        // Given - 模板存在
        val templateId = 1L
        coEvery { templateRepository.getTemplateById(templateId) } returns sampleTemplate
        every { markdownParser.parse(sampleTemplate.markdownContent) } returns sampleTasks

        // When
        viewModel.loadAndInitEditTemplate(templateId)
        advanceUntilIdle()

        // Then - 应初始化编辑器状态
        assertTrue(viewModel.isEditing.value)
        assertEquals(sampleTemplate, viewModel.currentTemplate.value)
        assertEquals(sampleTemplate.name, viewModel.editorName.value)
        assertEquals(sampleTemplate.description, viewModel.editorDescription.value)
        assertEquals(sampleTemplate.markdownContent, viewModel.editorMarkdown.value)
    }

    @Test
    fun `loadAndInitEditTemplate should set error when template not found`() = runTest {
        // Given - 模板不存在
        val templateId = 999L
        coEvery { templateRepository.getTemplateById(templateId) } returns null

        // When
        viewModel.loadAndInitEditTemplate(templateId)
        advanceUntilIdle()

        // Then - 应设置错误信息
        assertEquals("模板不存在", viewModel.error.value)
    }

    // ==================== updateEditorName 测试 ====================

    @Test
    fun `updateEditorName should update name state`() {
        // When
        viewModel.updateEditorName("新名称")

        // Then
        assertEquals("新名称", viewModel.editorName.value)
    }

    // ==================== updateEditorDescription 测试 ====================

    @Test
    fun `updateEditorDescription should update description state`() {
        // When
        viewModel.updateEditorDescription("新描述")

        // Then
        assertEquals("新描述", viewModel.editorDescription.value)
    }

    // ==================== updateEditorMarkdown 测试 ====================

    @Test
    fun `updateEditorMarkdown should update markdown state`() {
        // When
        viewModel.updateEditorMarkdown("新内容")

        // Then
        assertEquals("新内容", viewModel.editorMarkdown.value)
    }

    // ==================== saveFromEditor 测试 ====================

    @Test
    fun `saveFromEditor should set error when name is empty`() = runTest {
        // Given
        viewModel.updateEditorName("")
        viewModel.updateEditorMarkdown("内容")

        // When
        viewModel.saveFromEditor()
        advanceUntilIdle()

        // Then
        assertEquals("请输入模板名称", viewModel.error.value)
    }

    @Test
    fun `saveFromEditor should set error when markdown is empty`() = runTest {
        // Given
        viewModel.updateEditorName("名称")
        viewModel.updateEditorMarkdown("")

        // When
        viewModel.saveFromEditor()
        advanceUntilIdle()

        // Then
        assertEquals("请输入Markdown内容", viewModel.error.value)
    }

    @Test
    fun `saveFromEditor should create new template when not editing`() = runTest {
        // Given
        viewModel.initNewTemplate()
        viewModel.updateEditorName("新模板")
        viewModel.updateEditorDescription("描述")
        viewModel.updateEditorMarkdown("| 周一 | 深蹲 | □ |")

        every { markdownParser.parse(any()) } returns sampleTasks
        coEvery { templateRepository.insertTemplate(any()) } returns 1L
        coEvery { templateRepository.insertAllTasks(any()) } returns Unit

        // When
        viewModel.saveFromEditor()
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.saveSuccess.value)
        coVerify { templateRepository.insertTemplate(any()) }
        coVerify { templateRepository.insertAllTasks(any()) }
    }

    @Test
    fun `saveFromEditor should update existing template when editing`() = runTest {
        // Given
        viewModel.initEditTemplate(sampleTemplate)
        viewModel.updateEditorName("更新名称")
        viewModel.updateEditorMarkdown("| 周一 | 深蹲 | □ |")

        every { markdownParser.parse(any()) } returns sampleTasks
        coEvery { templateRepository.updateTemplate(any()) } returns Unit
        coEvery { templateRepository.replaceTasksPreservingHistory(any(), any()) } returns Unit

        // When
        viewModel.saveFromEditor()
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.saveSuccess.value)
        coVerify { templateRepository.updateTemplate(any()) }
        coVerify { templateRepository.replaceTasksPreservingHistory(sampleTemplate.id, any()) }
    }

    @Test
    fun `saveFromEditor should set error on exception`() = runTest {
        // Given
        viewModel.initNewTemplate()
        viewModel.updateEditorName("模板")
        viewModel.updateEditorMarkdown("内容")

        every { markdownParser.parse(any()) } returns sampleTasks
        coEvery { templateRepository.insertTemplate(any()) } throws RuntimeException("保存失败")

        // When
        viewModel.saveFromEditor()
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.error.value?.contains("保存失败") == true)
    }

    // ==================== resetSaveSuccess 测试 ====================

    @Test
    fun `resetSaveSuccess should set saveSuccess to false`() {
        // Given - saveSuccess 初始为 false

        // When
        viewModel.resetSaveSuccess()

        // Then
        assertFalse(viewModel.saveSuccess.value)
    }

    // ==================== clearError 测试 ====================

    @Test
    fun `clearError should set error to null`() {
        // Given
        viewModel.updateEditorName("")
        viewModel.updateEditorMarkdown("内容")
        viewModel.saveFromEditor()

        // When
        viewModel.clearError()

        // Then
        assertNull(viewModel.error.value)
    }

    // ==================== previewCurrentMarkdown 测试 ====================

    @Test
    fun `previewCurrentMarkdown should parse current editor markdown`() = runTest {
        // Given
        val markdown = "| 周一 | 深蹲 | □ |"
        viewModel.updateEditorMarkdown(markdown)
        every { markdownParser.parse(markdown) } returns sampleTasks

        // When
        viewModel.previewCurrentMarkdown()
        advanceUntilIdle()

        // Then
        assertEquals(sampleTasks, viewModel.parsedTasks.value)
    }
}
