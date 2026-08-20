package com.checkin.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.checkin.app.data.model.BodyMetric
import com.checkin.app.data.repository.BodyMetricRepository
import com.checkin.app.domain.signal.DataGenerationSignal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import javax.inject.Inject

/**
 * 身体指标视图模型：每日体重/体脂记录的新增、更新与删除。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BodyMetricViewModel @Inject constructor(
    private val bodyMetricRepository: BodyMetricRepository,
    private val dataGenerationSignal: DataGenerationSignal
) : ViewModel() {

    private val _metrics = MutableStateFlow<List<BodyMetric>>(emptyList())
    val metrics: StateFlow<List<BodyMetric>> = _metrics.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val refreshSignal = MutableStateFlow(0L)

    init {
        viewModelScope.launch {
            combine(dataGenerationSignal.version, refreshSignal) { a, b -> a + b }
                .flatMapLatest { bodyMetricRepository.getAllMetrics() }
                .collect { _metrics.value = it }
        }
    }

    /** 手动刷新（增删后由内部调用）。 */
    fun refresh() {
        refreshSignal.value += 1
    }

    /** 新增/更新指定日期指标；数值非法时返回 false。 */
    fun addOrUpdate(date: String, weightKg: Float?, bodyFatPercent: Float?): Boolean {
        if (weightKg == null && bodyFatPercent == null) {
            _error.value = "请输入体重或体脂率"
            return false
        }
        if (weightKg != null && (weightKg < 20f || weightKg > 300f)) {
            _error.value = "体重数值无效（20-300 kg）"
            return false
        }
        if (bodyFatPercent != null && (bodyFatPercent < 1f || bodyFatPercent > 70f)) {
            _error.value = "体脂率数值无效（1-70%）"
            return false
        }
        viewModelScope.launch {
            bodyMetricRepository.upsert(
                BodyMetric(date = date, weightKg = weightKg, bodyFatPercent = bodyFatPercent)
            )
            refresh()
        }
        return true
    }

    /** 删除指定指标。 */
    fun delete(metric: BodyMetric) {
        viewModelScope.launch {
            bodyMetricRepository.delete(metric)
            refresh()
        }
    }
}
