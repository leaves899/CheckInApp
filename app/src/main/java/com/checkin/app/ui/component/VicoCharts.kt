package com.checkin.app.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.checkin.app.domain.stats.ChartDataMapper
import com.checkin.app.ui.theme.AppColors
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.compose.chart.line.lineSpec
import com.patrykandpatrick.vico.compose.component.lineComponent
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.component.shape.ShapeComponent
import com.patrykandpatrick.vico.core.component.shape.Shapes
import com.patrykandpatrick.vico.core.entry.entryModelOf

/**
 * 完成率折线图（Vico）。无数据时显示占位提示。
 */
@Composable
fun VicoCompletionRateLineChart(
    dailyRates: List<Pair<String, Float>>,
    modifier: Modifier = Modifier
) {
    if (dailyRates.isEmpty()) {
        EmptyChart(modifier)
        return
    }
    val entries = remember(dailyRates) { ChartDataMapper.completionRateEntries(dailyRates) }
    val labels = remember(dailyRates) { ChartDataMapper.axisLabels(dailyRates) }
    val model = remember(entries) { entryModelOf(entries) }

    val bottomAxis = rememberBottomAxis(
        valueFormatter = remember(labels) {
            AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
                val index = value.toInt()
                if (index in labels.indices) labels[index] else ""
            }
        }
    )
    val startAxis = rememberStartAxis(
        valueFormatter = remember {
            AxisValueFormatter<AxisPosition.Vertical.Start> { value, _ ->
                ChartDataMapper.percent(value)
            }
        }
    )
    val chart = lineChart(
        lines = listOf(
            remember {
                lineSpec(
                    lineColor = AppColors.RingPrimary,
                    lineThickness = 2.dp,
                    point = ShapeComponent(
                        shape = Shapes.pillShape,
                        color = AppColors.RingPrimary.toArgb()
                    ),
                    pointSize = 6.dp
                )
            }
        )
    )

    Chart(
        chart = chart,
        model = model,
        modifier = modifier.fillMaxWidth(),
        startAxis = startAxis,
        bottomAxis = bottomAxis,
        isZoomEnabled = false
    )
}

/**
 * 项目进步柱状图（Vico）。无数据时显示占位提示。
 */
@Composable
fun VicoProjectProgressBarChart(
    projectData: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    if (projectData.isEmpty()) {
        EmptyChart(modifier)
        return
    }
    val entries = remember(projectData) { ChartDataMapper.progressEntries(projectData) }
    val labels = remember(projectData) { ChartDataMapper.axisLabels(projectData) }
    val model = remember(entries) { entryModelOf(entries) }

    val bottomAxis = rememberBottomAxis(
        valueFormatter = remember(labels) {
            AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
                val index = value.toInt()
                if (index in labels.indices) labels[index] else ""
            }
        }
    )
    val startAxis = rememberStartAxis(
        valueFormatter = remember {
            AxisValueFormatter<AxisPosition.Vertical.Start> { value, _ ->
                "${value.toInt()}"
            }
        }
    )
    val chart = columnChart(
        columns = listOf(
            lineComponent(
                color = AppColors.RingSecondary,
                thickness = 14.dp
            )
        )
    )

    Chart(
        chart = chart,
        model = model,
        modifier = modifier.fillMaxWidth(),
        startAxis = startAxis,
        bottomAxis = bottomAxis,
        isZoomEnabled = false
    )
}

@Composable
private fun EmptyChart(modifier: Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "暂无数据",
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.TextSecondary
        )
    }
}
