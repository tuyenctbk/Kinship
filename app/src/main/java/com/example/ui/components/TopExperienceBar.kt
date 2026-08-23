package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppThemeMode
import com.example.ui.ExperienceMode
import com.example.ui.TimeOfDay
import com.example.ui.theme.HearthWarmBronze
import com.example.ui.theme.HearthWarmGold
import com.example.ui.theme.KinshipSage
import com.example.util.AppLanguage
import com.example.util.LocalIsTvDevice
import com.example.util.TranslationManager
import com.example.util.dpadFocusHighlight
import com.example.util.translate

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
    selectedLanguage: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    onQuickVoiceNote: () -> Unit = {}
) {
    var showLanguageDialog by remember { mutableStateOf(false) }

    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = selectedLanguage,
            onLanguageSelect = {
                onLanguageSelect(it)
                showLanguageDialog = false
            },
            onDismissRequest = { showLanguageDialog = false }
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val configuration = androidx.compose.ui.platform.LocalConfiguration.current
            val isMobile = configuration.screenWidthDp < 600

            if (isMobile) {
                // Mobile layout: 2 stacked rows for header controls to prevent crowding and clipping
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = HearthWarmBronze,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.HomeWork,
                                    contentDescription = "Kinship Hearth",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column {
                            Text(
                                text = translate("app_title"),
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
                                    text = "Kin-Sync Active",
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
                                .testTag("voice_enabled_indicator")
                                .dpadFocusHighlight()
                                .clickable { onQuickVoiceNote() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
                                    contentDescription = "Voice Enabled",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Voice",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // Language Selection Button
                        IconButton(
                            onClick = { showLanguageDialog = true },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("language_selector_button")
                                .dpadFocusHighlight()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "Select Language",
                                tint = HearthWarmBronze,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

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
                            .size(36.dp)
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
                            contentDescription = "Theme Mode: ${appThemeMode.name}",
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
                                text = if (isKidSafeMode) "${translate("kid_safe")} ON" else translate("kid_safe"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isKidSafeMode) Icons.Default.ChildCare else Icons.Default.ChildFriendly,
                                contentDescription = "Kid Safe Mode",
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KinshipSage,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .height(32.dp)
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
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("dinner_bell_button")
                            .dpadFocusHighlight()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = "Ring Dinner Bell",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = translate("dinner_bell"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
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
                        Surface(
                            color = HearthWarmBronze,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.HomeWork,
                                    contentDescription = "Kinship Hearth",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = translate("app_title"),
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
                                    text = if (LocalIsTvDevice.current) "Android TV Mode • Zero Ads • Private" else "Kin-Sync Active • Zero Ads • Private",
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
                                    contentDescription = "Voice Enabled",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Voice Ready",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Language Selection Button
                        IconButton(
                            onClick = { showLanguageDialog = true },
                            modifier = Modifier
                                .testTag("language_selector_button")
                                .dpadFocusHighlight()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "Select Language",
                                tint = HearthWarmBronze
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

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
                                contentDescription = "Theme Mode: ${appThemeMode.name}",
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
                                    text = if (isKidSafeMode) "${translate("kid_safe")} ON" else translate("kid_safe"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isKidSafeMode) Icons.Default.ChildCare else Icons.Default.ChildFriendly,
                                    contentDescription = "Kid Safe Mode",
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
                                contentDescription = "Ring Dinner Bell",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = translate("dinner_bell"),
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
                                Text("Pulse", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                                Text("Kitchen", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                                Text("Mural", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                                Text("Sync", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                                Text("📱 " + translate("pocket_pulse"))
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
                                Text("📟 " + translate("kitchen_command"))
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
                                Text("📺 " + translate("ambient_mural"))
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
                                Text("🔒 " + translate("kid_safe"))
                            }
                        },
                        modifier = Modifier
                            .testTag("tab_privacy_sync")
                            .dpadFocusHighlight()
                    )
                }
            }

            // Time of Day Simulation Bar (if in Pocket Pulse mode)
            if (currentMode == ExperienceMode.POCKET_PULSE) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Simulated Time:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row {
                        TimeOfDaySegmentButton(
                            label = "🌅 Morning",
                            isSelected = timeOfDay == TimeOfDay.MORNING,
                            onClick = { onTimeOfDayChange(TimeOfDay.MORNING) },
                            testTag = "time_morning"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        TimeOfDaySegmentButton(
                            label = "☀️ Afternoon",
                            isSelected = timeOfDay == TimeOfDay.AFTERNOON,
                            onClick = { onTimeOfDayChange(TimeOfDay.AFTERNOON) },
                            testTag = "time_afternoon"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        TimeOfDaySegmentButton(
                            label = "🌙 Evening",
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectionDialog(
    currentLanguage: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    onDismissRequest: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredLanguages = remember(searchQuery) {
        AppLanguage.values().filter {
            it.displayName.contains(searchQuery, ignoreCase = true) ||
            it.code.contains(searchQuery, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = "Select Language (60 supported)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search 60 languages...", fontSize = 13.sp) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        items(filteredLanguages) { lang ->
                            val isSelected = lang == currentLanguage
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .dpadFocusHighlight()
                                    .clickable { onLanguageSelect(lang) }
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Locale: ${lang.code}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Close")
            }
        }
    )
}

