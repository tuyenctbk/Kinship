package com.example.ui.views

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.TimeOfDay
import com.example.ui.theme.*
import com.example.util.dpadFocusHighlight
import com.example.util.dpadListItemFocus
import com.example.util.translate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketPulseView(
    timeOfDay: TimeOfDay,
    groceries: List<GroceryItem>,
    events: List<FamilyEvent>,
    recipes: List<Recipe>,
    members: List<FamilyMember>,
    chores: List<ChoreItem>,
    isKidSafeMode: Boolean,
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
    var showUpdateHomingDialog by remember { mutableStateOf(false) }
    var selectedMemberForHoming by remember { mutableStateOf<FamilyMember?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            text = "THE POCKET PULSE",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze
                        )
                        Text(
                            text = "Rapid checks & instant updates for interstitial moments.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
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
                                text = "QUICK " + translate("grocery_radar").uppercase(),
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
                                    text = translate("clear_done"),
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
                            text = "No grocery items listed.",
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
                                            true
                                        } else false
                                    }
                                )

                                SwipeToDismissBox(
                                    state = dismissState,
                                    backgroundContent = {
                                        val bg = if (item.isCompleted) Color(0xFFEF4444) else KinshipSage
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(bg, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Icon(
                                                imageVector = if (item.isCompleted) Icons.Default.Delete else Icons.Default.Check,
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
                KidSafeQuickView(
                    chores = chores.filter { it.assignedTo == "Maya" || it.assignedTo == "Leo" }
                )
            }
        }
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
                            text = "NEXT MOVE WIDGET",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = when (timeOfDay) {
                                TimeOfDay.MORNING -> "Morning Schedule & Next Appointment"
                                TimeOfDay.AFTERNOON -> "Afternoon Grocery Radar"
                                TimeOfDay.EVENING -> "Evening Dinner Menu"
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
                            text = timeOfDay.name,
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
                    val nextEvent = events.firstOrNull() ?: FamilyEvent(
                        title = "No morning appointments",
                        timeLabel = "Rest of Morning",
                        memberName = "Family",
                        dayOfWeek = "Today"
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
                            text = "✅ Grocery list is fully complete!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KinshipSageDark
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Top 3 Household Needed Items:",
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
                                            text = "For ${item.assignedTo}",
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
                                    text = "TONIGHT'S DINNER MENU",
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
                                    text = "Prep time: ${activeRecipe?.prepTime ?: "25 mins"}",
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
                            text = "HOMING FEATURE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KinshipSageDark,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Privacy-Safe Status Radar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = "Tap to update",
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
                                    color = Color(android.graphics.Color.parseColor(member.colorHex.ifEmpty { "#3F51B5" })),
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
                text = "QUICK-ACTION OVERLAYS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = HearthWarmBronze,
                letterSpacing = 1.sp
            )
            Text(
                text = "Instant Household Broadcasts",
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
                        Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(text = "Blast Note", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                        Text(text = "+ Grocery", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                        Text(text = "Dinner Bell", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun KidSafeQuickView(
    chores: List<ChoreItem>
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
                    text = "Kid-Safe Mode Active",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF78350F)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Showing simplified list for Maya & Leo. No external links or ads.",
                fontSize = 12.sp,
                color = Color(0xFF92400E)
            )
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
    var selectedAuthor by remember { mutableStateOf(members.firstOrNull()?.name ?: "Mom") }
    var noteText by remember { mutableStateOf("") }
    var isEmergency by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Blast Note to Household", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Select Sender:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    members.forEach { m ->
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
                    label = { Text("Note message (e.g. 'Left keys on counter!')") },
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
                        text = "High Priority / Emergency Alert",
                        color = if (isEmergency) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isEmergency) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(selectedAuthor, noteText, isEmergency) },
                colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze),
                modifier = Modifier.dpadFocusHighlight()
            ) {
                Text("Blast Note")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.dpadFocusHighlight()
            ) {
                Text("Cancel")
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
        title = { Text("Add Grocery Item", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = groceryName,
                onValueChange = { groceryName = it },
                label = { Text("Item Name (e.g., 'Almond Milk')") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onAdd(groceryName) },
                colors = ButtonDefaults.buttonColors(containerColor = KinshipSageDark),
                modifier = Modifier.dpadFocusHighlight()
            ) {
                Text("Add to List")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.dpadFocusHighlight()
            ) {
                Text("Cancel")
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
    var selectedEmoji by remember { mutableStateOf(member.statusEmoji) }
    var locationText by remember { mutableStateOf(member.locationLabel) }

    val emojis = listOf("📍", "🏠", "🏃", "🏫", "🛒", "🚗", "💼")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Location Status: ${member.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Select Status Icon:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    emojis.forEach { e ->
                        Surface(
                            shape = CircleShape,
                            color = if (selectedEmoji == e) HearthWarmGold else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(36.dp)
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
                    label = { Text("Location / Status Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedEmoji, locationText) },
                colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze),
                modifier = Modifier.dpadFocusHighlight()
            ) {
                Text("Save Status")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.dpadFocusHighlight()
            ) { Text("Cancel") }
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
    var selectedAuthor by remember { mutableStateOf(members.firstOrNull()?.name ?: "Mom") }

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
            containerColor = if (isRecording) Color(0xFFFEF2F2) else MaterialTheme.colorScheme.surface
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
                            text = "QUICK VOICE NOTE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isRecording) Color(0xFFDC2626) else HearthWarmBronze,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (isRecording) "Recording Audio Clip..." else "Broadcast Audio Memo to Kitchen",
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
                        Text(
                            text = "REC 0:${if (recordTimeSeconds < 10) "0" else ""}$recordTimeSeconds",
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
                    Text("Record Quick Voice Note", fontWeight = FontWeight.Bold)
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

                Text("Select Sender:", style = MaterialTheme.typography.labelSmall)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    members.forEach { m ->
                        FilterChip(
                            selected = selectedAuthor == m.name,
                            onClick = { selectedAuthor = m.name },
                            label = { Text(m.name, fontSize = 11.sp) },
                            modifier = Modifier.height(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = voiceMessageText,
                    onValueChange = { voiceMessageText = it },
                    placeholder = { Text("Add audio message caption (e.g. 'Defrost chicken')", fontSize = 12.sp) },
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
                        Text("Cancel")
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
                        Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Broadcast to Kitchen", fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                Text("Quick Voice Note Input", fontWeight = FontWeight.Bold, fontSize = 18.sp)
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
                Text("Close")
            }
        }
    )
}
