package com.example

import com.example.review.InAppReviewAndShareManager

import androidx.activity.result.contract.ActivityResultContracts
import com.example.update.InAppUpdateController
import com.example.update.InAppUpdateHost

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.*
import com.example.ui.components.DinnerBellOverlay
import com.example.ui.components.KinshipSplashOverlay
import com.example.ui.components.TopExperienceBar
import com.example.ui.theme.KinshipTheme
import com.example.ui.views.*
import com.example.util.LocalIsTvDevice
import com.example.util.LocalTvScaleFactor
import com.example.util.isTvDevice

class MainActivity : ComponentActivity() {
    private lateinit var inAppReviewAndShareManager: InAppReviewAndShareManager

    private lateinit var inAppUpdateController: InAppUpdateController

    private val inAppUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        inAppUpdateController.handleActivityResult(result.resultCode)
    }

    private val viewModel: KinshipViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inAppReviewAndShareManager = InAppReviewAndShareManager(this).also {
            it.recordAppLaunch()
        }
        inAppUpdateController = InAppUpdateController(this).also {
            it.attach(inAppUpdateLauncher)
        }
        inAppUpdateController.checkForUpdates(manual = false, autoLaunchFlow = true)
        enableEdgeToEdge()

        setContent {
            InAppUpdateHost(controller = inAppUpdateController) {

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

    override fun onStart() {
        super.onStart()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStart()
    }

    override fun onResume() {
        super.onResume()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.resumeStalledUpdateIfNeeded()
    }

    override fun onStop() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStop()
        super.onStop()
    }

    override fun onDestroy() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onDestroy()
        super.onDestroy()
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
    val dinnerBellSender by viewModel.dinnerBellSender.collectAsStateWithLifecycle()
    val isKidSafeMode by viewModel.isKidSafeMode.collectAsStateWithLifecycle()
    val activeToastNotification by viewModel.activeToastNotification.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val taskCategories by viewModel.taskCategories.collectAsStateWithLifecycle()
    val selectedCategoryFilterId by viewModel.selectedCategoryFilterId.collectAsStateWithLifecycle()
    val groceries by viewModel.groceries.collectAsStateWithLifecycle()
    val chores by viewModel.chores.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val recipes by viewModel.recipes.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val smartPrompt by viewModel.smartPrompt.collectAsStateWithLifecycle()
    val homeKey by viewModel.homeKey.collectAsStateWithLifecycle()
    val rewardGoalTitle by viewModel.rewardGoalTitle.collectAsStateWithLifecycle()
    val rewardGoalPoints by viewModel.rewardGoalPoints.collectAsStateWithLifecycle()
    val pendingEncryptedBackupRaw by viewModel.pendingEncryptedBackupRaw.collectAsStateWithLifecycle()

    var showTvVoiceDialog by remember { mutableStateOf(false) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Predictable Android Back button handling for overlays and secondary modes
    BackHandler(enabled = showTvVoiceDialog) {
        showTvVoiceDialog = false
    }
    BackHandler(enabled = isDinnerBellActive) {
        viewModel.dismissDinnerBell()
    }
    BackHandler(enabled = currentMode != ExperienceMode.POCKET_PULSE) {
        viewModel.setExperienceMode(ExperienceMode.POCKET_PULSE)
    }

    LaunchedEffect(snackbarMessage?.id) {
        snackbarMessage?.let { msg ->
            val result = snackbarHostState.showSnackbar(
                message = msg.text,
                actionLabel = if (msg.canUndo) context.getString(R.string.undo) else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && msg.canUndo) {
                viewModel.performUndo()
            }
            viewModel.clearToast()
        }
    }

    CompositionLocalProvider(
        LocalIsTvDevice provides isTvDevice,
        LocalTvScaleFactor provides tvScaleFactor
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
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
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) +
                                scaleIn(initialScale = 0.985f, animationSpec = tween(220)))
                                .togetherWith(fadeOut(animationSpec = tween(150)))
                        },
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
                                taskCategories = taskCategories,
                                selectedCategoryFilterId = selectedCategoryFilterId,
                                isKidSafeMode = isKidSafeMode,
                                rewardGoalTitle = rewardGoalTitle,
                                rewardGoalPoints = rewardGoalPoints,
                                onSelectCategoryFilter = { viewModel.setSelectedCategoryFilter(it) },
                                onAddTaskCategory = { name, colorHex, iconName ->
                                    viewModel.addTaskCategory(name, colorHex, iconName)
                                },
                                onAddChore = { title, assignedTo, priority, categoryId, recurrence, rotateAssignee ->
                                    viewModel.addChore(
                                        title = title,
                                        assignedTo = assignedTo,
                                        priority = priority,
                                        categoryId = categoryId,
                                        recurrence = recurrence,
                                        rotateAssignee = rotateAssignee
                                    )
                                },
                                onAssignChoreCategory = { chore, categoryId ->
                                    viewModel.assignChoreCategory(chore, categoryId)
                                },
                                onCommitSmartCapture = { result -> viewModel.commitSmartCapture(result) },
                                onUpdateRewardGoal = { title, pts -> viewModel.updateRewardGoal(title, pts) },
                                onRotateRecurring = { viewModel.rotateRecurringTasksNow() },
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
                                taskCategories = taskCategories,
                                selectedCategoryFilterId = selectedCategoryFilterId,
                                events = events,
                                notes = notes,
                                recipes = recipes,
                                members = members,
                                choreSortByPriority = choreSortByPriority,
                                onToggleChoreSortByPriority = { viewModel.toggleChoreSortByPriority() },
                                onSelectCategoryFilter = { viewModel.setSelectedCategoryFilter(it) },
                                onAddTaskCategory = { name, colorHex, iconName ->
                                    viewModel.addTaskCategory(name, colorHex, iconName)
                                },
                                onAssignChoreCategory = { chore, categoryId ->
                                    viewModel.assignChoreCategory(chore, categoryId)
                                },
                                onRotateRecurring = { viewModel.rotateRecurringTasksNow() },
                                onAddGrocery = { viewModel.addGrocery(it) },
                                onToggleGrocery = { viewModel.toggleGrocery(it) },
                                onDeleteGrocery = { viewModel.deleteGrocery(it) },
                                onClearCompletedGroceries = { viewModel.clearCompletedGroceries() },
                                onAddChore = { title, assignedTo, priority, categoryId, recurrence, rotateAssignee ->
                                    viewModel.addChore(
                                        title = title,
                                        assignedTo = assignedTo,
                                        priority = priority,
                                        categoryId = categoryId,
                                        recurrence = recurrence,
                                        rotateAssignee = rotateAssignee
                                    )
                                },
                                onToggleChore = { viewModel.toggleChore(it) },
                                onDeleteChore = { viewModel.deleteChore(it) },
                                onAddScribbleNote = { author, text, drawingPathsJson, isEmergency ->
                                    viewModel.blastNote(
                                        author = author,
                                        text = text,
                                        drawingPathsJson = drawingPathsJson,
                                        isEmergency = isEmergency
                                    )
                                },
                                onDeleteScribbleNote = { viewModel.deleteNote(it) },
                                onToggleRecipeToWeek = { viewModel.toggleRecipeToWeek(it) },
                                onAddMissingRecipeIngredients = { recipeTitle, missing ->
                                    viewModel.addMissingRecipeIngredients(recipeTitle, missing)
                                }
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
                                    homeKey = homeKey,
                                    deviceId = viewModel.deviceId,
                                    hasPendingEncryptedRestore = pendingEncryptedBackupRaw != null,
                                    onToggleKidSafeMode = { viewModel.toggleKidSafeMode() },
                                    p2pService = viewModel.p2pSyncService,
                                    kidSafeManager = viewModel.kidSafeManager,
                                    smartEngagementManager = viewModel.smartEngagementManager,
                                    onUpdateHomeKey = { viewModel.updateHomeKey(it) },
                                    onGenerateNewHomeKey = { viewModel.generateNewHomeKey() },
                                    onExportBackup = { uri, pin -> viewModel.exportHouseholdBackup(uri, pin) },
                                    onImportBackup = { uri -> viewModel.importHouseholdBackup(uri) },
                                    onDecryptPendingBackup = { pin -> viewModel.decryptAndRestorePendingBackup(pin) },
                                    onCancelPendingBackup = { viewModel.cancelPendingEncryptedRestore() }
                                )
                            }
                        }
                    }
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

            // Full-Screen Animated Dinner Bell Overlay (covers TopBar + content edge-to-edge)
            AnimatedVisibility(
                visible = isDinnerBellActive,
                enter = fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ),
                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180))
            ) {
                DinnerBellOverlay(
                    senderName = dinnerBellSender,
                    onDismiss = { viewModel.dismissDinnerBell() }
                )
            }

            // Branded Edge-to-Edge Splash Reveal (fast ~900ms, tap anywhere to skip)
            KinshipSplashOverlay(
                visible = showSplash,
                onFinish = { showSplash = false }
            )
        }
    }
}
