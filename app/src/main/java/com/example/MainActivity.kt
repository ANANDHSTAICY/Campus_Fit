package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ActivityEntry
import com.example.ui.CampusFitTab
import com.example.ui.CampusFitViewModel
import com.example.ui.components.ConfirmClearAllDialog
import com.example.ui.components.EditGoalDialog
import com.example.ui.components.LogActivityBottomSheet
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WeekScreen
import com.example.ui.theme.CampusFitTheme
import com.example.ui.theme.CampusLime
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestMuted
import com.example.ui.theme.OffWhiteBg
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusFitTheme {
                CampusFitApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusFitApp(
    viewModel: CampusFitViewModel = viewModel(
        factory = CampusFitViewModel.factory(LocalContext.current),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showLogActivitySheet by rememberSaveable { mutableStateOf(false) }
    var showEditGoalDialog by rememberSaveable { mutableStateOf(false) }
    var showClearAllDialog by rememberSaveable { mutableStateOf(false) }

    // Refresh today's local date whenever the user returns to the app.
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun showTransientMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    fun handleDeleteActivity(entry: ActivityEntry) {
        val removed = viewModel.deleteActivity(entry.id) ?: return
        val label = context.getString(removed.type.labelRes)
        val deletedMsg = context.getString(R.string.entry_deleted_format, label, removed.minutes)
        val undoLabel = context.getString(R.string.action_undo)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = deletedMsg,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreActivity(removed)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = OffWhiteBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = OffWhiteBg,
                        titleContentColor = ForestGreen,
                        actionIconContentColor = ForestGreen,
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(CampusLime),
                            )
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showClearAllDialog = true },
                            enabled = state.hasAnyEntries,
                            modifier = Modifier.testTag("clear_all_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = stringResource(R.string.clear_all_cd),
                                tint = if (state.hasAnyEntries) {
                                    ForestGreen
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = CardWhite,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            NavigationBarItem(
                                selected = state.selectedTab == CampusFitTab.TODAY,
                                onClick = { viewModel.selectTab(CampusFitTab.TODAY) },
                                icon = {
                                    Icon(
                                        imageVector = if (state.selectedTab == CampusFitTab.TODAY) {
                                            Icons.Rounded.Today
                                        } else {
                                            Icons.Outlined.Today
                                        },
                                        contentDescription = null,
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_today)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ForestGreen,
                                    selectedTextColor = ForestGreen,
                                    indicatorColor = CampusLime,
                                    unselectedIconColor = ForestMuted,
                                    unselectedTextColor = ForestMuted,
                                ),
                                modifier = Modifier.testTag("nav_today_tab"),
                            )
                            NavigationBarItem(
                                selected = state.selectedTab == CampusFitTab.WEEK,
                                onClick = { viewModel.selectTab(CampusFitTab.WEEK) },
                                icon = {
                                    Icon(
                                        imageVector = if (state.selectedTab == CampusFitTab.WEEK) {
                                            Icons.Rounded.BarChart
                                        } else {
                                            Icons.Outlined.BarChart
                                        },
                                        contentDescription = null,
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_week)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ForestGreen,
                                    selectedTextColor = ForestGreen,
                                    indicatorColor = CampusLime,
                                    unselectedIconColor = ForestMuted,
                                    unselectedTextColor = ForestMuted,
                                ),
                                modifier = Modifier.testTag("nav_week_tab"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = CardWhite,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        NavigationRailItem(
                            selected = state.selectedTab == CampusFitTab.TODAY,
                            onClick = { viewModel.selectTab(CampusFitTab.TODAY) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == CampusFitTab.TODAY) {
                                        Icons.Rounded.Today
                                    } else {
                                        Icons.Outlined.Today
                                    },
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(R.string.nav_today)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ForestGreen,
                                selectedTextColor = ForestGreen,
                                indicatorColor = CampusLime,
                                unselectedIconColor = ForestMuted,
                                unselectedTextColor = ForestMuted,
                            ),
                            modifier = Modifier.testTag("nav_today_rail"),
                        )
                        NavigationRailItem(
                            selected = state.selectedTab == CampusFitTab.WEEK,
                            onClick = { viewModel.selectTab(CampusFitTab.WEEK) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == CampusFitTab.WEEK) {
                                        Icons.Rounded.BarChart
                                    } else {
                                        Icons.Outlined.BarChart
                                    },
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(R.string.nav_week)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ForestGreen,
                                selectedTextColor = ForestGreen,
                                indicatorColor = CampusLime,
                                unselectedIconColor = ForestMuted,
                                unselectedTextColor = ForestMuted,
                            ),
                            modifier = Modifier.testTag("nav_week_rail"),
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state.selectedTab) {
                        CampusFitTab.TODAY -> TodayScreen(
                            state = state,
                            onOpenLogActivity = { showLogActivitySheet = true },
                            onOpenEditGoal = { showEditGoalDialog = true },
                            onAddWater = {
                                viewModel.addWaterDrink()
                                showTransientMessage(context.getString(R.string.water_added_msg))
                            },
                            onUndoWater = {
                                val undone = viewModel.undoLastWaterToday()
                                if (undone != null) {
                                    showTransientMessage(context.getString(R.string.water_undone_msg))
                                }
                            },
                            onDeleteEntry = ::handleDeleteActivity,
                        )
                        CampusFitTab.WEEK -> WeekScreen(
                            state = state,
                            onSelectDay = viewModel::selectWeekDay,
                            onDeleteEntry = ::handleDeleteActivity,
                        )
                    }
                }
            }
        }
    }

    if (showLogActivitySheet) {
        LogActivityBottomSheet(
            onSave = viewModel::addActivity,
            onSavedSuccess = { type, minutes ->
                showLogActivitySheet = false
                val label = context.getString(type.labelRes)
                showTransientMessage(context.getString(R.string.activity_saved_format, minutes, label))
            },
            onDismiss = { showLogActivitySheet = false },
        )
    }

    if (showEditGoalDialog) {
        EditGoalDialog(
            currentGoalMinutes = state.goalMinutes,
            onSaveGoal = viewModel::updateDailyGoal,
            onSavedSuccess = { newGoal ->
                showEditGoalDialog = false
                showTransientMessage(context.getString(R.string.goal_saved_format, newGoal))
            },
            onDismiss = { showEditGoalDialog = false },
        )
    }

    if (showClearAllDialog) {
        ConfirmClearAllDialog(
            onConfirm = {
                viewModel.clearAllEntries()
                showClearAllDialog = false
                showTransientMessage(context.getString(R.string.clear_all_done))
            },
            onDismiss = { showClearAllDialog = false },
        )
    }
}
