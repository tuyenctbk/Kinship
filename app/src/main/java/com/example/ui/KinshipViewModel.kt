package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.kid.KidSafeModeManager
import com.example.service.DinnerBellService
import com.example.sync.KinP2PSyncService
import com.example.util.BackupEncryptionManager
import com.example.util.HapticFeedbackUtility
import com.example.util.HouseholdBackupManager
import com.example.util.SmartCaptureResult
import com.example.util.SmartEngagementManager
import com.example.util.SmartEngagementPrompt
import com.example.widget.KinshipAppWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.UUID

enum class ExperienceMode {
    POCKET_PULSE,     // Mobile experience
    KITCHEN_COMMAND,  // Tablet command center
    AMBIENT_MURAL,    // TV passive mural
    PRIVACY_SYNC      // Home key & Kin-Sync hub
}

enum class TimeOfDay {
    MORNING,
    AFTERNOON,
    EVENING
}

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

sealed class UndoableAction {
    data class ToggleGrocery(val previousItem: GroceryItem) : UndoableAction()
    data class DeleteGrocery(val item: GroceryItem) : UndoableAction()
    data class ToggleChore(val previousItem: ChoreItem) : UndoableAction()
    data class DeleteChore(val item: ChoreItem) : UndoableAction()
}

data class SnackbarMessage(
    val text: String,
    val canUndo: Boolean = false,
    val id: Long = System.nanoTime()
)

class KinshipViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("kinship_prefs", Context.MODE_PRIVATE)
    private val repository: KinshipRepository
    val haptic: HapticFeedbackUtility
    val kidSafeManager: KidSafeModeManager
    val p2pSyncService: KinP2PSyncService
    val dinnerBellService: DinnerBellService
    val smartEngagementManager: SmartEngagementManager

    val taskCategories: StateFlow<List<TaskCategory>>
    val groceries: StateFlow<List<GroceryItem>>
    val chores: StateFlow<List<ChoreItem>>
    val events: StateFlow<List<FamilyEvent>>
    val notes: StateFlow<List<ScribbleNote>>
    val recipes: StateFlow<List<Recipe>>
    val members: StateFlow<List<FamilyMember>>
    val smartPrompt: StateFlow<SmartEngagementPrompt?>

    private val _selectedCategoryFilterId = MutableStateFlow<Long?>(null)
    val selectedCategoryFilterId: StateFlow<Long?> = _selectedCategoryFilterId.asStateFlow()

    private var lastUndoableAction: UndoableAction? = null
    private val _snackbarMessage = MutableStateFlow<SnackbarMessage?>(null)
    val snackbarMessage: StateFlow<SnackbarMessage?> = _snackbarMessage.asStateFlow()

    private val _experienceMode = MutableStateFlow(ExperienceMode.POCKET_PULSE)
    val experienceMode: StateFlow<ExperienceMode> = _experienceMode.asStateFlow()

    private val _timeOfDay = MutableStateFlow(currentTimeOfDayFromClock())
    val timeOfDay: StateFlow<TimeOfDay> = _timeOfDay.asStateFlow()

    private val _appThemeMode = MutableStateFlow(loadSavedThemeMode())
    val appThemeMode: StateFlow<AppThemeMode> = _appThemeMode.asStateFlow()

    private val _choreSortByPriority = MutableStateFlow(false)
    val choreSortByPriority: StateFlow<Boolean> = _choreSortByPriority.asStateFlow()

    val isDinnerBellActive: StateFlow<Boolean>
    val dinnerBellSender: StateFlow<String>

    private val _isKidSafeMode = MutableStateFlow(false)
    val isKidSafeMode: StateFlow<Boolean> = _isKidSafeMode.asStateFlow()

    private val _homeKey = MutableStateFlow(loadOrInitHomeKey())
    val homeKey: StateFlow<String> = _homeKey.asStateFlow()

    val deviceId: String = loadOrInitDeviceId()

    private val _rewardGoalTitle = MutableStateFlow(
        prefs.getString("reward_goal_title", "Friday Pizza & Movie Night") ?: "Friday Pizza & Movie Night"
    )
    val rewardGoalTitle: StateFlow<String> = _rewardGoalTitle.asStateFlow()

    private val _rewardGoalPoints = MutableStateFlow(prefs.getInt("reward_goal_points", 100))
    val rewardGoalPoints: StateFlow<Int> = _rewardGoalPoints.asStateFlow()

    private val _pendingEncryptedBackupRaw = MutableStateFlow<String?>(null)
    val pendingEncryptedBackupRaw: StateFlow<String?> = _pendingEncryptedBackupRaw.asStateFlow()

    private val _activeToastNotification = MutableStateFlow<String?>(null)
    val activeToastNotification: StateFlow<String?> = _activeToastNotification.asStateFlow()

    init {
        val db = KinshipDatabase.getDatabase(application)
        repository = KinshipRepository(db)
        haptic = HapticFeedbackUtility(application)
        kidSafeManager = KidSafeModeManager()
        p2pSyncService = KinP2PSyncService(
            context = application,
            repository = repository,
            deviceId = deviceId,
            homeKey = _homeKey.value
        )
        dinnerBellService = DinnerBellService(application, haptic)
        smartEngagementManager = SmartEngagementManager(application)
        smartEngagementManager.trackAppOpen()

        isDinnerBellActive = dinnerBellService.isDinnerBellActive
        dinnerBellSender = dinnerBellService.dinnerBellSender
        smartPrompt = smartEngagementManager.currentPrompt

        p2pSyncService.onDinnerBellSignalReceived = { senderName ->
            dinnerBellService.triggerDinnerBell(senderName)
            showToast("🔔 DINNER BELL SIGNAL received from $senderName!")
        }

        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
            val rotated = repository.processRecurringTaskResets(forceAllRecurring = false)
            if (rotated > 0) {
                showToast("🔄 Reset & rotated $rotated recurring household task${if (rotated == 1) "" else "s"}!")
            }
            refreshHomeWidget()
        }

        p2pSyncService.startP2PService()

        taskCategories = repository.taskCategories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        groceries = repository.groceries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        chores = repository.chores.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        events = repository.events.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        notes = repository.notes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        recipes = repository.recipes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        members = repository.members.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    private fun loadOrInitHomeKey(): String {
        val existing = prefs.getString("home_key", null)
        if (!existing.isNullOrBlank()) return existing
        val defaultKey = "KIN-8829-HEARTH"
        prefs.edit().putString("home_key", defaultKey).apply()
        return defaultKey
    }

    private fun loadOrInitDeviceId(): String {
        val existing = prefs.getString("device_id", null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "KINSHIP-${UUID.randomUUID().toString().take(6).uppercase()}"
        prefs.edit().putString("device_id", generated).apply()
        return generated
    }

    private fun refreshHomeWidget() {
        KinshipAppWidgetProvider.requestWidgetUpdate(getApplication())
    }

    override fun onCleared() {
        super.onCleared()
        dinnerBellService.dismissDinnerBell()
        p2pSyncService.stopP2PService()
    }

    fun setExperienceMode(mode: ExperienceMode) {
        _experienceMode.value = mode
    }

    fun setTimeOfDay(time: TimeOfDay) {
        _timeOfDay.value = time
    }

    private fun currentTimeOfDayFromClock(): TimeOfDay {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> TimeOfDay.MORNING
            hour < 18 -> TimeOfDay.AFTERNOON
            else -> TimeOfDay.EVENING
        }
    }

    private fun loadSavedThemeMode(): AppThemeMode {
        val saved = prefs.getString("app_theme_mode", AppThemeMode.SYSTEM.name)
        return runCatching { AppThemeMode.valueOf(saved ?: AppThemeMode.SYSTEM.name) }
            .getOrDefault(AppThemeMode.SYSTEM)
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        _appThemeMode.value = mode
        prefs.edit().putString("app_theme_mode", mode.name).apply()
        showToast("Theme set to ${mode.name.lowercase().replaceFirstChar { it.uppercase() }} mode")
    }

    fun toggleChoreSortByPriority() {
        val next = !_choreSortByPriority.value
        _choreSortByPriority.value = next
        showToast(if (next) "Tasks sorted by Priority (High → Low)" else "Tasks sorted by Default Order")
    }

    fun toggleKidSafeMode() {
        val next = !_isKidSafeMode.value
        _isKidSafeMode.value = next
        kidSafeManager.toggleKidSafeMode(next)
        val stateText = if (next) "ENABLED" else "DISABLED"
        showToast("Kid-Safe Mode $stateText")
        haptic.playTaskUpdatedHaptic()
    }

    fun triggerDinnerBell(senderName: String = "Kitchen Tablet") {
        dinnerBellService.triggerDinnerBell(senderName)
        p2pSyncService.broadcastDinnerBellSignal(senderName)
        showToast("🔔 DINNER BELL RUNG! Dimmers active & broadcasting to household screens.")
    }

    fun dismissDinnerBell() {
        dinnerBellService.dismissDinnerBell()
    }

    fun triggerKidCallParents(childName: String) {
        kidSafeManager.triggerCallParents(haptic, childName)
        p2pSyncService.broadcastDinnerBellSignal("$childName (Call Parents)")
        blastNote(
            author = childName,
            text = "🚨 $childName pressed Call Parents!",
            isEmergency = true
        )
    }

    fun showToast(msg: String) {
        lastUndoableAction = null
        _activeToastNotification.value = msg
        _snackbarMessage.value = SnackbarMessage(text = msg, canUndo = false)
    }

    fun clearToast() {
        _activeToastNotification.value = null
        _snackbarMessage.value = null
    }

    fun showSnackbarWithUndo(msg: String, action: UndoableAction) {
        lastUndoableAction = action
        _activeToastNotification.value = msg
        _snackbarMessage.value = SnackbarMessage(text = msg, canUndo = true)
    }

    fun performUndo() {
        val action = lastUndoableAction ?: return
        lastUndoableAction = null
        viewModelScope.launch {
            when (action) {
                is UndoableAction.ToggleGrocery -> {
                    repository.updateGrocery(action.previousItem)
                    showToast("Restored '${action.previousItem.name}'")
                }
                is UndoableAction.DeleteGrocery -> {
                    repository.insertGrocery(action.item)
                    showToast("Restored '${action.item.name}'")
                }
                is UndoableAction.ToggleChore -> {
                    repository.updateChore(action.previousItem)
                    showToast("Restored chore '${action.previousItem.title}'")
                }
                is UndoableAction.DeleteChore -> {
                    repository.insertChore(action.item)
                    showToast("Restored chore '${action.item.title}'")
                }
            }
            haptic.playTaskUpdatedHaptic()
            refreshHomeWidget()
        }
    }

    fun addGrocery(name: String, category: String = "General", assignedTo: String = "Anyone") {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertGrocery(
                GroceryItem(
                    name = name.trim(),
                    category = category,
                    assignedTo = assignedTo,
                    addedBy = "Me"
                )
            )
            haptic.playTaskUpdatedHaptic()
            refreshHomeWidget()
            showToast("Added '$name' to Grocery List")
        }
    }

    fun toggleGrocery(item: GroceryItem) {
        viewModelScope.launch {
            val nowCompleted = !item.isCompleted
            val updated = item.copy(
                isCompleted = nowCompleted,
                targetSection = if (nowCompleted) "PURCHASED" else "NEEDED"
            )
            repository.updateGrocery(updated)
            haptic.playTaskUpdatedHaptic()
            refreshHomeWidget()
            if (updated.isCompleted) {
                smartEngagementManager.recordSatisfyingAction()
            }
            showSnackbarWithUndo(
                if (updated.isCompleted) "Checked off '${item.name}'" else "Reopened '${item.name}'",
                UndoableAction.ToggleGrocery(item)
            )
        }
    }

    fun deleteGrocery(item: GroceryItem) {
        viewModelScope.launch {
            repository.deleteGrocery(item.id)
            haptic.playTaskUpdatedHaptic()
            refreshHomeWidget()
            showSnackbarWithUndo("Removed '${item.name}'", UndoableAction.DeleteGrocery(item))
        }
    }

    fun clearCompletedGroceries() {
        viewModelScope.launch {
            repository.clearCompletedGroceries()
            haptic.playTaskUpdatedHaptic()
            refreshHomeWidget()
            smartEngagementManager.recordSatisfyingAction()
            showToast("🧹 Cleared all completed items from Grocery List")
        }
    }

    fun setSelectedCategoryFilter(categoryId: Long?) {
        _selectedCategoryFilterId.value = categoryId
    }

    fun addTaskCategory(name: String, colorHex: String, iconName: String = "label") {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.insertTaskCategory(
                TaskCategory(
                    name = trimmed,
                    colorHex = colorHex,
                    iconName = iconName,
                    isDefault = false
                )
            )
            haptic.playTaskUpdatedHaptic()
            showToast("Created category '$trimmed'")
        }
    }

    fun deleteTaskCategory(category: TaskCategory) {
        if (category.isDefault) return
        viewModelScope.launch {
            if (_selectedCategoryFilterId.value == category.id) {
                _selectedCategoryFilterId.value = null
            }
            repository.deleteTaskCategory(category.id)
            haptic.playTaskUpdatedHaptic()
            showToast("Removed category '${category.name}'")
        }
    }

    fun assignChoreCategory(chore: ChoreItem, categoryId: Long?) {
        viewModelScope.launch {
            repository.updateChoreCategory(chore.id, categoryId)
            haptic.playTaskUpdatedHaptic()
            val catName = taskCategories.value.firstOrNull { it.id == categoryId }?.name ?: "Uncategorized"
            showToast("Tagged '${chore.title}' as $catName")
        }
    }

    fun addChore(
        title: String,
        assignedTo: String,
        points: Int = 15,
        priority: String = "Medium",
        categoryId: Long? = null,
        recurrence: String = "NONE",
        rotateAssignee: Boolean = false
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val resolvedCategoryId = categoryId ?: taskCategories.value.firstOrNull()?.id
            repository.insertChore(
                ChoreItem(
                    title = title.trim(),
                    assignedTo = assignedTo,
                    points = points,
                    priority = priority,
                    categoryId = resolvedCategoryId,
                    recurrence = recurrence,
                    rotateAssignee = rotateAssignee
                )
            )
            haptic.playTaskUpdatedHaptic()
            refreshHomeWidget()
            val catName = taskCategories.value.firstOrNull { it.id == resolvedCategoryId }?.name
            val catSuffix = if (catName != null) " • $catName" else ""
            val recurSuffix = when (recurrence) {
                "DAILY" -> " • Daily"
                "WEEKLY" -> " • Weekly"
                else -> ""
            }
            showToast("Added '${title.trim()}' [$priority$catSuffix$recurSuffix] for $assignedTo")
        }
    }

    fun toggleChore(item: ChoreItem) {
        viewModelScope.launch {
            val nowCompleted = !item.isCompleted
            val updated = item.copy(
                isCompleted = nowCompleted,
                statusStage = if (nowCompleted) "DONE" else "TODO",
                streakCount = if (nowCompleted) item.streakCount + 1 else (item.streakCount - 1).coerceAtLeast(0),
                lastCompletedAt = if (nowCompleted) System.currentTimeMillis() else item.lastCompletedAt
            )
            repository.updateChore(updated)
            haptic.playTaskUpdatedHaptic()
            refreshHomeWidget()
            if (updated.isCompleted) {
                smartEngagementManager.recordSatisfyingAction()
            }
            val action = if (updated.isCompleted) "completed" else "reopened"
            val streakNote = if (updated.isCompleted && updated.streakCount > 1) " (🔥${updated.streakCount} streak!)" else ""
            showSnackbarWithUndo(
                "${item.assignedTo} $action '${item.title}'$streakNote",
                UndoableAction.ToggleChore(item)
            )
        }
    }

    fun deleteChore(item: ChoreItem) {
        viewModelScope.launch {
            repository.deleteChore(item.id)
            haptic.playTaskUpdatedHaptic()
            refreshHomeWidget()
            showSnackbarWithUndo("Deleted chore '${item.title}'", UndoableAction.DeleteChore(item))
        }
    }

    fun commitSmartCapture(result: SmartCaptureResult) {
        if (result.isEmpty) return
        viewModelScope.launch {
            result.groceries.forEach { g ->
                repository.insertGrocery(
                    GroceryItem(
                        name = g.name,
                        category = g.category,
                        assignedTo = "Anyone",
                        addedBy = "Smart Capture"
                    )
                )
            }
            result.tasks.forEach { t ->
                val resolvedCatId = t.categoryId ?: taskCategories.value.firstOrNull()?.id
                repository.insertChore(
                    ChoreItem(
                        title = t.title,
                        assignedTo = t.assignedTo,
                        points = if (t.priority == "High") 20 else 15,
                        priority = t.priority,
                        categoryId = resolvedCatId,
                        recurrence = t.recurrence,
                        rotateAssignee = t.rotateAssignee
                    )
                )
            }
            haptic.playSyncPulseHaptic()
            refreshHomeWidget()
            smartEngagementManager.recordSatisfyingAction()
            val parts = buildList {
                if (result.groceries.isNotEmpty()) add("${result.groceries.size} grocery")
                if (result.tasks.isNotEmpty()) add("${result.tasks.size} task")
            }
            showToast("✨ Smart Capture added ${parts.joinToString(" & ")} item(s)!")
        }
    }

    fun rotateRecurringTasksNow() {
        viewModelScope.launch {
            val rotated = repository.processRecurringTaskResets(forceAllRecurring = true)
            haptic.playSyncPulseHaptic()
            refreshHomeWidget()
            if (rotated > 0) {
                showToast("🔄 Rotated & refreshed $rotated recurring task${if (rotated == 1) "" else "s"}!")
            } else {
                showToast("No recurring tasks to rotate yet — mark a task Daily or Weekly.")
            }
        }
    }

    fun updateRewardGoal(title: String, targetPoints: Int) {
        val cleanTitle = title.trim().ifBlank { "Friday Pizza & Movie Night" }
        val cleanPoints = targetPoints.coerceIn(10, 10000)
        _rewardGoalTitle.value = cleanTitle
        _rewardGoalPoints.value = cleanPoints
        prefs.edit()
            .putString("reward_goal_title", cleanTitle)
            .putInt("reward_goal_points", cleanPoints)
            .apply()
        haptic.playTaskUpdatedHaptic()
        showToast("🏆 Updated Family Goal: $cleanTitle ($cleanPoints pts)")
    }

    fun addMissingRecipeIngredients(recipeTitle: String, missingIngredients: List<String>) {
        val cleanIngredients = missingIngredients.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanIngredients.isEmpty()) {
            showToast("🎉 You already have every ingredient for '$recipeTitle'!")
            return
        }
        viewModelScope.launch {
            val existingNames = groceries.value.map { it.name.trim().lowercase() }.toSet()
            var addedCount = 0
            cleanIngredients.forEach { clean ->
                if (clean.lowercase() !in existingNames) {
                    repository.insertGrocery(
                        GroceryItem(
                            name = clean,
                            category = "Recipe: $recipeTitle",
                            assignedTo = "Anyone",
                            addedBy = "Pantry Matcher"
                        )
                    )
                    addedCount++
                }
            }
            haptic.playTaskUpdatedHaptic()
            refreshHomeWidget()
            if (addedCount > 0) {
                showToast("🛒 Added $addedCount missing ingredient${if (addedCount == 1) "" else "s"} for '$recipeTitle'")
            } else {
                showToast("🛒 All ingredients for '$recipeTitle' are already on your list!")
            }
        }
    }

    fun updateHomeKey(newKey: String) {
        val sanitized = newKey.trim().uppercase()
        if (sanitized.length < 4) {
            showToast("Home Key must be at least 4 characters.")
            return
        }
        _homeKey.value = sanitized
        prefs.edit().putString("home_key", sanitized).apply()
        p2pSyncService.updateHomeKey(sanitized)
        haptic.playSyncPulseHaptic()
        showToast("🔑 Paired to Home Key: $sanitized")
    }

    fun generateNewHomeKey() {
        val code = (1000..9999).random()
        val suffixes = listOf("HEARTH", "HOMESTEAD", "LANTERN", "NEST", "HAVEN", "GROVE")
        val freshKey = "KIN-$code-${suffixes.random()}"
        updateHomeKey(freshKey)
    }

    fun broadcastVoiceNote(author: String, noteText: String, durationSeconds: Int) {
        val safeDuration = durationSeconds.coerceAtLeast(0)
        val mins = safeDuration / 60
        val secs = safeDuration % 60
        val durationStr = String.format(java.util.Locale.US, "%d:%02d", mins, secs)
        val text = "🎙️ Voice Memo ($durationStr) - \"${noteText.ifBlank { "Recorded Quick Audio Memo" }}\""
        blastNote(author = author, text = text, isEmergency = false)
        p2pSyncService.broadcastDinnerBellSignal("Voice Note from $author")
        smartEngagementManager.recordSatisfyingAction()
    }

    fun blastNote(author: String, text: String, drawingPathsJson: String = "", isEmergency: Boolean = false) {
        if (text.isBlank() && drawingPathsJson.isBlank()) return
        viewModelScope.launch {
            repository.insertNote(
                ScribbleNote(
                    author = author,
                    textNote = text.trim(),
                    drawingPathsJson = drawingPathsJson,
                    isEmergency = isEmergency
                )
            )
            if (isEmergency) {
                haptic.playCallParentsHaptic()
            } else {
                haptic.playNoteReceivedHaptic()
            }
            val prefix = if (isEmergency) "🚨 EMERGENCY NOTE BLAST" else "📌 NOTE BLAST"
            val displayMsg = if (text.isNotBlank()) "\"$text\"" else "Drawing Memo"
            showToast("$prefix from $author: $displayMsg")
        }
    }

    fun deleteNote(note: ScribbleNote) {
        viewModelScope.launch {
            repository.deleteNote(note.id)
            haptic.playTaskUpdatedHaptic()
        }
    }

    fun toggleRecipeToWeek(recipe: Recipe) {
        viewModelScope.launch {
            val updated = recipe.copy(isAddedToWeek = !recipe.isAddedToWeek)
            repository.updateRecipe(updated)
            haptic.playTaskUpdatedHaptic()
            if (updated.isAddedToWeek) {
                val existingNames = groceries.value.map { it.name.trim().lowercase() }.toMutableSet()
                var addedCount = 0
                recipe.ingredientsCSV.split(",").forEach { ingr ->
                    val cleanName = ingr.trim()
                    if (cleanName.isNotEmpty() && existingNames.add(cleanName.lowercase())) {
                        repository.insertGrocery(
                            GroceryItem(
                                name = cleanName,
                                category = "Recipe: ${recipe.title}",
                                assignedTo = "Anyone",
                                addedBy = "Kitchen Recipe"
                            )
                        )
                        addedCount++
                    }
                }
                refreshHomeWidget()
                val suffix = if (addedCount > 0) " & $addedCount new ingredient(s) to Groceries!" else "!"
                showToast("Added '${recipe.title}' to Dinner Menu$suffix")
            } else {
                showToast("Removed '${recipe.title}' from Dinner Menu")
            }
        }
    }

    fun updateMemberStatus(member: FamilyMember, newEmoji: String, newLocation: String) {
        viewModelScope.launch {
            val updated = member.copy(statusEmoji = newEmoji, locationLabel = newLocation)
            repository.updateMember(updated)
            haptic.playTaskUpdatedHaptic()
            showToast("Homing update: ${member.name} is now $newEmoji $newLocation")
        }
    }

    fun moveChoreStage(chore: ChoreItem, newStage: String) {
        viewModelScope.launch {
            val isCompleted = newStage == "DONE" || newStage == "COMPLETED"
            repository.updateChoreStage(chore.id, newStage, isCompleted)
            haptic.playTaskUpdatedHaptic()
            refreshHomeWidget()
            showToast("Moved chore '${chore.title}' -> $newStage")
        }
    }

    fun moveGrocerySection(item: GroceryItem, newSection: String) {
        viewModelScope.launch {
            val isCompleted = newSection == "PURCHASED"
            repository.updateGrocerySection(item.id, newSection, isCompleted)
            haptic.playTaskUpdatedHaptic()
            refreshHomeWidget()
            showToast("Moved grocery '${item.name}' -> $newSection")
        }
    }

    fun setChoreDragging(chore: ChoreItem, isDragging: Boolean) {
        viewModelScope.launch {
            repository.updateChore(chore.copy(isDragging = isDragging))
        }
    }

    fun setGroceryDragging(item: GroceryItem, isDragging: Boolean) {
        viewModelScope.launch {
            repository.updateGrocery(item.copy(isDragging = isDragging))
        }
    }

    fun exportHouseholdBackup(uri: Uri, pin: String? = null) {
        viewModelScope.launch {
            runCatching {
                val snapshot = repository.exportBackupSnapshot()
                val plainJson = HouseholdBackupManager.serialize(snapshot)
                val payload = if (!pin.isNullOrBlank()) {
                    withContext(Dispatchers.Default) {
                        BackupEncryptionManager.encryptJson(plainJson, pin)
                    }
                } else {
                    plainJson
                }
                withContext(Dispatchers.IO) {
                    HouseholdBackupManager.writeJsonToUri(getApplication(), uri, payload)
                }
            }.onSuccess {
                haptic.playSyncPulseHaptic()
                val label = if (!pin.isNullOrBlank()) "AES-256 encrypted backup" else "local JSON backup"
                showToast("Exported $label safely (no cloud needed).")
            }.onFailure { error ->
                showToast("Backup export failed: ${error.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun importHouseholdBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    HouseholdBackupManager.readJsonFromUri(getApplication(), uri)
                }
            }.onSuccess { raw ->
                if (BackupEncryptionManager.isEncryptedBackup(raw)) {
                    _pendingEncryptedBackupRaw.value = raw
                } else {
                    restoreFromPlainBackupJson(raw)
                }
            }.onFailure { error ->
                showToast("Restore failed: ${error.localizedMessage ?: "Unable to read file"}")
            }
        }
    }

    fun decryptAndRestorePendingBackup(pin: String) {
        val encryptedRaw = _pendingEncryptedBackupRaw.value ?: return
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.Default) {
                    BackupEncryptionManager.decryptJson(encryptedRaw, pin)
                }
            }.onSuccess { plainJson ->
                _pendingEncryptedBackupRaw.value = null
                restoreFromPlainBackupJson(plainJson)
            }.onFailure { error ->
                showToast(error.localizedMessage ?: "Incorrect Household PIN.")
            }
        }
    }

    fun cancelPendingEncryptedRestore() {
        _pendingEncryptedBackupRaw.value = null
    }

    private suspend fun restoreFromPlainBackupJson(json: String) {
        runCatching {
            val snapshot = HouseholdBackupManager.deserialize(json)
            repository.restoreBackupSnapshot(snapshot)
            snapshot
        }.onSuccess { restored ->
            haptic.playSyncPulseHaptic()
            refreshHomeWidget()
            val totalItems = restored.groceries.size + restored.chores.size + restored.recipes.size + restored.notes.size
            showToast("Restored backup: ${restored.members.size} members & $totalItems household items.")
        }.onFailure { error ->
            showToast("Restore failed: ${error.localizedMessage ?: "Invalid backup file"}")
        }
    }
}
