package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActivityEntry
import com.example.model.DaySummary
import com.example.ui.CampusFitUiState
import com.example.ui.components.ActivityEntryRow
import com.example.ui.theme.BorderSage
import com.example.ui.theme.CampusLime
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.HydroSoft
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.LimeDeepText
import com.example.ui.theme.LimeSoft
import com.example.ui.theme.SageTint
import com.example.ui.theme.SageTrack
import kotlin.math.max

@Composable
fun WeekScreen(
    state: CampusFitUiState,
    onSelectDay: (String) -> Unit,
    onDeleteEntry: (ActivityEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedDay = state.selectedDaySummary

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("week_scroll_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "week_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.week_title).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = LimeDeepText,
                    )
                    WeeklySummaryCard(
                        weeklyActiveTotal = state.weeklyActiveTotal,
                        weeklyWaterTotal = state.weeklyWaterTotal,
                    )
                }
            }

            item(key = "week_chart") {
                WeeklyBarChartCard(
                    days = state.weekDays,
                    selectedDateKey = selectedDay?.dateKey ?: "",
                    goalMinutes = state.goalMinutes,
                    isEmptyWeek = state.weeklyActiveTotal == 0,
                    onSelectDay = onSelectDay,
                )
            }

            if (selectedDay != null) {
                item(key = "selected_day_detail") {
                    SelectedDayHeaderCard(day = selectedDay)
                }

                if (selectedDay.entries.isEmpty()) {
                    item(key = "selected_day_empty") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("week_day_empty_state"),
                            shape = RoundedCornerShape(16.dp),
                            color = SageTint,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = stringResource(R.string.week_day_no_entries),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                            )
                        }
                    }
                } else {
                    items(
                        items = selectedDay.entries,
                        key = { it.id },
                    ) { entry ->
                        ActivityEntryRow(
                            entry = entry,
                            onDelete = onDeleteEntry,
                        )
                    }
                }
            }

            item(key = "week_bottom_spacer") {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }
}

@Composable
private fun WeeklySummaryCard(
    weeklyActiveTotal: Int,
    weeklyWaterTotal: Int,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.week_total_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = weeklyActiveTotal.toString(),
                    style = MaterialTheme.typography.displayLarge,
                    color = ForestGreen,
                    modifier = Modifier.testTag("week_active_total"),
                )
                Text(
                    text = stringResource(R.string.unit_min),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = HydroSoft,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = HydroTeal,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.week_water_total_format, weeklyWaterTotal),
                        style = MaterialTheme.typography.labelMedium,
                        color = ForestGreen,
                        modifier = Modifier.testTag("week_water_total"),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyBarChartCard(
    days: List<DaySummary>,
    selectedDateKey: String,
    goalMinutes: Int,
    isEmptyWeek: Boolean,
    onSelectDay: (String) -> Unit,
) {
    val maxDayMinutes = days.maxOfOrNull { it.activeMinutes } ?: 0
    val scaleMax = max(goalMinutes, maxDayMinutes).coerceAtLeast(1)
    val chartAreaHeight = 132.dp
    val goalFractionFromBottom = (goalMinutes.toFloat() / scaleMax.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("week_bar_chart_card"),
        shape = RoundedCornerShape(22.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isEmptyWeek) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("week_empty_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = SageTint,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.week_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = ForestGreen,
                        )
                        Text(
                            text = stringResource(R.string.week_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartAreaHeight + 68.dp),
            ) {
                val barGap = 4.dp
                val minChartWidth = (48.dp * days.size) + (barGap * (days.size - 1).coerceAtLeast(0))
                val needsHorizontalScroll = maxWidth < minChartWidth
                val chartContentModifier = if (needsHorizontalScroll) {
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .width(minChartWidth)
                        .height(chartAreaHeight + 68.dp)
                } else {
                    Modifier.fillMaxSize()
                }

                Box(modifier = chartContentModifier) {
                    // Dashed goal guideline aligned with the bar area only.
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                            .height(chartAreaHeight),
                    ) {
                        val y = size.height * (1f - goalFractionFromBottom)
                        drawLine(
                            color = BorderSage,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(barGap),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        days.forEach { day ->
                            val isSelected = day.dateKey == selectedDateKey
                            val barFraction = (day.activeMinutes.toFloat() / scaleMax.toFloat()).coerceIn(0f, 1f)
                            val barColor = when {
                                day.activeMinutes == 0 -> SageTrack
                                day.activeMinutes >= goalMinutes -> CampusLime
                                else -> ForestGreen
                            }
                            val barCd = stringResource(
                                if (isSelected) R.string.week_bar_cd_selected else R.string.week_bar_cd,
                                day.fullDateLabel,
                                day.activeMinutes,
                            )
                            val columnWidthModifier = if (needsHorizontalScroll) {
                                Modifier.width(48.dp)
                            } else {
                                Modifier.weight(1f)
                            }

                            Column(
                                modifier = columnWidthModifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) LimeSoft else CardWhite)
                                    .clickable { onSelectDay(day.dateKey) }
                                    .padding(horizontal = 2.dp, vertical = 4.dp)
                                    .semantics {
                                        role = Role.Button
                                        selected = isSelected
                                        contentDescription = barCd
                                    }
                                    .testTag("week_bar_${day.dateKey}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                            Text(
                                text = day.activeMinutes.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (day.activeMinutes > 0) ForestGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(chartAreaHeight),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                val visualHeight = if (day.activeMinutes == 0) {
                                    6.dp
                                } else {
                                    (chartAreaHeight * barFraction).coerceAtLeast(10.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.68f)
                                        .height(visualHeight)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                        .background(barColor),
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = day.shortDayLabel.take(3),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (day.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (day.isToday || isSelected) ForestGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                                Text(
                                    text = day.dayNumberLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.week_chart_legend_goal, goalMinutes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun SelectedDayHeaderCard(day: DaySummary) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("week_selected_day_card"),
        shape = RoundedCornerShape(18.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = day.fullDateLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = ForestGreen,
                        modifier = Modifier.testTag("week_selected_day_date"),
                    )
                    if (day.isToday) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = CampusLime,
                        ) {
                            Text(
                                text = stringResource(R.string.today_label),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ForestGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = "${stringResource(R.string.week_day_active_label)}: ${day.activeMinutes} ${stringResource(R.string.unit_min)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("week_selected_day_active"),
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HydroSoft,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = HydroTeal,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${day.waterMl} ${stringResource(R.string.unit_ml)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ForestGreen,
                        modifier = Modifier.testTag("week_selected_day_water"),
                    )
                }
            }
        }
    }
}
