package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = HearthWarmGold,
    onPrimary = Color(0xFF1D140F),
    primaryContainer = Color(0xFF3E2A14),
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = KinshipSage,
    onSecondary = Color(0xFF042F22),
    secondaryContainer = Color(0xFF0E3A2C),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = AccentTerracotta,
    onTertiary = Color.White,
    background = Color(0xFF15100D),
    onBackground = Color(0xFFF7F2EC),
    surface = Color(0xFF211915),
    onSurface = Color(0xFFF7F2EC),
    surfaceVariant = Color(0xFF322721),
    onSurfaceVariant = Color(0xFFD1C3B8),
    outline = Color(0xFF56453A)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFB45309),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF451A03),
    secondary = KinshipSageDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = AccentTerracotta,
    onTertiary = Color.White,
    background = ParchmentLight,
    onBackground = Color(0xFF1C1510),
    surface = ParchmentSurface,
    onSurface = Color(0xFF1C1510),
    surfaceVariant = Color(0xFFF2ECE4),
    onSurfaceVariant = Color(0xFF5C4E43),
    outline = Color(0xFFD7C8B8)
)

@Composable
fun KinshipTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(
        LocalHighDensitySpacing provides HighDensitySpacing()
    ) {
        MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
    }
}
