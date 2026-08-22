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
    primary = HighDensityContainerIce,
    secondary = HighDensityStatusGreen,
    tertiary = HighDensityPurpleTint,
    background = Color(0xFF0F172A),
    surface = Color(0xFF1E293B),
    surfaceVariant = Color(0xFF334155),
    primaryContainer = HighDensityPrimaryNavy,
    onPrimary = Color.Black,
    onSecondary = Color.White,
    onBackground = HighDensityBg,
    onSurface = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = HighDensityPrimaryNavy,
    secondary = HighDensityStatusGreen,
    tertiary = HighDensityPurpleTint,
    background = HighDensityBg,
    surface = HighDensitySurface,
    surfaceVariant = HighDensitySubSurface,
    primaryContainer = HighDensityContainerIce,
    onPrimaryContainer = HighDensityTextDark,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = HighDensityTextDark,
    onSurface = HighDensityTextDark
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


