package com.example.ui.views

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.*
import com.example.util.dpadFocusHighlight
import com.example.util.dpadListItemFocus
import com.example.util.translate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitchenCommandView(
    groceries: List<GroceryItem>,
    chores: List<ChoreItem>,
    events: List<FamilyEvent>,
    notes: List<ScribbleNote>,
    recipes: List<Recipe>,
    members: List<FamilyMember>,
    choreSortByPriority: Boolean = false,
    onToggleChoreSortByPriority: () -> Unit = {},
    onAddGrocery: (String) -> Unit,
    onToggleGrocery: (GroceryItem) -> Unit,
    onDeleteGrocery: (GroceryItem) -> Unit,
    onClearCompletedGroceries: () -> Unit = {},
    onAddChore: (title: String, assignedTo: String, priority: String) -> Unit,
    onToggleChore: (ChoreItem) -> Unit,
    onDeleteChore: (ChoreItem) -> Unit,
    onAddScribbleNote: (author: String, text: String, isEmergency: Boolean) -> Unit,
    onDeleteScribbleNote: (ScribbleNote) -> Unit,
    onToggleRecipeToWeek: (Recipe) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0: Master Ledger, 1: Heatmap Calendar, 2: Scribble Wall, 3: Family Recipes

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Tablet Kitchen Command Banner
        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
        val isMobile = configuration.screenWidthDp < 600

        Card(
            colors = CardDefaults.cardColors(
                containerColor = HearthWarmGold.copy(alpha = 0.12f)
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isMobile) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.TabletAndroid,
                            contentDescription = null,
                            tint = HearthWarmBronze,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "KITCHEN COMMAND CENTER",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = HearthWarmBronze
                            )
                            Text(
                                text = "High-density family coordination hub",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Adaptive horizontal scrollable tabs for mobile
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = activeTab == 0,
                                onClick = { activeTab = 0 },
                                label = { Text(translate("chore_ledger"), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HearthWarmBronze,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = activeTab == 1,
                                onClick = { activeTab = 1 },
                                label = { Text(translate("ambient_mural"), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HearthWarmBronze,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = activeTab == 2,
                                onClick = { activeTab = 2 },
                                label = { Text(translate("scribble_board"), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HearthWarmBronze,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = activeTab == 3,
                                onClick = { activeTab = 3 },
                                label = { Text("Recipes", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HearthWarmBronze,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.TabletAndroid,
                            contentDescription = null,
                            tint = HearthWarmBronze,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "KITCHEN COMMAND CENTER",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = HearthWarmBronze
                            )
                            Text(
                                text = "High-density family coordination hub for docked counter displays.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Tab Switcher for Command Center
                    SingleChoiceSegmentedButtonRow {
                        SegmentedButton(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 4),
                            modifier = Modifier.testTag("tab_master_ledger")
                        ) {
                            Text(translate("chore_ledger"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        SegmentedButton(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4),
                            modifier = Modifier.testTag("tab_calendar_heatmap")
                        ) {
                            Text(translate("ambient_mural"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        SegmentedButton(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4),
                            modifier = Modifier.testTag("tab_scribble_wall")
                        ) {
                            Text(translate("scribble_board"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        SegmentedButton(
                            selected = activeTab == 3,
                            onClick = { activeTab = 3 },
                            shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4),
                            modifier = Modifier.testTag("tab_recipes")
                        ) {
                            Text("Recipes", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        var searchQuery by remember { mutableStateOf("") }

        // Search Bar for Kitchen Command Center
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(translate("search") + " chores & groceries...", fontSize = 13.sp) },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = HearthWarmBronze) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear Search", tint = Color.Gray)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HearthWarmBronze,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .testTag("kitchen_command_search_bar")
        )

        val filteredGroceries = remember(groceries, searchQuery) {
            if (searchQuery.isBlank()) groceries
            else groceries.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true) ||
                it.addedBy.contains(searchQuery, ignoreCase = true) ||
                it.assignedTo.contains(searchQuery, ignoreCase = true)
            }
        }

        val filteredChores = remember(chores, searchQuery) {
            if (searchQuery.isBlank()) chores
            else chores.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.assignedTo.contains(searchQuery, ignoreCase = true) ||
                it.priority.contains(searchQuery, ignoreCase = true) ||
                it.dayOfWeek.contains(searchQuery, ignoreCase = true)
            }
        }

        // Main Tab Content
        when (activeTab) {
            0 -> MasterCommandSplitLedger(
                groceries = filteredGroceries,
                chores = filteredChores,
                members = members,
                choreSortByPriority = choreSortByPriority,
                onToggleChoreSortByPriority = onToggleChoreSortByPriority,
                onAddGrocery = onAddGrocery,
                onToggleGrocery = onToggleGrocery,
                onDeleteGrocery = onDeleteGrocery,
                onClearCompletedGroceries = onClearCompletedGroceries,
                onAddChore = onAddChore,
                onToggleChore = onToggleChore,
                onDeleteChore = onDeleteChore
            )

            1 -> VisualCalendarHeatmap(events = events)

            2 -> ScribbleWallCanvas(
                notes = notes,
                onAddNote = onAddScribbleNote,
                onDeleteNote = onDeleteScribbleNote
            )

            3 -> RecipeToWeekIntegration(
                recipes = recipes,
                onToggleRecipeToWeek = onToggleRecipeToWeek
            )
        }
    }
}

// 1. MASTER COMMAND SPLIT LEDGER (Extra-Large split view: Groceries on Left, Chores on Right)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterCommandSplitLedger(
    groceries: List<GroceryItem>,
    chores: List<ChoreItem>,
    members: List<FamilyMember>,
    choreSortByPriority: Boolean = false,
    onToggleChoreSortByPriority: () -> Unit = {},
    onAddGrocery: (String) -> Unit,
    onToggleGrocery: (GroceryItem) -> Unit,
    onDeleteGrocery: (GroceryItem) -> Unit,
    onClearCompletedGroceries: () -> Unit = {},
    onAddChore: (title: String, assignedTo: String, priority: String) -> Unit,
    onToggleChore: (ChoreItem) -> Unit,
    onDeleteChore: (ChoreItem) -> Unit
) {
    var newGroceryText by remember { mutableStateOf("") }
    var newChoreText by remember { mutableStateOf("") }
    var selectedChoreAssignee by remember { mutableStateOf(members.firstOrNull()?.name ?: "Maya") }
    var selectedChorePriority by remember { mutableStateOf("Medium") }

    @Composable
    fun GroceriesCardContent() {
        Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = null, tint = KinshipSageDark)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SHARED GROCERIES",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinshipSageDark
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (groceries.any { it.isCompleted }) {
                            TextButton(
                                onClick = onClearCompletedGroceries,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("clear_completed_groceries_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CleaningServices,
                                    contentDescription = "Clear Completed",
                                    modifier = Modifier.size(16.dp),
                                    tint = KinshipSageDark
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Clear",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KinshipSageDark
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Badge(containerColor = KinshipSage) {
                            Text("${groceries.count { !it.isCompleted }} Needed")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Input Box for Groceries
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newGroceryText,
                        onValueChange = { newGroceryText = it },
                        placeholder = { Text("Add grocery item...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_grocery_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (newGroceryText.isNotBlank()) {
                                onAddGrocery(newGroceryText)
                                newGroceryText = ""
                            }
                        },
                        modifier = Modifier
                            .background(KinshipSageDark, CircleShape)
                            .testTag("add_grocery_submit")
                            .dpadFocusHighlight(shape = CircleShape)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(groceries, key = { it.id }) { item ->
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
                                val backgroundColor = if (item.isCompleted) Color(0xFFEF4444) else KinshipSage
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(backgroundColor, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = if (item.isCompleted) Icons.Default.Delete else Icons.Default.CheckCircle,
                                        contentDescription = "Toggle status",
                                        tint = Color.White
                                    )
                                }
                            }
                        ) {
                            Surface(
                                color = if (item.isCompleted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .dpadListItemFocus(onItemClick = { onToggleGrocery(item) })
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${item.category} • Added by ${item.addedBy}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteGrocery(item) }) {
                                        Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

    @Composable
    fun ChoresCardContent() {
        Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = HearthWarmBronze)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "HOUSEHOLD CHORES",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleChoreSortByPriority,
                            modifier = Modifier.testTag("sort_chores_priority_button")
                        ) {
                            Icon(
                                imageVector = if (choreSortByPriority) Icons.Default.Sort else Icons.Default.FilterList,
                                contentDescription = "Toggle Sort by Priority",
                                tint = if (choreSortByPriority) HearthWarmBronze else Color.Gray
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Badge(containerColor = HearthWarmBronze) {
                            Text("${chores.count { !it.isCompleted }} Pending")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Assignee Member & Priority selector row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(members) { member ->
                        FilterChip(
                            selected = selectedChoreAssignee == member.name,
                            onClick = { selectedChoreAssignee = member.name },
                            label = { Text("For ${member.name}", fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Priority:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf("High", "Medium", "Low").forEach { p ->
                        FilterChip(
                            selected = selectedChorePriority == p,
                            onClick = { selectedChorePriority = p },
                            label = { Text(p, fontSize = 10.sp) },
                            modifier = Modifier.height(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Input Box for Chores
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newChoreText,
                        onValueChange = { newChoreText = it },
                        placeholder = { Text("Add chore for $selectedChoreAssignee...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_chore_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (newChoreText.isNotBlank()) {
                                onAddChore(newChoreText, selectedChoreAssignee, selectedChorePriority)
                                newChoreText = ""
                            }
                        },
                        modifier = Modifier
                            .background(HearthWarmBronze, CircleShape)
                            .testTag("add_chore_submit")
                            .dpadFocusHighlight(shape = CircleShape)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val sortedChores = remember(chores, choreSortByPriority) {
                    if (choreSortByPriority) {
                        chores.sortedWith(
                            compareBy<ChoreItem> { item ->
                                when (item.priority) {
                                    "High" -> 0
                                    "Medium" -> 1
                                    "Low" -> 2
                                    else -> 3
                                }
                            }.thenBy { it.isCompleted }
                        )
                    } else {
                        chores
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(sortedChores, key = { it.id }) { item ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { dismissValue ->
                                if (dismissValue != SwipeToDismissBoxValue.Settled) {
                                    onToggleChore(item)
                                    true
                                } else false
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                val backgroundColor = if (item.isCompleted) Color(0xFFEF4444) else HearthWarmBronze
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(backgroundColor, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = if (item.isCompleted) Icons.Default.Delete else Icons.Default.CheckCircle,
                                        contentDescription = "Toggle chore status",
                                        tint = Color.White
                                    )
                                }
                            }
                        ) {
                            Surface(
                                color = if (item.isCompleted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .dpadListItemFocus(onItemClick = { onToggleChore(item) })
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = item.isCompleted,
                                        onCheckedChange = { onToggleChore(item) }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = when (item.priority) {
                                                    "High" -> Color(0xFFEF4444).copy(alpha = 0.2f)
                                                    "Medium" -> Color(0xFFF59E0B).copy(alpha = 0.2f)
                                                    else -> Color(0xFF10B981).copy(alpha = 0.2f)
                                                },
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = item.priority.uppercase(),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when (item.priority) {
                                                        "High" -> Color(0xFFDC2626)
                                                        "Medium" -> Color(0xFFD97706)
                                                        else -> Color(0xFF059669)
                                                    },
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Assigned to ${item.assignedTo} • ${item.dayOfWeek} • +${item.points} pts",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteChore(item) }) {
                                        Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isMobile = configuration.screenWidthDp < 600

    if (isMobile) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("master_split_ledger"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                GroceriesCardContent()
            }
            Card(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                ChoresCardContent()
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .testTag("master_split_ledger"),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                GroceriesCardContent()
            }
            Card(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                ChoresCardContent()
            }
        }
    }
}

// 2. VISUAL CALENDAR HEATMAP
@Composable
fun VisualCalendarHeatmap(events: List<FamilyEvent>) {
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    Card(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calendar_heatmap_widget"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "VISUAL CALENDAR HEAT-MAP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HearthWarmBronze,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Weekly Schedule Crunch Points",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeatmapLegendChip("Low", Color(0xFFC6F6D5))
                    HeatmapLegendChip("Medium", Color(0xFFFDE68A))
                    HeatmapLegendChip("High Crunch", Color(0xFFFCA5A5))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Day Heatmap Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                days.forEach { day ->
                    val dayEvents = events.filter { it.dayOfWeek == day }
                    val totalIntensity = dayEvents.sumOf { it.intensity }

                    val cardColor = when {
                        totalIntensity == 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        totalIntensity <= 2 -> Color(0xFFD1FAE5)
                        totalIntensity <= 4 -> Color(0xFFFEF3C7)
                        else -> Color(0xFFFEE2E2)
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(280.dp),
                        colors = CardDefaults.cardColors(containerColor = cardColor),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = day.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Badge(
                                containerColor = if (totalIntensity > 3) Color(0xFFEF4444) else HearthWarmBronze
                            ) {
                                Text("${dayEvents.size} events")
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(dayEvents) { ev ->
                                    Surface(
                                        color = Color.White.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(6.dp)) {
                                            Text(
                                                text = ev.timeLabel,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = HearthWarmBronze
                                            )
                                            Text(
                                                text = ev.title,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2
                                            )
                                            Text(
                                                text = "👤 ${ev.memberName}",
                                                fontSize = 10.sp,
                                                color = Color.Gray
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
}

@Composable
private fun HeatmapLegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color, CircleShape)
                .border(1.dp, Color.Gray, CircleShape)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// 3. SCRIBBLE WALL CANVAS (Whiteboard supporting stylus / touch drawing & notes)
data class ScribblePathData(val path: Path, val color: Color)

@Composable
fun ScribbleWallCanvas(
    notes: List<ScribbleNote>,
    onAddNote: (author: String, text: String, isEmergency: Boolean) -> Unit,
    onDeleteNote: (ScribbleNote) -> Unit
) {
    var drawnPaths by remember { mutableStateOf(listOf<ScribblePathData>()) }
    var currentPath by remember { mutableStateOf<Path?>(null) }
    var selectedColor by remember { mutableStateOf(Color(0xFF2563EB)) }
    var newPostItText by remember { mutableStateOf("") }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .testTag("scribble_wall_widget"),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Side: Drawing Whiteboard Canvas
        Card(
            modifier = Modifier
                .weight(1.3f)
                .fillMaxHeight(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SCRIBBLE WALL WHITEBOARD",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Finger / Stylus Doodle Space",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(Color(0xFF2563EB), Color(0xFFDC2626), Color(0xFF16A34A), Color(0xFFD97706), Color.Black).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(c, CircleShape)
                                    .border(
                                        width = if (selectedColor == c) 3.dp else 0.dp,
                                        color = if (selectedColor == c) Color.Yellow else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = c }
                            )
                        }
                        IconButton(onClick = {
                            if (drawnPaths.isNotEmpty()) {
                                drawnPaths = drawnPaths.dropLast(1)
                            }
                        }) {
                            Icon(imageVector = Icons.Default.Undo, contentDescription = "Undo")
                        }
                        IconButton(onClick = {
                            drawnPaths = emptyList()
                            currentPath = null
                        }) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Clear Canvas")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, Color.LightGray, RoundedCornerShape(16.dp))
                        .pointerInput(selectedColor) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val path = Path().apply { moveTo(offset.x, offset.y) }
                                    currentPath = path
                                },
                                onDrag = { change, _ ->
                                    currentPath?.lineTo(change.position.x, change.position.y)
                                },
                                onDragEnd = {
                                    currentPath?.let { p ->
                                        drawnPaths = drawnPaths + ScribblePathData(p, selectedColor)
                                    }
                                    currentPath = null
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawnPaths.forEach { data ->
                            drawPath(
                                path = data.path,
                                color = data.color,
                                style = Stroke(width = 6f)
                            )
                        }
                        currentPath?.let { path ->
                            drawPath(
                                path = path,
                                color = selectedColor,
                                style = Stroke(width = 6f)
                            )
                        }
                    }

                    if (drawnPaths.isEmpty() && currentPath == null) {
                        Text(
                            text = "🎨 Touch or use stylus here to draw doodles & quick notes...",
                            color = Color.LightGray,
                            fontSize = 14.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    if (drawnPaths.isNotEmpty()) {
                        Button(
                            onClick = {
                                onAddNote("Kitchen Tablet", "🎨 Handwritten Canvas Note", false)
                                drawnPaths = emptyList()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = HearthWarmGold, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pin Drawing as Memo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Right Side: Digital Post-it Notes Wall
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "POST-IT MEMO WALL",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = HearthWarmBronze,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Fridge Magnet Notes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newPostItText,
                        onValueChange = { newPostItText = it },
                        placeholder = { Text("Pin a fridge note...") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (newPostItText.isNotBlank()) {
                                onAddNote("Kitchen Tablet", newPostItText, false)
                                newPostItText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze)
                    ) {
                        Text("Pin")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(notes, key = { it.id }) { note ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (note.isEmergency) Color(0xFFFEE2E2) else Color(0xFFFEF9C3)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "📌 ${note.author}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (note.isEmergency) Color(0xFFB91C1C) else Color(0xFF854D0E)
                                    )
                                    IconButton(
                                        onClick = { onDeleteNote(note) },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Close, contentDescription = "Remove", tint = Color.Gray)
                                    }
                                }
                                Text(
                                    text = note.textNote,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// 4. RECIPE-TO-LIST INTEGRATION (Ad-free database of meals with 1-tap Add to Week)
@Composable
fun RecipeToWeekIntegration(
    recipes: List<Recipe>,
    onToggleRecipeToWeek: (Recipe) -> Unit
) {
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isMobile = configuration.screenWidthDp < 600

    Card(
        modifier = Modifier
            .fillMaxSize()
            .testTag("recipes_integration_widget"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(if (isMobile) 12.dp else 20.dp)) {
            if (isMobile) {
                Column {
                    Text(
                        text = "RECIPE-TO-LIST INTEGRATION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HearthWarmBronze,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Built-in Ad-Free Family Meal Planner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tapping 'Add to Week' populates Groceries & TV Dinner Bell!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinshipSageDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "RECIPE-TO-LIST INTEGRATION",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Built-in Ad-Free Family Meal Planner",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Text(
                        text = "Tapping 'Add to Week' populates Groceries & TV Dinner Bell!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinshipSageDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isMobile) 10.dp else 16.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(if (isMobile) 10.dp else 14.dp)
            ) {
                items(recipes, key = { it.id }) { recipe ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (recipe.isAddedToWeek) HearthAmberLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isMobile) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        color = HearthWarmBronze,
                                        shape = CircleShape,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.RestaurantMenu,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = recipe.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (recipe.isAddedToWeek) Color(0xFF78350F) else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "⏱️ ${recipe.prepTime} • ${recipe.mealType}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "Ingredients: ${recipe.ingredientsCSV}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = { onToggleRecipeToWeek(recipe) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (recipe.isAddedToWeek) KinshipSageDark else HearthWarmBronze
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (recipe.isAddedToWeek) Icons.Default.Check else Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (recipe.isAddedToWeek) "Added to Week" else "Add to Week",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = HearthWarmBronze,
                                        shape = CircleShape,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.RestaurantMenu,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Column {
                                        Text(
                                            text = recipe.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (recipe.isAddedToWeek) Color(0xFF78350F) else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "⏱️ ${recipe.prepTime} • ${recipe.mealType}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Ingredients: ${recipe.ingredientsCSV}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Button(
                                    onClick = { onToggleRecipeToWeek(recipe) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (recipe.isAddedToWeek) KinshipSageDark else HearthWarmBronze
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (recipe.isAddedToWeek) Icons.Default.Check else Icons.Default.Add,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (recipe.isAddedToWeek) "Added to Week" else "Add to Week"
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
