package com.example.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * Standard Android Localization Helper.
 * Automatically resolves strings from res/values/strings.xml based on system locale / resources.
 */
val LocalAppLanguage = compositionLocalOf { "system" }

@Composable
fun translate(key: String): String {
    val context = LocalContext.current
    return try {
        val resourceId = context.resources.getIdentifier(key, "string", context.packageName)
        if (resourceId != 0) {
            context.getString(resourceId)
        } else {
            key.replace("_", " ").replaceFirstChar { it.uppercase() }
        }
    } catch (e: Exception) {
        key.replace("_", " ").replaceFirstChar { it.uppercase() }
    }
}
