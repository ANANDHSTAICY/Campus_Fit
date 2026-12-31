package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActivityEntry
import com.example.ui.CampusFitUiState
import com.example.ui.components.ActivityEntryRow
import com.example.ui.theme.CampusLime
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.HydroSoft
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.LimeDeepText
import com.example.ui.theme.LimeSoft
import com.example.ui.theme.SageTint
import com.example.ui.theme.SageTrack

@Composable
fun TodayScreen(
    state: CampusFitUiState,
    onOpenLogActivity: () -> Unit,
    onOpenEditGoal: () -> Unit,
    onAddWater: () -> Unit,
    onUndoWater: () -> Unit,
    onDeleteEntry: (ActivityEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("today_scroll_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                TodayDateHeader(fullDateLabel = state.todayFullDateLabel)
            }

            item(key = "ring_card") {
                ActivityProgressCard(
                    activeMinutes = state.todayActiveMinutes,
                    goalMinutes = state.goalMinutes,
                    ringFraction = state.ringProgressFraction,
                    goalPercent = state.goalPercent,
                    onEditGoal = onOpenEditGoal,
                )
            }

            item(key = "log_activity_cta") {
                Button(
                    onClick = onOpenLogActivity,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CampusLime,
                        contentColor = ForestGreen,
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("log_activity_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.log_activity),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            item(key = "water_card") {
                WaterTrackerCard(
                    waterMl = state.todayWaterMl,
                    drinkCount = state.todayDrinkCount,
                    canUndo = state.canUndoWaterToday,
                    onAddWater = onAddWater,
                    onUndoWater = onUndoWater,
                )
            }

            item(key = "entries_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.today_entries_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = ForestGreen,
                    )
                    if (state.todayEntries.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = SageTint,
                        ) {
                            Text(
                                text = state.todayEntries.size.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = ForestGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            if (state.todayEntries.isEmpty()) {
                item(key = "entries_empty") {
                    EmptyTodayEntriesCard()
                }
            } else {
                items(
                    items = state.todayEntries,
                    key = { it.id },
                ) { entry ->
                    ActivityEntryRow(
                        entry = entry,
                        onDelete = onDeleteEntry,
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }
}

@Composable
private fun TodayDateHeader(fullDateLabel: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.today_label).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = LimeDeepText,
        )
        Text(
            text = fullDateLabel,
            style = MaterialTheme.typography.headlineMedium,
            color = ForestGreen,
            modifier = Modifier.testTag("today_date_text"),
        )
    }
}

@Composable
private fun ActivityProgressCard(
    activeMinutes: Int,
    goalMinutes: Int,
    ringFraction: Float,
    goalPercent: Int,
    onEditGoal: () -> Unit,
) {
    val animatedFraction by animateFloatAsState(
        targetValue = ringFraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "activity_ring_fraction",
    )
    val goalReached = activeMinutes >= goalMinutes
    val extraMinutes = (activeMinutes - goalMinutes).coerceAtLeast(0)
    val remainingMinutes = (goalMinutes - activeMinutes).coerceAtLeast(0)
    val ringContentDescription = stringResource(
        R.string.ring_cd_format,
        activeMinutes,
        goalMinutes,
        goalPercent,
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(204.dp)
                    .semantics { contentDescription = ringContentDescription }
                    .testTag("activity_progress_ring"),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 18.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = SageTrack,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    if (animatedFraction > 0f) {
                        drawArc(
                            color = CampusLime,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedFraction.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = activeMinutes.toString(),
                        style = MaterialTheme.typography.displayLarge,
                        color = ForestGreen,
                        modifier = Modifier.testTag("today_active_minutes"),
                    )
                    Text(
                        text = stringResource(R.string.unit_min),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.goal_format, goalMinutes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("today_goal_label"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (goalReached) LimeSoft else SageTint,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (goalReached) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = LimeDeepText,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = when {
                                goalReached && extraMinutes > 0 ->
                                    stringResource(R.string.goal_reached_extra_format, extraMinutes)
                                goalReached ->
                                    stringResource(R.string.goal_reached_badge)
                                else ->
                                    stringResource(R.string.goal_remaining_format, remainingMinutes)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (goalReached) LimeDeepText else ForestGreen,
                            modifier = Modifier.testTag("goal_status_label"),
                        )
                    }
                }

                TextButton(
                    onClick = onEditGoal,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("edit_goal_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.edit_goal_cd),
                        tint = ForestGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.edit_goal),
                        style = MaterialTheme.typography.labelLarge,
                        color = ForestGreen,
                    )
                }
            }
        }
    }
}

@Composable
private fun WaterTrackerCard(
    waterMl: Int,
    drinkCount: Int,
    canUndo: Boolean,
    onAddWater: () -> Unit,
    onUndoWater: () -> Unit,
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
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(HydroSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = HydroTeal,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.water_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = waterMl.toString(),
                            style = MaterialTheme.typography.displaySmall,
                            color = ForestGreen,
                            modifier = Modifier.testTag("today_water_ml"),
                        )
                        Text(
                            text = stringResource(R.string.unit_ml),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Text(
                        text = when (drinkCount) {
                            0 -> stringResource(R.string.water_empty_hint)
                            1 -> stringResource(R.string.water_drink_count_one)
                            else -> stringResource(R.string.water_drink_count_many, drinkCount)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val addWaterCd = stringResource(R.string.water_add_250_cd)
            val undoWaterCd = stringResource(R.string.water_undo_cd)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onAddWater,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForestGreen,
                        contentColor = CardWhite,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = addWaterCd }
                        .testTag("add_water_button"),
                ) {
                    Text(
                        text = stringResource(R.string.water_add_250),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = onUndoWater,
                    enabled = canUndo,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (canUndo) ForestGreen else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = undoWaterCd }
                        .testTag("undo_water_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.action_undo),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyTodayEntriesCard() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_entries_empty"),
        shape = RoundedCornerShape(18.dp),
        color = SageTint,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.entries_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = ForestGreen,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.entries_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
