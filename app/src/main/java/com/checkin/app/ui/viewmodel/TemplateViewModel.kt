package com.checkin.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.checkin.app.data.initializer.DefaultTemplateInitializer
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.prefs.RotationRepository
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.parser.MarkdownParser
import com.checkin.app.domain.plan.DayRotationCalculator
import com.checkin.app.domain.template.TemplateEditorValidator
import com.checkin.app.domain.template.TemplateImportParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 模板视图模型
 * 管理训练计划模板的创建、编辑、删除与编辑器校验状态
 *
 * 编辑器输入防抖：文本内容/名称/描述立即更新（文本框绑定、脏标记即时），
 * 而耗时的 Markdown 解析校验（canSave / 校验信息 / 预览任务）在输入停顿
 * [EDITOR_DEBOUNCE_MILLIS] 毫秒后才执行，避免每个按键都触发整表解析。
 */
@HiltViewModel
class TemplateViewModel @Inject constructor(
    private val templateRepository: TemplateRepository,
    private val markdownParser: MarkdownParser,
    private val defaultTemplateInitializer: DefaultTemplateInitializer,
    private val rotationRepository: RotationRepository
) : ViewModel() {

    companion object {
        /** 编辑器校验防抖窗口（毫秒）。 */
        const val EDITOR_DEBOUNCE_MILLIS = 300L
    }

    private val _templates = MutableStateFlow<List<PlanTemplate>>(emptyList())
    val templates: StateFlow<List<PlanTemplate>> = _templates.asStateFlow()

    /** 循环计划：模板 id → 生效星期（null = 每天生效）。 */
    private val _rotationConfig = MutableStateFlow<Map<Long, Set<Int>?>>(emptyMap())
    val rotationConfig: StateFlow<Map<Long, Set<Int>?>> = _rotationConfig.asStateFlow()

    private val _currentTemplate = MutableStateFlow<PlanTemplate?>(null)
    val currentTemplate: StateFlow<PlanTemplate?> = _currentTemplate.asStateFlow()

    private val _parsedTasks = MutableStateFlow<Map<Int, List<DailyTask>>>(emptyMap())
    val parsedTasks: StateFlow<Map<Int, List<DailyTask>>> = _parsedTasks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isPreviewLoading = MutableStateFlow(false)
    val isPreviewLoading: StateFlow<Boolean> = _isPreviewLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _editorName = MutableStateFlow("")
    val editorName: StateFlow<String> = _editorName.asStateFlow()

    private val _editorDescription = MutableStateFlow("")
    val editorDescription: StateFlow<String> = _editorDescription.asStateFlow()

    private val _editorMarkdown = MutableStateFlow("")
    val editorMarkdown: StateFlow<String> = _editorMarkdown.asStateFlow()

    private val _isEditing = MutableStateFlow(false)
    val isEditing: StateFlow<Boolean> = _isEditing.asStateFlow()

    private var templatesLoaded = false

    private val _saveSuccess = MutableStateFlow(false)
    val saveSuccess: StateFlow<Boolean> = _saveSuccess.asStateFlow()

    private val _validationMessage = MutableStateFlow("请输入模板名称和 Markdown")
    val validationMessage: StateFlow<String> = _validationMessage.asStateFlow()

    private val _canSave = MutableStateFlow(false)
    val canSave: StateFlow<Boolean> = _canSave.asStateFlow()

    private val _isDirty = MutableStateFlow(false)
    val isDirty: StateFlow<Boolean> = _isDirty.asStateFlow()

    private var baselineName: String = ""
    private var baselineDescription: String = ""
    private var baselineMarkdown: String = ""

    /** 每次编辑器输入自增；配合 [debounce] 实现校验防抖。 */
    private val editorInputSignal = MutableStateFlow(0L)

    init {
        viewModelScope.launch {
            editorInputSignal
                .debounce(EDITOR_DEBOUNCE_MILLIS)
                .collect { runValidation() }
        }
    }

    fun loadTemplates() {
        if (templatesLoaded) return
        templatesLoaded = true
        viewModelScope.launch {
            templateRepository.getAllTemplates().collect { templates ->
                _templates.value = templates
            }
            rotationRepository.config.collect { configText ->
                _rotationConfig.value = DayRotationCalculator.parseConfig(configText)
            }
        }
    }

    /** 设置模板的生效星期（空集 = 每天生效）；保存到轮换配置。 */
    fun setTemplateDays(templateId: Long, days: Set<Int>) {
        viewModelScope.launch {
            val updated = _rotationConfig.value.toMutableMap().apply {
                if (days.isEmpty()) {
                    remove(templateId)
                } else {
                    this[templateId] = days
                }
            }
            _rotationConfig.value = updated
            rotationRepository.saveConfig(DayRotationCalculator.formatConfig(updated))
        }
    }

    fun parseMarkdown(markdown: String) {
        viewModelScope.launch {
            try {
                _isPreviewLoading.value = true
                _error.value = null
                val tasks = markdownParser.parse(markdown)
                _parsedTasks.value = tasks
            } catch (e: Exception) {
                _error.value = "解析失败: ${e.message}"
            } finally {
                _isPreviewLoading.value = false
            }
        }
    }

    fun deleteTemplate(template: PlanTemplate) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                templateRepository.deleteTemplate(template)
                if (_currentTemplate.value?.id == template.id) {
                    _currentTemplate.value = null
                }
                val remaining = templateRepository.getAllTemplatesOnce()
                if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
                    templateRepository.activateTemplate(remaining.first().id)
                }
            } catch (e: Exception) {
                _error.value = "删除失败: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun selectTemplate(template: PlanTemplate) {
        _currentTemplate.value = template
    }

    fun activateTemplate(template: PlanTemplate) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                templateRepository.activateTemplate(template.id)
            } catch (e: Exception) {
                _error.value = "启用模板失败: " + e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** 停用模板（多模板并行：不影响其他已启用模板）。 */
    fun deactivateTemplate(template: PlanTemplate) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                templateRepository.deactivateTemplate(template.id)
            } catch (e: Exception) {
                _error.value = "停用模板失败: " + e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun initNewTemplate() {
        _isEditing.value = false
        _editorName.value = ""
        _editorDescription.value = ""
        _editorMarkdown.value = ""
        _parsedTasks.value = emptyMap()
        _saveSuccess.value = false
        _error.value = null
        baselineName = ""
        baselineDescription = ""
        baselineMarkdown = ""
        recomputeEditorState()
    }

    fun loadAndInitEditTemplate(templateId: Long) {
        viewModelScope.launch {
            val template = templateRepository.getTemplateById(templateId)
            if (template != null) {
                initEditTemplate(template)
            } else {
                _error.value = "模板不存在"
            }
        }
    }

    fun initEditTemplate(template: PlanTemplate) {
        _isEditing.value = true
        _currentTemplate.value = template
        _editorName.value = template.name
        _editorDescription.value = template.description
        _editorMarkdown.value = template.markdownContent
        _saveSuccess.value = false
        _error.value = null
        baselineName = template.name
        baselineDescription = template.description
        baselineMarkdown = template.markdownContent
        recomputeEditorState()
        parseMarkdown(template.markdownContent)
    }

    fun updateEditorName(name: String) {
        _editorName.value = name
        updateDirtyImmediately()
        editorInputSignal.value += 1
    }

    fun updateEditorDescription(description: String) {
        _editorDescription.value = description
        updateDirtyImmediately()
        editorInputSignal.value += 1
    }

    fun updateEditorMarkdown(markdown: String) {
        _editorMarkdown.value = markdown

        if (_editorName.value.isEmpty()) {
            val title = markdownParser.extractTitle(markdown)
            if (title != null) {
                _editorName.value = title
            }
        }

        if (_editorDescription.value.isEmpty()) {
            val description = markdownParser.extractDescription(markdown)
            if (description != null) {
                _editorDescription.value = description
            }
        }
        updateDirtyImmediately()
        editorInputSignal.value += 1
    }

    fun previewCurrentMarkdown() {
        parseMarkdown(_editorMarkdown.value)
        recomputeEditorState()
    }

    /** 立即重算脏标记（廉价，支撑返回确认对话框）。 */
    private fun updateDirtyImmediately() {
        _isDirty.value = TemplateEditorValidator.isDirty(
            baselineName = baselineName,
            baselineDescription = baselineDescription,
            baselineMarkdown = baselineMarkdown,
            name = _editorName.value,
            description = _editorDescription.value,
            markdown = _editorMarkdown.value
        )
    }

    /** 重算校验状态（canSave / 校验信息 / 预览任务），含 Markdown 解析。 */
    private fun runValidation() {
        val result = TemplateEditorValidator.validate(
            name = _editorName.value,
            markdown = _editorMarkdown.value,
            parser = markdownParser
        )
        _validationMessage.value = result.message
        _canSave.value = result.isValid
        if (result.parsedTasks.isNotEmpty()) {
            _parsedTasks.value = result.parsedTasks
        } else if (_editorMarkdown.value.isBlank()) {
            _parsedTasks.value = emptyMap()
        }
    }

    private fun recomputeEditorState() {
        updateDirtyImmediately()
        runValidation()
    }

    fun saveFromEditor() {
        val result = TemplateEditorValidator.validate(
            name = _editorName.value,
            markdown = _editorMarkdown.value,
            parser = markdownParser
        )
        if (!result.isValid) {
            _error.value = result.message
            _canSave.value = false
            _validationMessage.value = result.message
            return
        }

        val name = _editorName.value.trim()
        val description = _editorDescription.value.trim()
        val markdown = _editorMarkdown.value.trim()
        val flattenedTasks = result.parsedTasks.values.flatten()

        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null

                if (_isEditing.value) {
                    val existing = _currentTemplate.value ?: return@launch
                    val updated = existing.copy(
                        name = name,
                        description = description,
                        markdownContent = markdown
                    )
                    templateRepository.updateTemplate(updated)
                    val tasksWithTemplateId = flattenedTasks.map { task ->
                        task.copy(templateId = updated.id)
                    }
                    templateRepository.replaceTasksPreservingHistory(updated.id, tasksWithTemplateId)
                    _currentTemplate.value = updated
                    baselineName = name
                    baselineDescription = description
                    baselineMarkdown = markdown
                } else {
                    val template = PlanTemplate(
                        name = name,
                        description = description,
                        markdownContent = markdown,
                        createdAt = System.currentTimeMillis()
                    )
                    val templateId = templateRepository.insertTemplate(template)
                    val tasksWithTemplateId = flattenedTasks.map { task ->
                        task.copy(templateId = templateId)
                    }
                    templateRepository.insertAllTasks(tasksWithTemplateId)
                    templateRepository.activateTemplate(templateId)
                    _currentTemplate.value = template.copy(id = templateId)
                    baselineName = name
                    baselineDescription = description
                    baselineMarkdown = markdown
                }
                _isDirty.value = false
                _saveSuccess.value = true
            } catch (e: Exception) {
                _error.value = "保存失败: " + e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * 从外部 Markdown 文本导入模板（不自动激活，用户可自行启用）。
     * @return true 表示解析成功并开始导入；内容无法识别时返回 false。
     */
    fun importTemplateFromText(text: String): Boolean {
        val parsed = TemplateImportParser.parse(text, markdownParser)
        if (parsed == null) {
            _error.value = "无法识别模板内容（缺少任务表格）"
            return false
        }
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                val template = PlanTemplate(
                    name = parsed.name,
                    description = parsed.description,
                    markdownContent = parsed.markdown,
                    createdAt = System.currentTimeMillis(),
                    isActive = false
                )
                val templateId = templateRepository.insertTemplate(template)
                val tasks = markdownParser.parse(parsed.markdown)
                    .values
                    .flatten()
                    .map { task -> task.copy(templateId = templateId) }
                templateRepository.insertAllTasks(tasks)
                _saveSuccess.value = true
            } catch (e: Exception) {
                _error.value = "导入失败: " + e.message
            } finally {
                _isLoading.value = false
            }
        }
        return true
    }

    fun resetSaveSuccess() {
        _saveSuccess.value = false
    }

    fun clearError() {
        _error.value = null
    }

    fun restoreDefaultTemplates() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                defaultTemplateInitializer.loadDefaultTemplates()
            } catch (e: Exception) {
                _error.value = "恢复失败: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
