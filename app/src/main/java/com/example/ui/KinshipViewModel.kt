package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.kid.KidSafeModeManager
import com.example.service.DinnerBellService
import com.example.sync.KinP2PSyncService
import com.example.util.HapticFeedbackUtility
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

import com.example.util.SmartEngagementManager
import com.example.util.SmartEngagementPrompt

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
    data class ToggleGrocery(val item: GroceryItem) : UndoableAction()
    data class DeleteGrocery(val item: GroceryItem) : UndoableAction()
    data class ToggleChore(val item: ChoreItem) : UndoableAction()
    data class DeleteChore(val item: ChoreItem) : UndoableAction()
}

class KinshipViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: KinshipRepository
    val haptic: HapticFeedbackUtility
    val kidSafeManager: KidSafeModeManager
    val p2pSyncService: KinP2PSyncService
    val dinnerBellService: DinnerBellService
    val smartEngagementManager: SmartEngagementManager

    val groceries: StateFlow<List<GroceryItem>>
    val chores: StateFlow<List<ChoreItem>>
    val events: StateFlow<List<FamilyEvent>>
    val notes: StateFlow<List<ScribbleNote>>
    val recipes: StateFlow<List<Recipe>>
    val members: StateFlow<List<FamilyMember>>
    val smartPrompt: StateFlow<SmartEngagementPrompt?>

    private var lastUndoableAction: UndoableAction? = null
    private val _snackbarEvent = MutableStateFlow<Pair<String, Boolean>?>(null) // Message, canUndo
    val snackbarEvent: StateFlow<Pair<String, Boolean>?> = _snackbarEvent.asStateFlow()

    private val _experienceMode = MutableStateFlow(ExperienceMode.POCKET_PULSE)
    val experienceMode: StateFlow<ExperienceMode> = _experienceMode.asStateFlow()

    private val _timeOfDay = MutableStateFlow(TimeOfDay.MORNING)
    val timeOfDay: StateFlow<TimeOfDay> = _timeOfDay.asStateFlow()

    private val _appThemeMode = MutableStateFlow(AppThemeMode.LIGHT)
    val appThemeMode: StateFlow<AppThemeMode> = _appThemeMode.asStateFlow()

    private val _choreSortByPriority = MutableStateFlow(false)
    val choreSortByPriority: StateFlow<Boolean> = _choreSortByPriority.asStateFlow()

    val isDinnerBellActive: StateFlow<Boolean>

    private val _isKidSafeMode = MutableStateFlow(false)
    val isKidSafeMode: StateFlow<Boolean> = _isKidSafeMode.asStateFlow()

    private val _activeToastNotification = MutableStateFlow<String?>(null)
    val activeToastNotification: StateFlow<String?> = _activeToastNotification.asStateFlow()

    init {
        val db = KinshipDatabase.getDatabase(application)
        repository = KinshipRepository(db)
        haptic = HapticFeedbackUtility(application)
        kidSafeManager = KidSafeModeManager()
        p2pSyncService = KinP2PSyncService(application, repository)
        dinnerBellService = DinnerBellService(application, haptic)
        smartEngagementManager = SmartEngagementManager(application)
        smartEngagementManager.trackAppOpen()

        isDinnerBellActive = dinnerBellService.isDinnerBellActive
        smartPrompt = smartEngagementManager.currentPrompt

        p2pSyncService.onDinnerBellSignalReceived = { senderName ->
            dinnerBellService.triggerDinnerBell(senderName)
            showToast("🔔 DINNER BELL SIGNAL received from $senderName!")
        }

        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
        }

        p2pSyncService.startP2PService()

        groceries = repository.groceries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        chores = repository.chores.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        events = repository.events.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        notes = repository.notes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        recipes = repository.recipes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        members = repository.members.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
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

    fun setAppThemeMode(mode: AppThemeMode) {
        _appThemeMode.value = mode
        showToast("Theme set to ${mode.name} mode")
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

    fun showToast(msg: String) {
        _activeToastNotification.value = msg
    }

    fun clearToast() {
        _activeToastNotification.value = null
    }

    fun showSnackbarWithUndo(msg: String, action: UndoableAction) {
        lastUndoableAction = action
        _activeToastNotification.value = msg
    }

    fun performUndo() {
        val action = lastUndoableAction ?: return
        lastUndoableAction = null
        viewModelScope.launch {
            when (action) {
                is UndoableAction.ToggleGrocery -> {
                    val restored = action.item.copy(isCompleted = !action.item.isCompleted)
                    repository.updateGrocery(restored)
                    showToast("Restored '${action.item.name}'")
                }
                is UndoableAction.DeleteGrocery -> {
                    repository.insertGrocery(action.item)
                    showToast("Restored '${action.item.name}'")
                }
                is UndoableAction.ToggleChore -> {
                    val restored = action.item.copy(isCompleted = !action.item.isCompleted)
                    repository.updateChore(restored)
                    showToast("Restored chore '${action.item.title}'")
                }
                is UndoableAction.DeleteChore -> {
                    repository.insertChore(action.item)
                    showToast("Restored chore '${action.item.title}'")
                }
            }
            haptic.playTaskUpdatedHaptic()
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
            showToast("Added '$name' to Grocery List")
        }
    }

    fun toggleGrocery(item: GroceryItem) {
        viewModelScope.launch {
            val updated = item.copy(isCompleted = !item.isCompleted)
            repository.updateGrocery(updated)
            haptic.playTaskUpdatedHaptic()
            if (updated.isCompleted) {
                smartEngagementManager.recordSatisfyingAction()
            }
            showSnackbarWithUndo(
                if (updated.isCompleted) "Checked off '${item.name}'" else "Reopened '${item.name}'",
                UndoableAction.ToggleGrocery(updated)
            )
        }
    }

    fun deleteGrocery(item: GroceryItem) {
        viewModelScope.launch {
            repository.deleteGrocery(item.id)
            haptic.playTaskUpdatedHaptic()
            showSnackbarWithUndo("Removed '${item.name}'", UndoableAction.DeleteGrocery(item))
        }
    }

    fun clearCompletedGroceries() {
        viewModelScope.launch {
            repository.clearCompletedGroceries()
            haptic.playTaskUpdatedHaptic()
            smartEngagementManager.recordSatisfyingAction()
            showToast("🧹 Cleared all completed items from Grocery List")
        }
    }

    fun addChore(title: String, assignedTo: String, points: Int = 15, priority: String = "Medium") {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.insertChore(
                ChoreItem(
                    title = title.trim(),
                    assignedTo = assignedTo,
                    points = points,
                    priority = priority
                )
            )
            haptic.playTaskUpdatedHaptic()
            showToast("Assigned chore '$title' [$priority Priority] to $assignedTo")
        }
    }

    fun toggleChore(item: ChoreItem) {
        viewModelScope.launch {
            val updated = item.copy(isCompleted = !item.isCompleted)
            repository.updateChore(updated)
            haptic.playTaskUpdatedHaptic()
            if (updated.isCompleted) {
                smartEngagementManager.recordSatisfyingAction()
            }
            val action = if (updated.isCompleted) "completed" else "reopened"
            showSnackbarWithUndo(
                "${item.assignedTo} $action chore '${item.title}'!",
                UndoableAction.ToggleChore(updated)
            )
        }
    }

    fun deleteChore(item: ChoreItem) {
        viewModelScope.launch {
            repository.deleteChore(item.id)
            haptic.playTaskUpdatedHaptic()
            showSnackbarWithUndo("Deleted chore '${item.title}'", UndoableAction.DeleteChore(item))
        }
    }

    fun broadcastVoiceNote(author: String, noteText: String, durationSeconds: Int) {
        val durationStr = "0:${if (durationSeconds < 10) "0" else ""}$durationSeconds"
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
                recipe.ingredientsCSV.split(",").forEach { ingr ->
                    val cleanName = ingr.trim()
                    if (cleanName.isNotEmpty()) {
                        repository.insertGrocery(
                            GroceryItem(
                                name = cleanName,
                                category = "Recipe: ${recipe.title}",
                                assignedTo = "Anyone",
                                addedBy = "Kitchen Recipe"
                            )
                        )
                    }
                }
                showToast("Added '${recipe.title}' to Dinner Menu & ingredients to Groceries!")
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
            showToast("Moved chore '${chore.title}' -> $newStage")
        }
    }

    fun moveGrocerySection(item: GroceryItem, newSection: String) {
        viewModelScope.launch {
            val isCompleted = newSection == "PURCHASED"
            repository.updateGrocerySection(item.id, newSection, isCompleted)
            haptic.playTaskUpdatedHaptic()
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
}
