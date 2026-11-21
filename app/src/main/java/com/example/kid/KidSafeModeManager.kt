package com.example.kid

import com.example.data.ChoreItem
import com.example.util.HapticFeedbackUtility
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class KidSafeFeature {
    SETTINGS,
    DELETE_ITEM,
    MANAGE_FAMILY,
    RECIPE_IMPORT,
    EXTERNAL_LINKS,
    ADMIN_PANEL,
    GROCERY_FINANCES
}

class KidSafeModeManager {

    private val _isKidSafeMode = MutableStateFlow(false)
    val isKidSafeMode: StateFlow<Boolean> = _isKidSafeMode.asStateFlow()

    private val _selectedChildName = MutableStateFlow("Maya")
    val selectedChildName: StateFlow<String> = _selectedChildName.asStateFlow()

    private val _parentAlertTriggered = MutableStateFlow<String?>(null)
    val parentAlertTriggered: StateFlow<String?> = _parentAlertTriggered.asStateFlow()

    fun toggleKidSafeMode(enabled: Boolean) {
        _isKidSafeMode.value = enabled
    }

    fun setSelectedChild(name: String) {
        _selectedChildName.value = name
    }

    /**
     * Identifies whether a household member role represents a child/minor profile
     * (e.g. "Kid", "Child", "Daughter (12)", "Son (8)", "Teen").
     */
    fun isKidRole(role: String): Boolean {
        val lower = role.trim().lowercase()
        return listOf("kid", "child", "daughter", "son", "teen", "minor").any { lower.contains(it) }
    }

    /**
     * Filters chores to show ONLY specific assignments for the selected child.
     */
    fun filterChoresForKid(allChores: List<ChoreItem>, childName: String): List<ChoreItem> {
        return allChores.filter { chore ->
            chore.assignedTo.equals(childName, ignoreCase = true) ||
            chore.assignedTo.equals("Kids", ignoreCase = true) ||
            chore.assignedTo.equals("Anyone", ignoreCase = true)
        }
    }

    /**
     * Checks if a specific feature is permitted in Kid-Safe Mode.
     */
    fun isFeatureAllowed(feature: KidSafeFeature): Boolean {
        if (!_isKidSafeMode.value) return true
        return when (feature) {
            KidSafeFeature.SETTINGS,
            KidSafeFeature.DELETE_ITEM,
            KidSafeFeature.MANAGE_FAMILY,
            KidSafeFeature.RECIPE_IMPORT,
            KidSafeFeature.EXTERNAL_LINKS,
            KidSafeFeature.ADMIN_PANEL,
            KidSafeFeature.GROCERY_FINANCES -> false
        }
    }

    /**
     * Triggers the 'Call Parents' action with haptic feedback & alert event.
     */
    fun triggerCallParents(haptic: HapticFeedbackUtility, childName: String = _selectedChildName.value) {
        haptic.playCallParentsHaptic()
        _parentAlertTriggered.value = "Parent notification sent by $childName! 🚨"
    }

    fun clearParentAlert() {
        _parentAlertTriggered.value = null
    }
}
