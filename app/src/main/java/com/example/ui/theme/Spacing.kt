package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class HighDensitySpacing(
    val extraSmall: Dp = 2.dp,
    val small: Dp = 4.dp,
    val compact: Dp = 6.dp,
    val medium: Dp = 8.dp,
    val cardPaddingDense: Dp = 10.dp,
    val large: Dp = 12.dp,
    val extraLarge: Dp = 16.dp,
    val sectionSpacing: Dp = 20.dp
)

val LocalHighDensitySpacing = staticCompositionLocalOf { HighDensitySpacing() }
