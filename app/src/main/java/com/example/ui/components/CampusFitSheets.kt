package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActivityType
import com.example.model.MinutesValidationError
import com.example.model.MinutesValidationResult
import com.example.ui.theme.CampusLime
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.SageTint

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogActivityBottomSheet(
    onSave: (ActivityType, String) -> MinutesValidationResult,
    onSavedSuccess: (ActivityType, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by rememberSaveable { mutableStateOf(ActivityType.WALKING) }
    var minutesInput by rememberSaveable { mutableStateOf("") }
    var validationError by remember { mutableStateOf<MinutesValidationError?>(null) }
    var hasSubmitted by remember { mutableStateOf(false) }

    fun attemptSave() {
        if (hasSubmitted) return
        when (val result = onSave(selectedType, minutesInput)) {
            is MinutesValidationResult.Valid -> {
                hasSubmitted = true
                onSavedSuccess(selectedType, result.minutes)
            }
            is MinutesValidationResult.Invalid -> {
                validationError = result.reason
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite,
        contentColor = ForestGreen,
        dragHandle = {
            Surface(
                modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(99.dp),
            ) {
                Spacer(modifier = Modifier.size(width = 40.dp, height = 4.dp))
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.log_activity_sheet_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ForestGreen,
                )
                Text(
                    text = stringResource(R.string.log_activity_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.activity_type_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ActivityType.entries.forEach { type ->
                        val isSelected = type == selectedType
                        Surface(
                            onClick = { selectedType = type },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) ForestGreen else SageTint,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) ForestGreen else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    role = Role.RadioButton
                                    selected = isSelected
                                }
                                .testTag("activity_chip_${type.storageKey}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = type.icon(),
                                    contentDescription = null,
                                    tint = if (isSelected) CampusLime else ForestGreen,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(type.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) CardWhite else ForestGreen,
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = minutesInput,
                    onValueChange = { next ->
                        minutesInput = next
                        if (validationError != null) {
                            validationError = null
                        }
                    },
                    label = { Text(stringResource(R.string.activity_minutes_label)) },
                    placeholder = { Text(stringResource(R.string.activity_minutes_hint)) },
                    singleLine = true,
                    isError = validationError != null,
                    supportingText = validationError?.let { error ->
                        {
                            Text(
                                text = minutesErrorText(error, isGoal = false),
                                modifier = Modifier.testTag("activity_minutes_error"),
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { attemptSave() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ForestGreen,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedLabelColor = ForestGreen,
                        cursorColor = ForestGreen,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_minutes_input"),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .weight(1f)
                        .testTag("cancel_activity_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge,
                        color = ForestGreen,
                    )
                }
                Button(
                    onClick = ::attemptSave,
                    enabled = !hasSubmitted,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CampusLime,
                        contentColor = ForestGreen,
                    ),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .weight(1.6f)
                        .testTag("save_activity_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
fun EditGoalDialog(
    currentGoalMinutes: Int,
    onSaveGoal: (String) -> MinutesValidationResult,
    onSavedSuccess: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var goalInput by rememberSaveable(currentGoalMinutes) {
        mutableStateOf(currentGoalMinutes.toString())
    }
    var validationError by remember { mutableStateOf<MinutesValidationError?>(null) }

    fun attemptSaveGoal() {
        when (val result = onSaveGoal(goalInput)) {
            is MinutesValidationResult.Valid -> onSavedSuccess(result.minutes)
            is MinutesValidationResult.Invalid -> validationError = result.reason
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        titleContentColor = ForestGreen,
        title = {
            Text(
                text = stringResource(R.string.edit_goal_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.edit_goal_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { next ->
                        goalInput = next
                        if (validationError != null) {
                            validationError = null
                        }
                    },
                    label = { Text(stringResource(R.string.goal_input_label)) },
                    singleLine = true,
                    isError = validationError != null,
                    supportingText = validationError?.let { error ->
                        {
                            Text(
                                text = minutesErrorText(error, isGoal = true),
                                modifier = Modifier.testTag("goal_input_error"),
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { attemptSaveGoal() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ForestGreen,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedLabelColor = ForestGreen,
                        cursorColor = ForestGreen,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_minutes_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = ::attemptSaveGoal,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CampusLime,
                    contentColor = ForestGreen,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_goal_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_goal_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = ForestGreen,
                )
            }
        },
    )
}
