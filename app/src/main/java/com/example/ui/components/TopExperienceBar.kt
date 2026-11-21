package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.AppThemeMode
import com.example.ui.ExperienceMode
import com.example.ui.TimeOfDay
import com.example.ui.theme.HearthWarmBronze
import com.example.ui.theme.HearthWarmGold
import com.example.ui.theme.KinshipSage
import com.example.util.LocalIsTvDevice
import com.example.util.dpadFocusHighlight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopExperienceBar(
    currentMode: ExperienceMode,
    onModeSelect: (ExperienceMode) -> Unit,
    timeOfDay: TimeOfDay,
    onTimeOfDayChange: (TimeOfDay) -> Unit,
    appThemeMode: AppThemeMode,
    onSetThemeMode: (AppThemeMode) -> Unit,
    isKidSafeMode: Boolean,
    onToggleKidSafe: () -> Unit,
    onTriggerDinnerBell: () -> Unit,
    onQuickVoiceNote: () -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 2.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            val isMobile = maxWidth < 600.dp

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (isMobile) {
                    // Mobile layout: 2 stacked rows for header controls to prevent crowding and clipping
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_kinship_app_icon_1795237824649),
                                contentDescription = stringResource(R.string.app_name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Column {
                                Text(
                                    text = stringResource(R.string.app_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(KinshipSage, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.kin_sync_active),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Compact 'Voice Enabled' Status Indicator
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, HearthWarmGold.copy(alpha = 0.8f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("voice_enabled_indicator")
                                    .dpadFocusHighlight()
                                    .clickable { onQuickVoiceNote() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val infiniteTransition = rememberInfiniteTransition(label = "micPulse")
                                    val alpha by infiniteTransition.animateFloat(
                                        initialValue = 0.4f,
                                        targetValue = 1.0f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(1000, easing = LinearEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "micAlpha"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(Color(0xFF22C55E).copy(alpha = alpha), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = stringResource(R.string.voice_ready),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.voice_short),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Theme Switcher Button
                        IconButton(
                            onClick = {
                                val nextMode = when (appThemeMode) {
                                    AppThemeMode.LIGHT -> AppThemeMode.DARK
                                    AppThemeMode.DARK -> AppThemeMode.SYSTEM
                                    AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
                                }
                                onSetThemeMode(nextMode)
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("theme_switch_button")
                                .dpadFocusHighlight()
                        ) {
                            val icon = when (appThemeMode) {
                                AppThemeMode.LIGHT -> Icons.Default.LightMode
                                AppThemeMode.DARK -> Icons.Default.DarkMode
                                AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = appThemeMode.name,
                                tint = HearthWarmGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Kid-Safe Toggle Chip
                        FilterChip(
                            selected = isKidSafeMode,
                            onClick = onToggleKidSafe,
                            label = {
                                Text(
                                    text = if (isKidSafeMode) {
                                        "${stringResource(R.string.kid_safe)} ${stringResource(R.string.on_suffix)}"
                                    } else {
                                        stringResource(R.string.kid_safe)
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isKidSafeMode) Icons.Default.ChildCare else Icons.Default.ChildFriendly,
                                    contentDescription = stringResource(R.string.kid_safe),
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KinshipSage,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("kid_safe_chip")
                                .dpadFocusHighlight()
                        )

                        // Dinner Bell Button
                        Button(
                            onClick = onTriggerDinnerBell,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HearthWarmGold,
                                contentColor = Color.Black
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("dinner_bell_button")
                                .dpadFocusHighlight()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restaurant,
                                contentDescription = stringResource(R.string.dinner_bell),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.dinner_bell),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    // Tablet/TV layout: Single Row for Header Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_kinship_app_icon_1795237824649),
                                contentDescription = stringResource(R.string.app_name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Text(
                                    text = stringResource(R.string.app_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(KinshipSage, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (LocalIsTvDevice.current) {
                                            stringResource(R.string.kin_sync_subtitle_tv)
                                        } else {
                                            stringResource(R.string.kin_sync_subtitle_desktop)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Subtle 'Voice Enabled' Status Indicator
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(16.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, HearthWarmGold.copy(alpha = 0.8f)),
                                modifier = Modifier
                                    .testTag("voice_enabled_indicator")
                                    .dpadFocusHighlight()
                                    .clickable { onQuickVoiceNote() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val infiniteTransition = rememberInfiniteTransition(label = "micPulse")
                                    val alpha by infiniteTransition.animateFloat(
                                        initialValue = 0.4f,
                                        targetValue = 1.0f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(1000, easing = LinearEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "micAlpha"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Color(0xFF22C55E).copy(alpha = alpha), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = stringResource(R.string.voice_ready),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.voice_ready),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Theme Switcher Button
                            IconButton(
                                onClick = {
                                    val nextMode = when (appThemeMode) {
                                        AppThemeMode.LIGHT -> AppThemeMode.DARK
                                        AppThemeMode.DARK -> AppThemeMode.SYSTEM
                                        AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
                                    }
                                    onSetThemeMode(nextMode)
                                },
                                modifier = Modifier
                                    .testTag("theme_switch_button")
                                    .dpadFocusHighlight()
                            ) {
                                val icon = when (appThemeMode) {
                                    AppThemeMode.LIGHT -> Icons.Default.LightMode
                                    AppThemeMode.DARK -> Icons.Default.DarkMode
                                    AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = appThemeMode.name,
                                    tint = HearthWarmGold
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            // Kid-Safe Toggle Chip
                            FilterChip(
                                selected = isKidSafeMode,
                                onClick = onToggleKidSafe,
                                label = {
                                    Text(
                                        text = if (isKidSafeMode) {
                                            "${stringResource(R.string.kid_safe)} ${stringResource(R.string.on_suffix)}"
                                        } else {
                                            stringResource(R.string.kid_safe)
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isKidSafeMode) Icons.Default.ChildCare else Icons.Default.ChildFriendly,
                                        contentDescription = stringResource(R.string.kid_safe),
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KinshipSage,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier
                                    .testTag("kid_safe_chip")
                                    .dpadFocusHighlight()
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            // Dinner Bell Button
                            Button(
                                onClick = onTriggerDinnerBell,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HearthWarmGold,
                                    contentColor = Color.Black
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .testTag("dinner_bell_button")
                                    .dpadFocusHighlight()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restaurant,
                                    contentDescription = stringResource(R.string.dinner_bell),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.dinner_bell),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Mode Selector Bar
                if (isMobile) {
                    TabRow(
                        selectedTabIndex = currentMode.ordinal,
                        divider = {},
                        containerColor = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Tab(
                            selected = currentMode == ExperienceMode.POCKET_PULSE,
                            onClick = { onModeSelect(ExperienceMode.POCKET_PULSE) },
                            text = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text("📱", fontSize = 16.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(stringResource(R.string.tab_pulse_short), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            },
                            modifier = Modifier
                                .testTag("tab_pocket_pulse")
                                .dpadFocusHighlight()
                        )
                        Tab(
                            selected = currentMode == ExperienceMode.KITCHEN_COMMAND,
                            onClick = { onModeSelect(ExperienceMode.KITCHEN_COMMAND) },
                            text = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text("📟", fontSize = 16.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(stringResource(R.string.tab_kitchen_short), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            },
                            modifier = Modifier
                                .testTag("tab_kitchen_command")
                                .dpadFocusHighlight()
                        )
                        Tab(
                            selected = currentMode == ExperienceMode.AMBIENT_MURAL,
                            onClick = { onModeSelect(ExperienceMode.AMBIENT_MURAL) },
                            text = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text("📺", fontSize = 16.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(stringResource(R.string.tab_mural_short), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            },
                            modifier = Modifier
                                .testTag("tab_ambient_mural")
                                .dpadFocusHighlight()
                        )
                        Tab(
                            selected = currentMode == ExperienceMode.PRIVACY_SYNC,
                            onClick = { onModeSelect(ExperienceMode.PRIVACY_SYNC) },
                            text = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text("🔒", fontSize = 16.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(stringResource(R.string.tab_sync_short), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            },
                            modifier = Modifier
                                .testTag("tab_privacy_sync")
                                .dpadFocusHighlight()
                        )
                    }
                } else {
                    ScrollableTabRow(
                        selectedTabIndex = currentMode.ordinal,
                        edgePadding = 0.dp,
                        divider = {},
                        containerColor = Color.Transparent
                    ) {
                        Tab(
                            selected = currentMode == ExperienceMode.POCKET_PULSE,
                            onClick = { onModeSelect(ExperienceMode.POCKET_PULSE) },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Smartphone, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("📱 " + stringResource(R.string.pocket_pulse))
                                }
                            },
                            modifier = Modifier
                                .testTag("tab_pocket_pulse")
                                .dpadFocusHighlight()
                        )
                        Tab(
                            selected = currentMode == ExperienceMode.KITCHEN_COMMAND,
                            onClick = { onModeSelect(ExperienceMode.KITCHEN_COMMAND) },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.TabletAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("📟 " + stringResource(R.string.kitchen_command))
                                }
                            },
                            modifier = Modifier
                                .testTag("tab_kitchen_command")
                                .dpadFocusHighlight()
                        )
                        Tab(
                            selected = currentMode == ExperienceMode.AMBIENT_MURAL,
                            onClick = { onModeSelect(ExperienceMode.AMBIENT_MURAL) },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Tv, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("📺 " + stringResource(R.string.ambient_mural))
                                }
                            },
                            modifier = Modifier
                                .testTag("tab_ambient_mural")
                                .dpadFocusHighlight()
                        )
                        Tab(
                            selected = currentMode == ExperienceMode.PRIVACY_SYNC,
                            onClick = { onModeSelect(ExperienceMode.PRIVACY_SYNC) },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("🔒 " + stringResource(R.string.privacy_sync))
                                }
                            },
                            modifier = Modifier
                                .testTag("tab_privacy_sync")
                                .dpadFocusHighlight()
                        )
                    }
                }

                // Time of Day Selector Bar (if in Pocket Pulse mode)
                if (currentMode == ExperienceMode.POCKET_PULSE) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                RoundedCornerShape(10.dp)
                            )
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.time_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TimeOfDaySegmentButton(
                            label = "🌅 " + stringResource(R.string.time_morning),
                            isSelected = timeOfDay == TimeOfDay.MORNING,
                            onClick = { onTimeOfDayChange(TimeOfDay.MORNING) },
                            testTag = "time_morning"
                        )
                        TimeOfDaySegmentButton(
                            label = "☀️ " + stringResource(R.string.time_afternoon),
                            isSelected = timeOfDay == TimeOfDay.AFTERNOON,
                            onClick = { onTimeOfDayChange(TimeOfDay.AFTERNOON) },
                            testTag = "time_afternoon"
                        )
                        TimeOfDaySegmentButton(
                            label = "🌙 " + stringResource(R.string.time_evening),
                            isSelected = timeOfDay == TimeOfDay.EVENING,
                            onClick = { onTimeOfDayChange(TimeOfDay.EVENING) },
                            testTag = "time_evening"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeOfDaySegmentButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = if (isSelected) HearthWarmBronze else Color.Transparent,
        contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}
