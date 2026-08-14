package com.checkin.app.domain.stats

import com.patrykandpatrick.vico.core.entry.FloatEntry

/**
 * Maps statistics data into chart inputs (pure, unit-testable, no Android deps).
 *
 * The [FloatEntry] x value is always the zero-based index of the item so the
 * bottom axis formatter can look labels up by index; the y value is the data
 * itself (completion rate 0..1 for the line chart, accumulated value for the
 * bar chart).
 */
object ChartDataMapper {

    /** Completion rates (label, 0..1) -> [FloatEntry] with x = index, y = clamped rate. */
    fun completionRateEntries(rates: List<Pair<String, Float>>): List<FloatEntry> =
        rates.mapIndexed { index, (_, rate) ->
            FloatEntry(index.toFloat(), rate.coerceIn(0f, 1f))
        }

    /** Project progress (name, accumulated value) -> [FloatEntry] with x = index, y = value. */
    fun progressEntries(data: List<Pair<String, Int>>): List<FloatEntry> =
        data.mapIndexed { index, (_, value) ->
            FloatEntry(index.toFloat(), value.toFloat())
        }

    /** Bottom axis labels: the first element of each pair (x = index). */
    fun axisLabels(entries: List<Pair<String, *>>): List<String> = entries.map { it.first }

    /** Formats a completion rate (0..1) as an integer percentage, e.g. 0.85 -> "85%". */
    fun percent(value: Float): String = "${(value * 100).toInt()}%"
}
