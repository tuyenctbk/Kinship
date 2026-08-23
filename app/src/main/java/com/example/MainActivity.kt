package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.*
import com.example.ui.components.DinnerBellOverlay
import com.example.ui.components.TopExperienceBar
import com.example.ui.theme.KinshipTheme
import com.example.ui.views.*
import com.example.util.LocalIsTvDevice
import com.example.util.LocalTvScaleFactor
import com.example.util.isTvDevice

class MainActivity : ComponentActivity() {
    private val viewModel: KinshipViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val appThemeMode by viewModel.appThemeMode.collectAsStateWithLifecycle()
            val isDarkTheme = when (appThemeMode) {
                AppThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            KinshipTheme(darkTheme = isDarkTheme) {
                KinshipAppScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun KinshipAppScreen(viewModel: KinshipViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isTvDevice = remember(context) { context.isTvDevice() }
    val tvScaleFactor = if (isTvDevice) 1.25f else 1.0f

    val appThemeMode by viewModel.appThemeMode.collectAsStateWithLifecycle()
    val choreSortByPriority by viewModel.choreSortByPriority.collectAsStateWithLifecycle()
    val currentMode by viewModel.experienceMode.collectAsStateWithLifecycle()
    val timeOfDay by viewModel.timeOfDay.collectAsStateWithLifecycle()
    val isDinnerBellActive by viewModel.isDinnerBellActive.collectAsStateWithLifecycle()
    val isKidSafeMode by viewModel.isKidSafeMode.collectAsStateWithLifecycle()
    val activeToastNotification by viewModel.activeToastNotification.collectAsStateWithLifecycle()

    val groceries by viewModel.groceries.collectAsStateWithLifecycle()
    val chores by viewModel.chores.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val recipes by viewModel.recipes.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val smartPrompt by viewModel.smartPrompt.collectAsStateWithLifecycle()

    var showTvVoiceDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(activeToastNotification) {
        activeToastNotification?.let { msg ->
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.performUndo()
            }
            viewModel.clearToast()
        }
    }

    CompositionLocalProvider(
        LocalIsTvDevice provides isTvDevice,
        LocalTvScaleFactor provides tvScaleFactor
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopExperienceBar(
                    currentMode = currentMode,
                    onModeSelect = { viewModel.setExperienceMode(it) },
                    timeOfDay = timeOfDay,
                    onTimeOfDayChange = { viewModel.setTimeOfDay(it) },
                    appThemeMode = appThemeMode,
                    onSetThemeMode = { viewModel.setAppThemeMode(it) },
                    isKidSafeMode = isKidSafeMode,
                    onToggleKidSafe = { viewModel.toggleKidSafeMode() },
                    onTriggerDinnerBell = { viewModel.triggerDinnerBell() },
                    onQuickVoiceNote = { showTvVoiceDialog = true }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = currentMode,
                    label = "experienceModeTransition"
                ) { mode ->
                    when (mode) {
                        ExperienceMode.POCKET_PULSE -> {
                            PocketPulseView(
                                timeOfDay = timeOfDay,
                                groceries = groceries,
                                events = events,
                                recipes = recipes,
                                members = members,
                                chores = chores,
                                isKidSafeMode = isKidSafeMode,
                                onAddGrocery = { viewModel.addGrocery(it) },
                                onToggleGrocery = { viewModel.toggleGrocery(it) },
                                onClearCompletedGroceries = { viewModel.clearCompletedGroceries() },
                                onToggleChore = { viewModel.toggleChore(it) },
                                onBlastNote = { author, text, isEmergency ->
                                    viewModel.blastNote(author, text, isEmergency = isEmergency)
                                },
                                onUpdateMemberStatus = { member, emoji, loc ->
                                    viewModel.updateMemberStatus(member, emoji, loc)
                                },
                                onTriggerDinnerBell = { viewModel.triggerDinnerBell() },
                                onBroadcastVoiceNote = { author, text, duration ->
                                    viewModel.broadcastVoiceNote(author, text, duration)
                                }
                            )
                        }

                        ExperienceMode.KITCHEN_COMMAND -> {
                            KitchenCommandView(
                                groceries = groceries,
                                chores = chores,
                                events = events,
                                notes = notes,
                                recipes = recipes,
                                members = members,
                                choreSortByPriority = choreSortByPriority,
                                onToggleChoreSortByPriority = { viewModel.toggleChoreSortByPriority() },
                                onAddGrocery = { viewModel.addGrocery(it) },
                                onToggleGrocery = { viewModel.toggleGrocery(it) },
                                onDeleteGrocery = { viewModel.deleteGrocery(it) },
                                onClearCompletedGroceries = { viewModel.clearCompletedGroceries() },
                                onAddChore = { title, assignedTo, priority -> viewModel.addChore(title, assignedTo, priority = priority) },
                                onToggleChore = { viewModel.toggleChore(it) },
                                onDeleteChore = { viewModel.deleteChore(it) },
                                onAddScribbleNote = { author, text, isEmergency ->
                                    viewModel.blastNote(author, text, isEmergency = isEmergency)
                                },
                                onDeleteScribbleNote = { viewModel.deleteNote(it) },
                                onToggleRecipeToWeek = { viewModel.toggleRecipeToWeek(it) }
                            )
                        }

                        ExperienceMode.AMBIENT_MURAL -> {
                            AmbientMuralView(
                                events = events,
                                recipes = recipes,
                                activeToastNotification = activeToastNotification,
                                onTriggerDinnerBell = { viewModel.triggerDinnerBell() }
                            )
                        }

                        ExperienceMode.PRIVACY_SYNC -> {
                            if (isKidSafeMode) {
                                KidSafeView(
                                    viewModel = viewModel,
                                    kidSafeManager = viewModel.kidSafeManager
                                )
                            } else {
                                HomeKeyAndSyncView(
                                    members = members,
                                    isKidSafeMode = isKidSafeMode,
                                    onToggleKidSafeMode = { viewModel.toggleKidSafeMode() },
                                    p2pService = viewModel.p2pSyncService,
                                    kidSafeManager = viewModel.kidSafeManager
                                )
                            }
                        }
                    }
                }

                // Dinner Bell Full-Screen Overlay
                if (isDinnerBellActive) {
                    DinnerBellOverlay(
                        onDismiss = { viewModel.dismissDinnerBell() }
                    )
                }

                // Quick Voice Note Broadcast Dialog (Triggered via Android TV / Voice Ready Indicator)
                if (showTvVoiceDialog) {
                    QuickVoiceNoteDialog(
                        members = members,
                        onDismiss = { showTvVoiceDialog = false },
                        onBroadcastVoiceNote = { author, text, duration ->
                            viewModel.broadcastVoiceNote(author, text, duration)
                            showTvVoiceDialog = false
                        }
                    )
                }

                // Smart Engagement Suggestion Dialog (Rate / Share at optimal moments)
                smartPrompt?.let { prompt ->
                    com.example.ui.components.SmartEngagementDialog(
                        prompt = prompt,
                        onPositiveAction = { viewModel.smartEngagementManager.onPositiveAction(prompt) },
                        onDismiss = { viewModel.smartEngagementManager.onDismissPrompt(prompt) }
                    )
                }
            }
        }
    }
}
