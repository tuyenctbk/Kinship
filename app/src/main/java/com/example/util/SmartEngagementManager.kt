package com.example.util

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SmartPromptType {
    RATE_APP,
    SHARE_APP
}

data class SmartEngagementPrompt(
    val type: SmartPromptType,
    val title: String,
    val description: String,
    val positiveActionText: String,
    val negativeActionText: String
)

class SmartEngagementManager(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("smart_engagement_prefs", Context.MODE_PRIVATE)

    private val _currentPrompt = MutableStateFlow<SmartEngagementPrompt?>(null)
    val currentPrompt: StateFlow<SmartEngagementPrompt?> = _currentPrompt.asStateFlow()

    companion object {
        private const val KEY_ACTIONS_COMPLETED = "actions_completed_count"
        private const val KEY_APP_OPENS = "app_opens_count"
        private const val KEY_LAST_PROMPT_TIMESTAMP = "last_prompt_timestamp"
        private const val KEY_HAS_RATED = "has_rated_app"
        private const val KEY_HAS_SHARED = "has_shared_app"
        private const val KEY_DECLINED_RATE_COUNT = "declined_rate_count"
        private const val KEY_DECLINED_SHARE_COUNT = "declined_share_count"

        // Smart threshold milestones
        private const val MILESTONE_FIRST_RATE = 3   // Prompt rate after 3 meaningful accomplishments (e.g. chores/groceries checked/created)
        private const val MILESTONE_FIRST_SHARE = 6  // Prompt share after 6 meaningful accomplishments
        private const val MILESTONE_REPEAT_INTERVAL_HOURS = 18 // Avoid nagging, wait at least 18 hours between prompts
    }

    fun trackAppOpen() {
        val opens = prefs.getInt(KEY_APP_OPENS, 0) + 1
        prefs.edit().putInt(KEY_APP_OPENS, opens).apply()
    }

    /**
     * Call this when the user completes a satisfying milestone:
     * - Completes a chore
     * - Checks off a grocery item or clears completed list
     * - Sends a note blast or voice broadcast
     * - Triggers dinner bell
     */
    fun recordSatisfyingAction() {
        val count = prefs.getInt(KEY_ACTIONS_COMPLETED, 0) + 1
        prefs.edit().putInt(KEY_ACTIONS_COMPLETED, count).apply()

        evaluateAndTriggerPrompt(count)
    }

    private fun evaluateAndTriggerPrompt(actionCount: Int) {
        if (_currentPrompt.value != null) return // Already showing a prompt

        val hasRated = prefs.getBoolean(KEY_HAS_RATED, false)
        val hasShared = prefs.getBoolean(KEY_HAS_SHARED, false)
        val lastPromptTime = prefs.getLong(KEY_LAST_PROMPT_TIMESTAMP, 0L)
        val hoursSinceLastPrompt = (System.currentTimeMillis() - lastPromptTime) / (1000 * 60 * 60)

        if (lastPromptTime > 0 && hoursSinceLastPrompt < MILESTONE_REPEAT_INTERVAL_HOURS) {
            return
        }

        // Logic 1: Rate Prompt Priority (at milestone 3 or every 8 actions if not rated yet)
        if (!hasRated && (actionCount == MILESTONE_FIRST_RATE || (actionCount > MILESTONE_FIRST_RATE && actionCount % 8 == 0))) {
            val declinedCount = prefs.getInt(KEY_DECLINED_RATE_COUNT, 0)
            if (declinedCount < 3) {
                showRatePrompt()
                return
            }
        }

        // Logic 2: Share Prompt (at milestone 6 or every 10 actions if not shared yet)
        if (!hasShared && (actionCount == MILESTONE_FIRST_SHARE || (actionCount > MILESTONE_FIRST_SHARE && actionCount % 10 == 0))) {
            val declinedCount = prefs.getInt(KEY_DECLINED_SHARE_COUNT, 0)
            if (declinedCount < 3) {
                showSharePrompt()
                return
            }
        }
    }

    private fun showRatePrompt() {
        prefs.edit().putLong(KEY_LAST_PROMPT_TIMESTAMP, System.currentTimeMillis()).apply()
        _currentPrompt.value = SmartEngagementPrompt(
            type = SmartPromptType.RATE_APP,
            title = context.getString(com.example.R.string.rate_prompt_title),
            description = context.getString(com.example.R.string.rate_prompt_desc),
            positiveActionText = context.getString(com.example.R.string.rate_prompt_positive),
            negativeActionText = context.getString(com.example.R.string.rate_prompt_negative)
        )
    }

    private fun showSharePrompt() {
        prefs.edit().putLong(KEY_LAST_PROMPT_TIMESTAMP, System.currentTimeMillis()).apply()
        _currentPrompt.value = SmartEngagementPrompt(
            type = SmartPromptType.SHARE_APP,
            title = context.getString(com.example.R.string.share_prompt_title),
            description = context.getString(com.example.R.string.share_prompt_desc),
            positiveActionText = context.getString(com.example.R.string.share_prompt_positive),
            negativeActionText = context.getString(com.example.R.string.share_prompt_negative)
        )
    }

    fun onPositiveAction(prompt: SmartEngagementPrompt) {
        when (prompt.type) {
            SmartPromptType.RATE_APP -> {
                prefs.edit().putBoolean(KEY_HAS_RATED, true).apply()
                launchPlayStoreRating()
            }
            SmartPromptType.SHARE_APP -> {
                prefs.edit().putBoolean(KEY_HAS_SHARED, true).apply()
                launchAppShare()
            }
        }
        _currentPrompt.value = null
    }

    fun onDismissPrompt(prompt: SmartEngagementPrompt) {
        when (prompt.type) {
            SmartPromptType.RATE_APP -> {
                val current = prefs.getInt(KEY_DECLINED_RATE_COUNT, 0)
                prefs.edit().putInt(KEY_DECLINED_RATE_COUNT, current + 1).apply()
            }
            SmartPromptType.SHARE_APP -> {
                val current = prefs.getInt(KEY_DECLINED_SHARE_COUNT, 0)
                prefs.edit().putInt(KEY_DECLINED_SHARE_COUNT, current + 1).apply()
            }
        }
        _currentPrompt.value = null
    }

    fun launchPlayStoreRating() {
        val packageName = context.packageName
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            } catch (_: Exception) {
                // No Play Store or browser available (e.g. Android TV minimal environment)
            }
        }
    }

    fun launchAppShare() {
        try {
            val storeUrl = "https://play.google.com/store/apps/details?id=${context.packageName}"
            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(
                    Intent.EXTRA_TEXT,
                    context.getString(com.example.R.string.share_app_message, storeUrl)
                )
                type = "text/plain"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val shareIntent = Intent.createChooser(
                sendIntent,
                context.getString(com.example.R.string.share_app_chooser)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(shareIntent)
        } catch (_: Exception) {
            // Gracefully ignore when no share target exists
        }
    }
}
