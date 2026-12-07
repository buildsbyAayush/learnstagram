package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DailyInsightPoint
import kotlin.math.max
import kotlin.math.roundToInt

enum class InsightRange { DAILY, WEEKLY }

@Composable
fun InsightsBarChartCard(
    dailyPoints: List<DailyInsightPoint>,
    weeklyPoints: List<DailyInsightPoint>,
    modifier: Modifier = Modifier
) {
    var selectedRange by remember { mutableStateOf(InsightRange.DAILY) }
    val points = if (selectedRange == InsightRange.DAILY) dailyPoints else weeklyPoints

    val totalMinutes = points.sumOf { it.minutesSpent.toDouble() }.toFloat()
    val totalCards = points.sumOf { it.cardsViewed }
    val maxVal = max(1f, points.maxOfOrNull { it.minutesSpent } ?: 1f)

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text(
                        text = stringResource(R.string.insights_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.testTag("insights_range_toggle")
                ) {
                    SegmentedButton(
                        selected = selectedRange == InsightRange.DAILY,
                        onClick = { selectedRange = InsightRange.DAILY },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        label = {
                            Text(
                                text = stringResource(R.string.daily_view),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                    SegmentedButton(
                        selected = selectedRange == InsightRange.WEEKLY,
                        onClick = { selectedRange = InsightRange.WEEKLY },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        label = {
                            Text(
                                text = stringResource(R.string.weekly_view),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Quick metrics strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricPill(
                    label = if (selectedRange == InsightRange.DAILY) "7-Day Time" else "4-Week Time",
                    value = formatMinutes(totalMinutes),
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "Cards Read",
                    value = "$totalCards",
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "Today",
                    value = formatMinutes(dailyPoints.lastOrNull()?.minutesSpent ?: 0f),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(20.dp))

            // Value labels above bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                points.forEach { point ->
                    Text(
                        text = formatShortBarValue(point.minutesSpent),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Animated Bar Graph Canvas
            val animatedFractions = points.mapIndexed { idx, point ->
                val target = (point.minutesSpent / maxVal).coerceIn(0f, 1f)
                val anim by animateFloatAsState(
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "bar_$idx"
                )
                anim
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .testTag("insights_bar_chart")
            ) {
                val count = animatedFractions.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.44f).coerceAtMost(34.dp.toPx())

                // Horizontal reference gridlines
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { level ->
                    val y = size.height * (1f - level)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                animatedFractions.forEachIndexed { idx, fraction ->
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    // Background track bar
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )

                    val barHeight = max(6.dp.toPx(), size.height * fraction)
                    val top = size.height - barHeight
                    val isLatest = idx == animatedFractions.lastIndex

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (isLatest) {
                                listOf(secondaryColor, primaryColor)
                            } else {
                                listOf(primaryColor.copy(alpha = 0.85f), primaryColor)
                            }
                        ),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // X-axis labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                points.forEachIndexed { idx, point ->
                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (idx == points.lastIndex) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (idx == points.lastIndex) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatMinutes(minutes: Float): String {
    return when {
        minutes <= 0.05f -> "0m"
        minutes < 1f -> "${(minutes * 60).roundToInt()}s"
        minutes < 60f -> "${minutes.roundToInt()}m"
        else -> {
            val hrs = (minutes / 60f).toInt()
            val rem = (minutes % 60f).roundToInt()
            "${hrs}h ${rem}m"
        }
    }
}

private fun formatShortBarValue(minutes: Float): String {
    return when {
        minutes <= 0.05f -> "0"
        minutes < 1f -> "${(minutes * 60).roundToInt()}s"
        else -> "${minutes.roundToInt()}m"
    }
}
