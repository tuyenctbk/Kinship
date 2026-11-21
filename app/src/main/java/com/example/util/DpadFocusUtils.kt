package com.example.util

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HearthWarmGold
import kotlinx.coroutines.launch

/**
 * Composition Local indicating whether the current runtime environment is an Android TV device.
 */
val LocalIsTvDevice = staticCompositionLocalOf { false }

/**
 * Composition Local scale factor for 10-foot TV UI legibility (e.g., 1.2f for TV, 1.0f for phones/tablets).
 */
val LocalTvScaleFactor = staticCompositionLocalOf { 1.0f }

/**
 * Helper to determine if the device is running on Android TV or Leanback environment.
 */
fun Context.isTvDevice(): Boolean {
    val uiModeManager = getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    if (uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) {
        return true
    }
    return packageManager.hasSystemFeature("android.software.leanback") ||
           packageManager.hasSystemFeature("android.hardware.type.television")
}

/**
 * Responsive layout modifier that increases padding when running on an Android TV device
 * to ensure comfortable spacing for 10-foot UI viewing distance.
 */
@Composable
fun Modifier.tvResponsivePadding(
    defaultHorizontal: Dp = 16.dp,
    defaultVertical: Dp = 12.dp,
    tvHorizontalScale: Float = 1.4f,
    tvVerticalScale: Float = 1.3f
): Modifier {
    val isTv = LocalIsTvDevice.current
    val hPadding = if (isTv) defaultHorizontal * tvHorizontalScale else defaultHorizontal
    val vPadding = if (isTv) defaultVertical * tvVerticalScale else defaultVertical
    return this.padding(horizontal = hPadding, vertical = vPadding)
}

/**
 * Enhanced visual highlight for Android TV remote / D-Pad focus.
 * When an element receives focus via D-Pad navigation, this modifier
 * scales the component, adds a high-contrast glowing border, and optionally tints the background.
 */
@Composable
fun Modifier.dpadFocusHighlight(
    shape: Shape = RoundedCornerShape(12.dp),
    focusColor: Color = HearthWarmGold,
    borderWidth: Dp = 3.5.dp,
    scaleOnFocus: Float = 1.06f,
    focusedBackgroundColor: Color? = null,
    focusable: Boolean = false
): Modifier {
    var isFocused by remember { mutableStateOf(false) }
    val animatedScale by animateFloatAsState(
        targetValue = if (isFocused) scaleOnFocus else 1.0f,
        animationSpec = tween(durationMillis = 150),
        label = "dpadFocusScale"
    )

    var modifier = this
        .onFocusChanged { isFocused = it.isFocused }

    if (focusable) {
        modifier = modifier.focusable()
    }

    modifier = modifier.scale(animatedScale)

    if (isFocused && focusedBackgroundColor != null) {
        modifier = modifier.background(focusedBackgroundColor, shape)
    }

    return if (isFocused) {
        modifier.border(
            width = borderWidth,
            color = focusColor,
            shape = shape
        )
    } else {
        modifier
    }
}

/**
 * D-Pad list item navigation logic for LazyColumn / LazyRow list components.
 * Automatically triggers smooth bringIntoView scrolling when focused via D-pad remote control.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.dpadListItemFocus(
    shape: Shape = RoundedCornerShape(12.dp),
    onItemClick: (() -> Unit)? = null
): Modifier = composed {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    var isFocused by remember { mutableStateOf(false) }

    val animatedScale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1.0f,
        animationSpec = tween(durationMillis = 120),
        label = "listItemFocusScale"
    )

    val baseModifier = if (onItemClick != null) {
        this.clickable(onClick = onItemClick)
    } else {
        this.focusable()
    }

    baseModifier
        .bringIntoViewRequester(bringIntoViewRequester)
        .onFocusChanged { focusState ->
            isFocused = focusState.isFocused
            if (focusState.isFocused) {
                coroutineScope.launch {
                    bringIntoViewRequester.bringIntoView()
                }
            }
        }
        .scale(animatedScale)
        .let { mod ->
            if (isFocused) {
                mod.border(
                    width = 3.dp,
                    color = HearthWarmGold,
                    shape = shape
                )
            } else {
                mod
            }
        }
        .onKeyEvent { keyEvent ->
            if (onItemClick != null && keyEvent.type == KeyEventType.KeyUp) {
                when (keyEvent.key) {
                    Key.DirectionCenter, Key.Enter -> {
                        onItemClick()
                        true
                    }
                    else -> false
                }
            } else {
                false
            }
        }
}

/**
 * Clickable modifier tailored for Android TV D-Pad remote controls.
 * Ensures the element handles DPAD_CENTER / ENTER key events cleanly.
 */
fun Modifier.dpadClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    return this
        .clickable(enabled = enabled, onClick = onClick)
        .onKeyEvent { keyEvent ->
            if (enabled && keyEvent.type == KeyEventType.KeyUp) {
                when (keyEvent.key) {
                    Key.DirectionCenter, Key.Enter -> {
                        onClick()
                        true
                    }
                    else -> false
                }
            } else {
                false
            }
        }
}
