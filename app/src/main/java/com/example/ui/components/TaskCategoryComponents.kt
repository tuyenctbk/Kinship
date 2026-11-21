package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.TaskCategory
import com.example.ui.theme.HearthWarmBronze
import com.example.util.dpadFocusHighlight

fun safeParseColor(hex: String?, fallback: Color = HearthWarmBronze): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(hex.trim()))
    }.getOrDefault(fallback)
}

fun categoryIconFor(iconName: String): ImageVector = when (iconName.lowercase()) {
    "cleaning_services" -> Icons.Default.CleaningServices
    "shopping_cart" -> Icons.Default.ShoppingCart
    "receipt_long" -> Icons.AutoMirrored.Filled.ReceiptLong
    "school" -> Icons.Default.School
    "pets" -> Icons.Default.Pets
    "build" -> Icons.Default.Build
    "local_hospital" -> Icons.Default.LocalHospital
    "directions_car" -> Icons.Default.DirectionsCar
    "favorite" -> Icons.Default.Favorite
    "event" -> Icons.Default.Event
    else -> Icons.AutoMirrored.Filled.Label
}

val CuratedCategorySwatches = listOf(
    "#B45309", // Hearth Amber
    "#15803D", // Forest Sage
    "#DC2626", // Crimson Bills
    "#2563EB", // Cobalt School
    "#7C3AED", // Violet Pets
    "#0F766E", // Deep Teal
    "#DB2777", // Berry Rose
    "#EA580C"  // Terracotta Orange
)

val CuratedCategoryIcons = listOf(
    "cleaning_services" to "Chores",
    "shopping_cart" to "Shop",
    "receipt_long" to "Bills",
    "school" to "School",
    "pets" to "Pets",
    "build" to "Home",
    "local_hospital" to "Health",
    "directions_car" to "Errands"
)

@Composable
fun TaskCategoryBadge(
    category: TaskCategory?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val label = category?.name ?: stringResource(R.string.cat_uncategorized)
    val baseColor = if (category != null) {
        safeParseColor(category.colorHex, HearthWarmBronze)
    } else {
        MaterialTheme.colorScheme.outline
    }
    val icon = categoryIconFor(category?.iconName ?: "label")
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.4f
    val contentTint = if (isDarkSurface) {
        // Lighten slightly on dark surfaces for crisp WCAG contrast
        Color(
            red = (baseColor.red + 0.35f).coerceAtMost(1f),
            green = (baseColor.green + 0.35f).coerceAtMost(1f),
            blue = (baseColor.blue + 0.35f).coerceAtMost(1f),
            alpha = 1f
        )
    } else {
        baseColor
    }

    val containerColor by animateColorAsState(
        targetValue = baseColor.copy(alpha = if (isDarkSurface) 0.24f else 0.13f),
        animationSpec = tween(220),
        label = "badgeContainer"
    )
    val borderColor by animateColorAsState(
        targetValue = baseColor.copy(alpha = if (isDarkSurface) 0.55f else 0.38f),
        animationSpec = tween(220),
        label = "badgeBorder"
    )

    val badgeShape = RoundedCornerShape(999.dp)
    val clickModifier = if (onClick != null) {
        modifier
            .clip(badgeShape)
            .clickable(onClick = onClick)
            .testTag("category_badge_${category?.id ?: "none"}")
    } else {
        modifier.testTag("category_badge_${category?.id ?: "none"}")
    }

    Surface(
        color = containerColor,
        shape = badgeShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = clickModifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(contentTint, CircleShape)
            )
            Icon(
                imageVector = icon,
                contentDescription = "Category: $label",
                tint = contentTint,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = contentTint,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TaskCategoryFilterBar(
    categories: List<TaskCategory>,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    onAddCategoryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("task_category_filter_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "cat_all") {
            val selected = selectedCategoryId == null
            FilterChip(
                selected = selected,
                onClick = { onSelectCategory(null) },
                label = {
                    Text(
                        text = stringResource(R.string.cat_all),
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = HearthWarmBronze,
                    selectedLabelColor = Color.White
                ),
                modifier = Modifier
                    .testTag("filter_category_all")
                    .dpadFocusHighlight()
            )
        }

        items(categories, key = { it.id }) { category ->
            val selected = selectedCategoryId == category.id
            val accent = safeParseColor(category.colorHex, HearthWarmBronze)
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.03f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "catChipScale"
            )
            FilterChip(
                selected = selected,
                onClick = { onSelectCategory(if (selected) null else category.id) },
                leadingIcon = {
                    Icon(
                        imageVector = categoryIconFor(category.iconName),
                        contentDescription = null,
                        tint = if (selected) Color.White else accent,
                        modifier = Modifier.size(14.dp)
                    )
                },
                label = {
                    Text(
                        text = category.name,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accent,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = accent.copy(alpha = 0.4f),
                    selectedBorderColor = accent
                ),
                modifier = Modifier
                    .scale(scale)
                    .testTag("filter_category_${category.name.lowercase().replace(" ", "_")}")
                    .dpadFocusHighlight()
            )
        }

        if (onAddCategoryClick != null) {
            item(key = "cat_add") {
                AssistChip(
                    onClick = onAddCategoryClick,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New Category",
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.cat_new),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier
                        .testTag("add_task_category_chip")
                        .dpadFocusHighlight()
                )
            }
        }
    }
}

@Composable
fun TaskCategorySelectorRow(
    categories: List<TaskCategory>,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    onAddCategoryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(categories, key = { it.id }) { category ->
            val selected = selectedCategoryId == category.id
            val accent = safeParseColor(category.colorHex, HearthWarmBronze)
            FilterChip(
                selected = selected,
                onClick = { onSelectCategory(category.id) },
                leadingIcon = {
                    Icon(
                        imageVector = categoryIconFor(category.iconName),
                        contentDescription = null,
                        tint = if (selected) Color.White else accent,
                        modifier = Modifier.size(14.dp)
                    )
                },
                label = {
                    Text(
                        text = category.name,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accent,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                ),
                modifier = Modifier
                    .testTag("select_category_${category.name.lowercase().replace(" ", "_")}")
                    .dpadFocusHighlight()
            )
        }
        if (onAddCategoryClick != null) {
            item(key = "selector_add") {
                AssistChip(
                    onClick = onAddCategoryClick,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Create Category",
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.cat_custom), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.dpadFocusHighlight()
                )
            }
        }
    }
}

@Composable
fun CreateCategoryDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, colorHex: String, iconName: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedColorHex by remember { mutableStateOf(CuratedCategorySwatches.first()) }
    var selectedIcon by remember { mutableStateOf(CuratedCategoryIcons.first().first) }

    val defaultPreviewName = stringResource(R.string.category_label)
    val previewCategory = remember(name, selectedColorHex, selectedIcon, defaultPreviewName) {
        TaskCategory(
            id = 0L,
            name = name.trim().ifEmpty { defaultPreviewName },
            colorHex = selectedColorHex,
            iconName = selectedIcon
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Category,
                    contentDescription = null,
                    tint = HearthWarmBronze
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.create_category_title), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Live color-coded badge preview
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.badge_preview_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TaskCategoryBadge(category = previewCategory)
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 20) name = it },
                    label = { Text(stringResource(R.string.category_name_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_category_name_input")
                )

                Text(
                    text = stringResource(R.string.badge_color_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(CuratedCategorySwatches) { hex ->
                        val swatchColor = safeParseColor(hex)
                        val isSelected = selectedColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.icon_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CuratedCategoryIcons) { (iconKey, iconLabel) ->
                        val isSelected = selectedIcon == iconKey
                        val accent = safeParseColor(selectedColorHex)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedIcon = iconKey },
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIconFor(iconKey),
                                    contentDescription = iconLabel,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(iconLabel, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name.trim(), selectedColorHex, selectedIcon)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = safeParseColor(selectedColorHex)),
                modifier = Modifier
                    .testTag("confirm_create_category_button")
                    .dpadFocusHighlight()
            ) {
                Text(stringResource(R.string.btn_create_category), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
fun AssignCategoryDialog(
    taskTitle: String,
    currentCategoryId: Long?,
    categories: List<TaskCategory>,
    onDismiss: () -> Unit,
    onSelectCategory: (Long?) -> Unit,
    onCreateNewClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = stringResource(R.string.assign_category_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = taskTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = cat.id == currentCategoryId
                    val accent = safeParseColor(cat.colorHex)
                    Surface(
                        onClick = { onSelectCategory(cat.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("assign_category_option_${cat.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TaskCategoryBadge(category = cat)
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Current category",
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onCreateNewClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_create_custom_category), fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_close))
            }
        }
    )
}
