package com.example.ui.views

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.*
import com.example.ui.TimeOfDay
import com.example.ui.components.AssignCategoryDialog
import com.example.ui.components.CreateCategoryDialog
import com.example.ui.components.FamilyLeaderboardCard
import com.example.ui.components.SmartCaptureCard
import com.example.ui.components.TaskCategoryBadge
import com.example.ui.components.TaskCategoryFilterBar
import com.example.ui.components.TaskCategorySelectorRow
import com.example.ui.components.safeParseColor
import com.example.ui.theme.*
import com.example.util.SmartCaptureResult
import com.example.util.dpadFocusHighlight
import com.example.util.dpadListItemFocus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketPulseView(
    timeOfDay: TimeOfDay,
    groceries: List<GroceryItem>,
    events: List<FamilyEvent>,
    recipes: List<Recipe>,
    members: List<FamilyMember>,
    chores: List<ChoreItem>,
    taskCategories: List<TaskCategory> = emptyList(),
    selectedCategoryFilterId: Long? = null,
    isKidSafeMode: Boolean,
    rewardGoalTitle: String = "Friday Pizza & Movie Night",
    rewardGoalPoints: Int = 100,
    onSelectCategoryFilter: (Long?) -> Unit = {},
    onAddTaskCategory: (name: String, colorHex: String, iconName: String) -> Unit = { _, _, _ -> },
    onAddChore: (title: String, assignedTo: String, priority: String, categoryId: Long?, recurrence: String, rotateAssignee: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onAssignChoreCategory: (ChoreItem, Long?) -> Unit = { _, _ -> },
    onCommitSmartCapture: (SmartCaptureResult) -> Unit = {},
    onUpdateRewardGoal: (title: String, targetPoints: Int) -> Unit = { _, _ -> },
    onRotateRecurring: () -> Unit = {},
    onAddGrocery: (String) -> Unit,
    onToggleGrocery: (GroceryItem) -> Unit,
    onClearCompletedGroceries: () -> Unit = {},
    onToggleChore: (ChoreItem) -> Unit = {},
    onBlastNote: (author: String, text: String, isEmergency: Boolean) -> Unit,
    onUpdateMemberStatus: (FamilyMember, String, String) -> Unit,
    onTriggerDinnerBell: () -> Unit,
    onBroadcastVoiceNote: (author: String, noteText: String, durationSeconds: Int) -> Unit = { _, _, _ -> }
) {
    var showBlastNoteDialog by remember { mutableStateOf(false) }
    var showQuickAddGroceryDialog by remember { mutableStateOf(false) }
    var showQuickAddTaskDialog by remember { mutableStateOf(false) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var choreForCategoryAssignment by remember { mutableStateOf<ChoreItem?>(null) }
    var showUpdateHomingDialog by remember { mutableStateOf(false) }
    var selectedMemberForHoming by remember { mutableStateOf<FamilyMember?>(null) }

    val categoryMap = remember(taskCategories) { taskCategories.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Title: The Pocket Pulse
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = HearthWarmBronze.copy(alpha = 0.08f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Smartphone,
                        contentDescription = null,
                        tint = HearthWarmBronze,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.pocket_pulse_header),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze
                        )
                        Text(
                            text = stringResource(R.string.pocket_pulse_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 0.5 On-Device Smart Quick-Capture (Voice + Natural Language, $0 API cost)
        item {
            SmartCaptureCard(
                members = members,
                categories = taskCategories,
                onCommitCapture = onCommitSmartCapture
            )
        }

        // 1. "Next Move" Widget (Small/Medium - Time of day dynamic)
        item {
            NextMoveWidget(
                timeOfDay = timeOfDay,
                events = events,
                groceries = groceries,
                recipes = recipes,
                onToggleGrocery = onToggleGrocery
            )
        }

        // 1.5 Household Tasks with Color-Coded Category Badges
        item {
            PocketTasksCard(
                chores = chores,
                categories = taskCategories,
                categoryMap = categoryMap,
                selectedCategoryId = selectedCategoryFilterId,
                onSelectCategoryFilter = onSelectCategoryFilter,
                onToggleChore = onToggleChore,
                onCategoryBadgeClick = { chore -> choreForCategoryAssignment = chore },
                onAddTaskClick = { showQuickAddTaskDialog = true },
                onAddCategoryClick = { showCreateCategoryDialog = true }
            )
        }

        // 1.75 Weekly Family Streaks, Leaderboard & Reward Goal
        item {
            FamilyLeaderboardCard(
                members = members,
                chores = chores,
                rewardGoalTitle = rewardGoalTitle,
                rewardGoalPoints = rewardGoalPoints,
                onUpdateRewardGoal = onUpdateRewardGoal,
                onRotateRecurring = onRotateRecurring
            )
        }

        // 2. The "Homing" Widget (Privacy-Safe Location Status)
        item {
            HomingWidget(
                members = members,
                onMemberClick = { member ->
                    selectedMemberForHoming = member
                    showUpdateHomingDialog = true
                }
            )
        }

        // 3. Quick-Action Overlays
        item {
            QuickActionsWidget(
                onBlastNoteClick = { showBlastNoteDialog = true },
                onAddGroceryClick = { showQuickAddGroceryDialog = true },
                onPingDinnerClick = onTriggerDinnerBell
            )
        }

        // 3.5 Quick Voice Note Broadcast Widget
        item {
            QuickVoiceNoteWidget(
                members = members,
                onBroadcastVoiceNote = onBroadcastVoiceNote
            )
        }

        // 4. Pocket Quick Grocery List with Swipe-to-Dismiss & Clear
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pocket_grocery_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = null,
                                tint = KinshipSageDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.grocery_radar).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = KinshipSageDark
                            )
                        }

                        if (groceries.any { it.isCompleted }) {
                            TextButton(
                                onClick = onClearCompletedGroceries,
                                modifier = Modifier.testTag("pocket_clear_completed_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CleaningServices,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = KinshipSageDark
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.clear_done),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KinshipSageDark
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (groceries.isEmpty()) {
                        Text(
                            text = stringResource(R.string.no_groceries_listed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            groceries.forEach { item ->
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { dismissValue ->
                                        if (dismissValue != SwipeToDismissBoxValue.Settled) {
                                            onToggleGrocery(item)
                                        }
                                        false
                                    }
                                )

                                SwipeToDismissBox(
                                    state = dismissState,
                                    backgroundContent = {
                                        val bg = if (item.isCompleted) HearthWarmBronze else KinshipSage
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(bg, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Icon(
                                                imageVector = if (item.isCompleted) Icons.AutoMirrored.Filled.Undo else Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                        }
                                    }
                                ) {
                                    Surface(
                                        color = if (item.isCompleted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .dpadListItemFocus(onItemClick = { onToggleGrocery(item) })
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = item.isCompleted,
                                                onCheckedChange = { onToggleGrocery(item) }
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = item.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Kid-Safe Chores Card (If Kid-Safe Mode is Enabled)
        if (isKidSafeMode) {
            item {
                val kidNames = remember(members) {
                    val kidKeywords = listOf("kid", "child", "daughter", "son", "teen", "minor")
                    members.filter { m -> kidKeywords.any { m.role.lowercase().contains(it) } }
                        .map { it.name.lowercase() }
                        .toSet()
                        .ifEmpty { setOf("maya", "leo") }
                }
                KidSafeQuickView(
                    chores = chores.filter { it.assignedTo.lowercase() in kidNames },
                    categoryMap = categoryMap,
                    onToggleChore = onToggleChore
                )
            }
        }
    }

    // Dialog: Quick Add Task with Category Picker & Recurrence
    if (showQuickAddTaskDialog) {
        QuickAddTaskDialog(
            members = members,
            categories = taskCategories,
            initialCategoryId = selectedCategoryFilterId ?: taskCategories.firstOrNull()?.id,
            onDismiss = { showQuickAddTaskDialog = false },
            onCreateNewCategory = {
                showQuickAddTaskDialog = false
                showCreateCategoryDialog = true
            },
            onAdd = { title, assignee, priority, categoryId, recurrence, rotateAssignee ->
                onAddChore(title, assignee, priority, categoryId, recurrence, rotateAssignee)
                showQuickAddTaskDialog = false
            }
        )
    }

    // Dialog: Create Custom Task Category
    if (showCreateCategoryDialog) {
        CreateCategoryDialog(
            onDismiss = { showCreateCategoryDialog = false },
            onCreate = { name, colorHex, iconName ->
                onAddTaskCategory(name, colorHex, iconName)
                showCreateCategoryDialog = false
            }
        )
    }

    // Dialog: Reassign Category on Tap of Badge
    choreForCategoryAssignment?.let { targetChore ->
        AssignCategoryDialog(
            taskTitle = targetChore.title,
            currentCategoryId = targetChore.categoryId,
            categories = taskCategories,
            onDismiss = { choreForCategoryAssignment = null },
            onSelectCategory = { newCatId ->
                onAssignChoreCategory(targetChore, newCatId)
                choreForCategoryAssignment = null
            },
            onCreateNewClick = {
                choreForCategoryAssignment = null
                showCreateCategoryDialog = true
            }
        )
    }

    // Dialog: Blast Note to Kitchen Tablet
    if (showBlastNoteDialog) {
        BlastNoteDialog(
            members = members,
            onDismiss = { showBlastNoteDialog = false },
            onSend = { author, text, isEmergency ->
                onBlastNote(author, text, isEmergency)
                showBlastNoteDialog = false
            }
        )
    }

    // Dialog: Quick Add Grocery
    if (showQuickAddGroceryDialog) {
        QuickAddGroceryDialog(
            onDismiss = { showQuickAddGroceryDialog = false },
            onAdd = { name ->
                onAddGrocery(name)
                showQuickAddGroceryDialog = false
            }
        )
    }

    // Dialog: Update Homing Status
    if (showUpdateHomingDialog && selectedMemberForHoming != null) {
        UpdateHomingDialog(
            member = selectedMemberForHoming!!,
            onDismiss = { showUpdateHomingDialog = false },
            onSave = { emoji, location ->
                onUpdateMemberStatus(selectedMemberForHoming!!, emoji, location)
                showUpdateHomingDialog = false
            }
        )
    }
}

@Composable
fun NextMoveWidget(
    timeOfDay: TimeOfDay,
    events: List<FamilyEvent>,
    groceries: List<GroceryItem>,
    recipes: List<Recipe>,
    onToggleGrocery: (GroceryItem) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("next_move_widget"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = HearthWarmGold.copy(alpha = 0.2f),
                        shape = CircleShape,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = when (timeOfDay) {
                                    TimeOfDay.MORNING -> "🌅"
                                    TimeOfDay.AFTERNOON -> "🛒"
                                    TimeOfDay.EVENING -> "🍽️"
                                },
                                fontSize = 18.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.next_move_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = when (timeOfDay) {
                                TimeOfDay.MORNING -> stringResource(R.string.next_move_morning)
                                TimeOfDay.AFTERNOON -> stringResource(R.string.next_move_afternoon)
                                TimeOfDay.EVENING -> stringResource(R.string.next_move_evening)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                AssistChip(
                    onClick = {},
                    label = {
                        Text(
                            text = when (timeOfDay) {
                                TimeOfDay.MORNING -> stringResource(R.string.time_morning)
                                TimeOfDay.AFTERNOON -> stringResource(R.string.time_afternoon)
                                TimeOfDay.EVENING -> stringResource(R.string.time_evening)
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic Content depending on TimeOfDay
            when (timeOfDay) {
                TimeOfDay.MORNING -> {
                    val emptyEventTitle = stringResource(R.string.no_morning_events)
                    val emptyEventTime = stringResource(R.string.rest_of_morning)
                    val nextEvent = events.firstOrNull() ?: FamilyEvent(
                        title = emptyEventTitle,
                        timeLabel = emptyEventTime,
                        memberName = stringResource(R.string.app_name),
                        dayOfWeek = ""
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Event,
                                contentDescription = null,
                                tint = HearthWarmBronze,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${nextEvent.timeLabel} • ${nextEvent.memberName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HearthWarmBronze,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = nextEvent.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                TimeOfDay.AFTERNOON -> {
                    val pendingGroceries = groceries.filter { !it.isCompleted }.take(3)
                    if (pendingGroceries.isEmpty()) {
                        Text(
                            text = "✅ " + stringResource(R.string.groceries_all_complete),
                            style = MaterialTheme.typography.bodyMedium,
                            color = KinshipSageDark
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.top_needed_items),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            pendingGroceries.forEach { item ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleGrocery(item) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = item.isCompleted,
                                            onCheckedChange = { onToggleGrocery(item) }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = stringResource(R.string.for_member_fmt, item.assignedTo),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                TimeOfDay.EVENING -> {
                    val activeRecipe = recipes.firstOrNull { it.isAddedToWeek } ?: recipes.firstOrNull()
                    Surface(
                        color = HearthAmberLight,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DinnerDining,
                                contentDescription = null,
                                tint = HearthWarmBronze,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.tonights_dinner_menu),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HearthWarmBronze,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = activeRecipe?.title ?: "Homemade Pasta",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF78350F)
                                )
                                Text(
                                    text = stringResource(R.string.prep_time_fmt, activeRecipe?.prepTime ?: "25 mins"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomingWidget(
    members: List<FamilyMember>,
    onMemberClick: (FamilyMember) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("homing_widget"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = KinshipSage,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.homing_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KinshipSageDark,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = stringResource(R.string.homing_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.tap_to_update),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                members.forEach { member ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMemberClick(member) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = safeParseColor(member.colorHex, Color(0xFF3F51B5)),
                                    shape = CircleShape,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = member.name.take(1),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = member.role,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${member.statusEmoji} ${member.locationLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit status",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickActionsWidget(
    onBlastNoteClick: () -> Unit,
    onAddGroceryClick: () -> Unit,
    onPingDinnerClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_actions_widget"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.quick_actions_label),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = HearthWarmBronze,
                letterSpacing = 1.sp
            )
            Text(
                text = stringResource(R.string.quick_actions_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Action 1: Blast Note
                Button(
                    onClick = onBlastNoteClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HearthWarmBronze,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("blast_note_button")
                        .dpadFocusHighlight()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(text = stringResource(R.string.btn_blast_note), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                // Action 2: Add Grocery
                Button(
                    onClick = onAddGroceryClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KinshipSageDark,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("quick_add_grocery_button")
                        .dpadFocusHighlight()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(text = stringResource(R.string.btn_add_grocery_short), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                // Action 3: Ping for Dinner
                Button(
                    onClick = onPingDinnerClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HearthWarmGold,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("ping_dinner_button")
                        .dpadFocusHighlight()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(text = stringResource(R.string.dinner_bell), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun PocketTasksCard(
    chores: List<ChoreItem>,
    categories: List<TaskCategory>,
    categoryMap: Map<Long, TaskCategory>,
    selectedCategoryId: Long?,
    onSelectCategoryFilter: (Long?) -> Unit,
    onToggleChore: (ChoreItem) -> Unit,
    onCategoryBadgeClick: (ChoreItem) -> Unit,
    onAddTaskClick: () -> Unit,
    onAddCategoryClick: () -> Unit
) {
    val visibleChores = remember(chores, selectedCategoryId) {
        if (selectedCategoryId == null) chores else chores.filter { it.categoryId == selectedCategoryId }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pocket_tasks_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.TaskAlt,
                        contentDescription = null,
                        tint = HearthWarmBronze,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.household_tasks),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze
                        )
                        Text(
                            text = stringResource(R.string.tasks_pending_hint_fmt, visibleChores.count { !it.isCompleted }),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onAddTaskClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("pocket_add_task_button")
                        .dpadFocusHighlight()
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = stringResource(R.string.btn_add_task), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.btn_task), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (categories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                TaskCategoryFilterBar(
                    categories = categories,
                    selectedCategoryId = selectedCategoryId,
                    onSelectCategory = onSelectCategoryFilter,
                    onAddCategoryClick = onAddCategoryClick
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (visibleChores.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (selectedCategoryId == null) {
                            stringResource(R.string.all_tasks_complete)
                        } else {
                            stringResource(R.string.no_tasks_in_category)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleChores.take(6).forEach { chore ->
                        val cat = chore.categoryId?.let { categoryMap[it] }
                        Surface(
                            color = if (chore.isCompleted) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .dpadListItemFocus(onItemClick = { onToggleChore(chore) })
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = chore.isCompleted,
                                    onCheckedChange = { onToggleChore(chore) }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chore.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (chore.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (chore.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TaskCategoryBadge(
                                            category = cat,
                                            onClick = { onCategoryBadgeClick(chore) }
                                        )
                                        val dailyStr = stringResource(R.string.repeat_daily)
                                        val weeklyStr = stringResource(R.string.repeat_weekly)
                                        val ptsStr = stringResource(R.string.pts_fmt, chore.points)
                                        val metaSuffix = buildString {
                                            append("${chore.assignedTo} • +$ptsStr")
                                            if (chore.recurrence == "DAILY") append(" • 🔁 $dailyStr")
                                            else if (chore.recurrence == "WEEKLY") append(" • 📅 $weeklyStr")
                                            if (chore.rotateAssignee) append(" 🔄")
                                            if (chore.streakCount > 0) append(" • 🔥${chore.streakCount}")
                                        }
                                        Text(
                                            text = metaSuffix,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickAddTaskDialog(
    members: List<FamilyMember>,
    categories: List<TaskCategory>,
    initialCategoryId: Long?,
    onDismiss: () -> Unit,
    onCreateNewCategory: () -> Unit,
    onAdd: (title: String, assignee: String, priority: String, categoryId: Long?, recurrence: String, rotateAssignee: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedAssignee by remember(members) { mutableStateOf(members.firstOrNull()?.name ?: "Maya") }
    var selectedPriority by remember { mutableStateOf("Medium") }
    var selectedCategoryId by remember(categories, initialCategoryId) {
        mutableStateOf(initialCategoryId ?: categories.firstOrNull()?.id)
    }
    var selectedRecurrence by remember { mutableStateOf("NONE") }
    var rotateAssignee by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.AddTask, contentDescription = null, tint = HearthWarmBronze)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.add_task_title), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.task_name_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_task_input")
                )

                Text(stringResource(R.string.category_label), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                TaskCategorySelectorRow(
                    categories = categories,
                    selectedCategoryId = selectedCategoryId,
                    onSelectCategory = { selectedCategoryId = it },
                    onAddCategoryClick = onCreateNewCategory
                )

                Text(stringResource(R.string.assign_to_label), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(members) { m ->
                        FilterChip(
                            selected = selectedAssignee == m.name,
                            onClick = { selectedAssignee = m.name },
                            label = { Text(m.name, fontSize = 11.sp) }
                        )
                    }
                }

                Text(stringResource(R.string.priority), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("High", "Medium", "Low")) { p ->
                        val pLabel = when (p) {
                            "High" -> stringResource(R.string.high)
                            "Medium" -> stringResource(R.string.medium)
                            else -> stringResource(R.string.low)
                        }
                        FilterChip(
                            selected = selectedPriority == p,
                            onClick = { selectedPriority = p },
                            label = { Text(pLabel, fontSize = 11.sp) }
                        )
                    }
                }

                Text(stringResource(R.string.repeat_schedule_label), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("NONE", "DAILY", "WEEKLY")) { key ->
                        val label = when (key) {
                            "DAILY" -> stringResource(R.string.repeat_daily)
                            "WEEKLY" -> stringResource(R.string.repeat_weekly)
                            else -> stringResource(R.string.repeat_once)
                        }
                        FilterChip(
                            selected = selectedRecurrence == key,
                            onClick = {
                                selectedRecurrence = key
                                if (key == "NONE") rotateAssignee = false
                            },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                if (selectedRecurrence != "NONE") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.auto_rotate_title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.auto_rotate_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = rotateAssignee,
                            onCheckedChange = { rotateAssignee = it }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onAdd(
                            title.trim(),
                            selectedAssignee,
                            selectedPriority,
                            selectedCategoryId,
                            selectedRecurrence,
                            rotateAssignee
                        )
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze),
                modifier = Modifier
                    .testTag("confirm_quick_add_task_button")
                    .dpadFocusHighlight()
            ) {
                Text(stringResource(R.string.btn_add_task), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
        }
    )
}

@Composable
fun KidSafeQuickView(
    chores: List<ChoreItem>,
    categoryMap: Map<Long, TaskCategory> = emptyMap(),
    onToggleChore: (ChoreItem) -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFEF3C7)
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.ChildCare, contentDescription = null, tint = HearthWarmBronze)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.kid_safe_active),
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF78350F)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.kid_safe_desc_short),
                fontSize = 12.sp,
                color = Color(0xFF92400E)
            )
            if (chores.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    chores.take(4).forEach { chore ->
                        Surface(
                            color = Color.White.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleChore(chore) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = chore.isCompleted,
                                    onCheckedChange = { onToggleChore(chore) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chore.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E293B)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TaskCategoryBadge(category = chore.categoryId?.let { categoryMap[it] })
                                        Text(
                                            text = "${chore.assignedTo} • +${chore.points}⭐",
                                            fontSize = 10.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Dialog Component for Blast Note
@Composable
fun BlastNoteDialog(
    members: List<FamilyMember>,
    onDismiss: () -> Unit,
    onSend: (author: String, text: String, isEmergency: Boolean) -> Unit
) {
    var selectedAuthor by remember(members) { mutableStateOf(members.firstOrNull()?.name ?: "Mom") }
    var noteText by remember { mutableStateOf("") }
    var isEmergency by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.blast_note_title), fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.select_sender), style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(members) { m ->
                        FilterChip(
                            selected = selectedAuthor == m.name,
                            onClick = { selectedAuthor = m.name },
                            label = { Text(m.name) }
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(stringResource(R.string.note_message_label)) },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { isEmergency = !isEmergency }
                ) {
                    Checkbox(
                        checked = isEmergency,
                        onCheckedChange = { isEmergency = it }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.emergency_alert_label),
                        color = if (isEmergency) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isEmergency) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(selectedAuthor, noteText, isEmergency) },
                enabled = noteText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze),
                modifier = Modifier.dpadFocusHighlight()
            ) {
                Text(stringResource(R.string.btn_blast_note))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.dpadFocusHighlight()
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

// Dialog Component for Quick Add Grocery
@Composable
fun QuickAddGroceryDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String) -> Unit
) {
    var groceryName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_grocery_title), fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = groceryName,
                onValueChange = { groceryName = it },
                label = { Text(stringResource(R.string.grocery_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onAdd(groceryName) },
                enabled = groceryName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = KinshipSageDark),
                modifier = Modifier.dpadFocusHighlight()
            ) {
                Text(stringResource(R.string.btn_add_to_list))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.dpadFocusHighlight()
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

// Dialog Component for Update Homing Status
@Composable
fun UpdateHomingDialog(
    member: FamilyMember,
    onDismiss: () -> Unit,
    onSave: (emoji: String, location: String) -> Unit
) {
    var selectedEmoji by remember(member.id) { mutableStateOf(member.statusEmoji) }
    var locationText by remember(member.id) { mutableStateOf(member.locationLabel) }

    val emojis = listOf("📍", "🏠", "🏃", "🏫", "🛒", "🚗", "💼")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_location_title_fmt, member.name), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.select_status_icon), style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(emojis) { e ->
                        Surface(
                            shape = CircleShape,
                            color = if (selectedEmoji == e) HearthWarmGold else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(40.dp)
                                .dpadFocusHighlight(shape = CircleShape)
                                .clickable { selectedEmoji = e }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(e, fontSize = 18.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = locationText,
                    onValueChange = { locationText = it },
                    label = { Text(stringResource(R.string.location_label_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedEmoji, locationText.trim()) },
                enabled = locationText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze),
                modifier = Modifier.dpadFocusHighlight()
            ) {
                Text(stringResource(R.string.btn_save_status))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.dpadFocusHighlight()
            ) { Text(stringResource(R.string.btn_cancel)) }
        }
    )
}

@Composable
fun QuickVoiceNoteWidget(
    members: List<FamilyMember>,
    onBroadcastVoiceNote: (author: String, noteText: String, durationSeconds: Int) -> Unit
) {
    var isRecording by remember { mutableStateOf(false) }
    var recordTimeSeconds by remember { mutableIntStateOf(0) }
    var voiceMessageText by remember { mutableStateOf("") }
    var selectedAuthor by remember(members) { mutableStateOf(members.firstOrNull()?.name ?: "Mom") }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordTimeSeconds = 0
            while (isRecording) {
                kotlinx.coroutines.delay(1000L)
                recordTimeSeconds += 1
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_voice_note_widget"),
        colors = CardDefaults.cardColors(
            containerColor = if (isRecording) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        tint = if (isRecording) Color(0xFFEF4444) else HearthWarmBronze,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.quick_voice_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isRecording) Color(0xFFDC2626) else HearthWarmBronze,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (isRecording) stringResource(R.string.recording_audio) else stringResource(R.string.broadcast_audio_memo),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (isRecording) {
                    Surface(
                        color = Color(0xFFEF4444),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        val recMins = recordTimeSeconds / 60
                        val recSecs = recordTimeSeconds % 60
                        Text(
                            text = String.format(java.util.Locale.US, "REC %d:%02d", recMins, recSecs),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!isRecording) {
                Button(
                    onClick = { isRecording = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("record_voice_note_button")
                        .dpadFocusHighlight()
                ) {
                    Icon(imageVector = Icons.Default.Mic, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.record_voice_note), fontWeight = FontWeight.Bold)
                }
            } else {
                // Waveform animation simulation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bars = listOf(12, 24, 32, 18, 28, 36, 20, 30, 16, 26, 10, 22)
                    bars.forEachIndexed { idx, baseHeight ->
                        val animHeight = (baseHeight + (recordTimeSeconds * (idx + 1) % 15)).dp
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(animHeight)
                                .background(Color(0xFFEF4444), RoundedCornerShape(3.dp))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(stringResource(R.string.select_sender), style = MaterialTheme.typography.labelSmall)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    items(members) { m ->
                        FilterChip(
                            selected = selectedAuthor == m.name,
                            onClick = { selectedAuthor = m.name },
                            label = { Text(m.name, fontSize = 11.sp) },
                            modifier = Modifier.height(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = voiceMessageText,
                    onValueChange = { voiceMessageText = it },
                    placeholder = { Text(stringResource(R.string.voice_caption_hint), fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            isRecording = false
                            recordTimeSeconds = 0
                        },
                        modifier = Modifier
                            .weight(1f)
                            .dpadFocusHighlight()
                    ) {
                        Text(stringResource(R.string.btn_cancel))
                    }

                    Button(
                        onClick = {
                            onBroadcastVoiceNote(selectedAuthor, voiceMessageText, recordTimeSeconds)
                            isRecording = false
                            voiceMessageText = ""
                            recordTimeSeconds = 0
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HearthWarmBronze,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("broadcast_voice_note_button")
                            .dpadFocusHighlight()
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.broadcast), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickVoiceNoteDialog(
    members: List<FamilyMember>,
    onDismiss: () -> Unit,
    onBroadcastVoiceNote: (author: String, noteText: String, durationSeconds: Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Mic, contentDescription = null, tint = HearthWarmBronze)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.quick_voice), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                QuickVoiceNoteWidget(
                    members = members,
                    onBroadcastVoiceNote = { author, text, duration ->
                        onBroadcastVoiceNote(author, text, duration)
                        onDismiss()
                    }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.dpadFocusHighlight()
            ) {
                Text(stringResource(R.string.btn_close))
            }
        }
    )
}
