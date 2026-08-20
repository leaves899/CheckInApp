package com.checkin.app.domain.signal

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App-wide "data changed" signal. Bumped after destructive data operations
 * (e.g. backup import) so screens that cache state — Home, Statistics — can
 * re-read deterministically instead of relying only on Room flow invalidation
 * or manual page re-entry. The version is a monotonically increasing counter;
 * initial emission (0) triggers the first load.
 */
@Singleton
class DataGenerationSignal @Inject constructor() {
    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    fun notifyDataChanged() {
        _version.value += 1
    }
}
