package com.example.ui.views

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.*
import com.example.ui.components.AssignCategoryDialog
import com.example.ui.components.CreateCategoryDialog
import com.example.ui.components.TaskCategoryBadge
import com.example.ui.components.TaskCategoryFilterBar
import com.example.ui.components.TaskCategorySelectorRow
import com.example.ui.theme.*
import com.example.util.RecipeMatcher
import com.example.util.dpadFocusHighlight
import com.example.util.dpadListItemFocus
import org.json.JSONArray
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitchenCommandView(
    groceries: List<GroceryItem>,
    chores: List<ChoreItem>,
    taskCategories: List<TaskCategory> = emptyList(),
    selectedCategoryFilterId: Long? = null,
    events: List<FamilyEvent>,
    notes: List<ScribbleNote>,
    recipes: List<Recipe>,
    members: List<FamilyMember>,
    choreSortByPriority: Boolean = false,
    onToggleChoreSortByPriority: () -> Unit = {},
    onSelectCategoryFilter: (Long?) -> Unit = {},
    onAddTaskCategory: (name: String, colorHex: String, iconName: String) -> Unit = { _, _, _ -> },
    onAssignChoreCategory: (ChoreItem, Long?) -> Unit = { _, _ -> },
    onRotateRecurring: () -> Unit = {},
    onAddGrocery: (String) -> Unit,
    onToggleGrocery: (GroceryItem) -> Unit,
    onDeleteGrocery: (GroceryItem) -> Unit,
    onClearCompletedGroceries: () -> Unit = {},
    onAddChore: (title: String, assignedTo: String, priority: String, categoryId: Long?, recurrence: String, rotateAssignee: Boolean) -> Unit,
    onToggleChore: (ChoreItem) -> Unit,
    onDeleteChore: (ChoreItem) -> Unit,
    onAddScribbleNote: (author: String, text: String, drawingPathsJson: String, isEmergency: Boolean) -> Unit,
    onDeleteScribbleNote: (ScribbleNote) -> Unit,
    onToggleRecipeToWeek: (Recipe) -> Unit,
    onAddMissingRecipeIngredients: (recipeTitle: String, missingIngredients: List<String>) -> Unit = { _, _ -> }
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0: Master Ledger, 1: Heatmap Calendar, 2: Scribble Wall, 3: Family Recipes

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        val isMobile = maxWidth < 600.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Tablet Kitchen Command Banner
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
                                text = stringResource(R.string.kitchen_command_header),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = HearthWarmBronze
                            )
                            Text(
                                text = stringResource(R.string.kitchen_command_subtitle_mobile),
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
                                label = { Text(stringResource(R.string.chore_ledger), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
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
                                label = { Text(stringResource(R.string.tab_calendar), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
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
                                label = { Text(stringResource(R.string.scribble_board), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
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
                                label = { Text(stringResource(R.string.tab_recipes), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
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
                                text = stringResource(R.string.kitchen_command_header),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = HearthWarmBronze
                            )
                            Text(
                                text = stringResource(R.string.kitchen_command_subtitle_tablet),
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
                            Text(stringResource(R.string.chore_ledger), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        SegmentedButton(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4),
                            modifier = Modifier.testTag("tab_calendar_heatmap")
                        ) {
                            Text(stringResource(R.string.tab_calendar), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        SegmentedButton(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4),
                            modifier = Modifier.testTag("tab_scribble_wall")
                        ) {
                            Text(stringResource(R.string.scribble_board), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        SegmentedButton(
                            selected = activeTab == 3,
                            onClick = { activeTab = 3 },
                            shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4),
                            modifier = Modifier.testTag("tab_recipes")
                        ) {
                            Text(stringResource(R.string.tab_recipes), fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
            placeholder = { Text(stringResource(R.string.search_placeholder), fontSize = 13.sp) },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = stringResource(R.string.search), tint = HearthWarmBronze) },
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

        val categoryMap = remember(taskCategories) { taskCategories.associateBy { it.id } }

        val filteredGroceries = remember(groceries, searchQuery) {
            if (searchQuery.isBlank()) groceries
            else groceries.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true) ||
                it.addedBy.contains(searchQuery, ignoreCase = true) ||
                it.assignedTo.contains(searchQuery, ignoreCase = true)
            }
        }

        val filteredChores = remember(chores, searchQuery, selectedCategoryFilterId, categoryMap) {
            chores.filter { chore ->
                val matchesCategory = selectedCategoryFilterId == null || chore.categoryId == selectedCategoryFilterId
                val matchesQuery = if (searchQuery.isBlank()) true else {
                    val catName = chore.categoryId?.let { categoryMap[it]?.name }.orEmpty()
                    chore.title.contains(searchQuery, ignoreCase = true) ||
                    chore.assignedTo.contains(searchQuery, ignoreCase = true) ||
                    chore.priority.contains(searchQuery, ignoreCase = true) ||
                    chore.dayOfWeek.contains(searchQuery, ignoreCase = true) ||
                    catName.contains(searchQuery, ignoreCase = true)
                }
                matchesCategory && matchesQuery
            }
        }

        // Main Tab Content with Smooth Crossfade
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(140))
            },
            label = "kitchenCommandTabTransition",
            modifier = Modifier.weight(1f)
        ) { tab ->
            when (tab) {
                0 -> MasterCommandSplitLedger(
                    groceries = filteredGroceries,
                    chores = filteredChores,
                    taskCategories = taskCategories,
                    selectedCategoryFilterId = selectedCategoryFilterId,
                    members = members,
                    choreSortByPriority = choreSortByPriority,
                    onToggleChoreSortByPriority = onToggleChoreSortByPriority,
                    onSelectCategoryFilter = onSelectCategoryFilter,
                    onAddTaskCategory = onAddTaskCategory,
                    onAssignChoreCategory = onAssignChoreCategory,
                    onRotateRecurring = onRotateRecurring,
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
                    groceries = groceries,
                    onToggleRecipeToWeek = onToggleRecipeToWeek,
                    onAddMissingRecipeIngredients = onAddMissingRecipeIngredients
                )
            }
        }
        }
    }
}

// 1. MASTER COMMAND SPLIT LEDGER (Extra-Large split view: Groceries on Left, Chores on Right)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterCommandSplitLedger(
    groceries: List<GroceryItem>,
    chores: List<ChoreItem>,
    taskCategories: List<TaskCategory> = emptyList(),
    selectedCategoryFilterId: Long? = null,
    members: List<FamilyMember>,
    choreSortByPriority: Boolean = false,
    onToggleChoreSortByPriority: () -> Unit = {},
    onSelectCategoryFilter: (Long?) -> Unit = {},
    onAddTaskCategory: (name: String, colorHex: String, iconName: String) -> Unit = { _, _, _ -> },
    onAssignChoreCategory: (ChoreItem, Long?) -> Unit = { _, _ -> },
    onRotateRecurring: () -> Unit = {},
    onAddGrocery: (String) -> Unit,
    onToggleGrocery: (GroceryItem) -> Unit,
    onDeleteGrocery: (GroceryItem) -> Unit,
    onClearCompletedGroceries: () -> Unit = {},
    onAddChore: (title: String, assignedTo: String, priority: String, categoryId: Long?, recurrence: String, rotateAssignee: Boolean) -> Unit,
    onToggleChore: (ChoreItem) -> Unit,
    onDeleteChore: (ChoreItem) -> Unit
) {
    var newGroceryText by remember { mutableStateOf("") }
    var newChoreText by remember { mutableStateOf("") }
    var selectedChoreAssignee by remember(members) { mutableStateOf(members.firstOrNull()?.name ?: "Maya") }
    var selectedChorePriority by remember { mutableStateOf("Medium") }
    var selectedNewChoreCategoryId by remember(taskCategories) { mutableStateOf(taskCategories.firstOrNull()?.id) }
    var selectedRecurrence by remember { mutableStateOf("NONE") }
    var rotateNewChore by remember { mutableStateOf(false) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var choreForCategoryAssignment by remember { mutableStateOf<ChoreItem?>(null) }
    var mobileLedgerPane by remember { mutableIntStateOf(0) } // 0: Tasks & Categories, 1: Shared Groceries

    val categoryMap = remember(taskCategories) { taskCategories.associateBy { it.id } }

    LaunchedEffect(selectedCategoryFilterId) {
        if (selectedCategoryFilterId != null) {
            selectedNewChoreCategoryId = selectedCategoryFilterId
        }
    }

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
                            text = stringResource(R.string.shared_groceries),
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
                                    contentDescription = stringResource(R.string.clear_completed),
                                    modifier = Modifier.size(16.dp),
                                    tint = KinshipSageDark
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.btn_clear),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KinshipSageDark
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Badge(containerColor = KinshipSage) {
                            Text("${groceries.count { !it.isCompleted }} ${stringResource(R.string.needed)}")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Input Box for Groceries
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newGroceryText,
                        onValueChange = { newGroceryText = it },
                        placeholder = { Text(stringResource(R.string.add_grocery_placeholder)) },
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
                                }
                                false
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                val backgroundColor = if (item.isCompleted) HearthWarmBronze else KinshipSage
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(backgroundColor, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = if (item.isCompleted) Icons.AutoMirrored.Filled.Undo else Icons.Default.CheckCircle,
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
                                            text = "${item.category} • ${stringResource(R.string.added_by)} ${item.addedBy}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteGrocery(item) }) {
                                        Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.delete), tint = Color.Gray)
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
                            text = stringResource(R.string.household_chores),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRotateRecurring,
                            modifier = Modifier.testTag("kitchen_rotate_recurring_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Autorenew,
                                contentDescription = stringResource(R.string.btn_rotate),
                                tint = HearthWarmBronze
                            )
                        }
                        IconButton(
                            onClick = onToggleChoreSortByPriority,
                            modifier = Modifier.testTag("sort_chores_priority_button")
                        ) {
                            Icon(
                                imageVector = if (choreSortByPriority) Icons.AutoMirrored.Filled.Sort else Icons.Default.FilterList,
                                contentDescription = stringResource(R.string.sort_priority),
                                tint = if (choreSortByPriority) HearthWarmBronze else Color.Gray
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Badge(containerColor = HearthWarmBronze) {
                            Text("${chores.count { !it.isCompleted }} ${stringResource(R.string.pending)}")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Category Filter Bar (All / Chores / Grocery / Bills / Custom + New)
                if (taskCategories.isNotEmpty()) {
                    TaskCategoryFilterBar(
                        categories = taskCategories,
                        selectedCategoryId = selectedCategoryFilterId,
                        onSelectCategory = onSelectCategoryFilter,
                        onAddCategoryClick = { showCreateCategoryDialog = true }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Assignee Member selector row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(members) { member ->
                        FilterChip(
                            selected = selectedChoreAssignee == member.name,
                            onClick = { selectedChoreAssignee = member.name },
                            label = { Text(stringResource(R.string.for_member_fmt, member.name), fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Category selector row for newly created tasks
                if (taskCategories.isNotEmpty()) {
                    TaskCategorySelectorRow(
                        categories = taskCategories,
                        selectedCategoryId = selectedNewChoreCategoryId,
                        onSelectCategory = { selectedNewChoreCategoryId = it },
                        onAddCategoryClick = { showCreateCategoryDialog = true }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Text(
                            text = "${stringResource(R.string.priority)}:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(listOf("High", "Medium", "Low")) { p ->
                        val pLabel = when (p) {
                            "High" -> stringResource(R.string.high)
                            "Medium" -> stringResource(R.string.medium)
                            else -> stringResource(R.string.low)
                        }
                        FilterChip(
                            selected = selectedChorePriority == p,
                            onClick = { selectedChorePriority = p },
                            label = { Text(pLabel, fontSize = 10.sp) },
                            modifier = Modifier.height(28.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedRecurrence == "DAILY",
                            onClick = {
                                selectedRecurrence = if (selectedRecurrence == "DAILY") "NONE" else "DAILY"
                                if (selectedRecurrence == "NONE") rotateNewChore = false
                            },
                            label = { Text("🔁 " + stringResource(R.string.repeat_daily), fontSize = 10.sp) },
                            modifier = Modifier.height(28.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedRecurrence == "WEEKLY",
                            onClick = {
                                selectedRecurrence = if (selectedRecurrence == "WEEKLY") "NONE" else "WEEKLY"
                                if (selectedRecurrence == "NONE") rotateNewChore = false
                            },
                            label = { Text("📅 " + stringResource(R.string.repeat_weekly), fontSize = 10.sp) },
                            modifier = Modifier.height(28.dp)
                        )
                    }
                    if (selectedRecurrence != "NONE") {
                        item {
                            FilterChip(
                                selected = rotateNewChore,
                                onClick = { rotateNewChore = !rotateNewChore },
                                label = { Text("🔄 " + stringResource(R.string.btn_rotate), fontSize = 10.sp) },
                                modifier = Modifier.height(28.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Input Box for Chores / Tasks
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newChoreText,
                        onValueChange = { newChoreText = it },
                        placeholder = { Text(stringResource(R.string.add_task_for_fmt, selectedChoreAssignee)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_chore_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (newChoreText.isNotBlank()) {
                                onAddChore(
                                    newChoreText,
                                    selectedChoreAssignee,
                                    selectedChorePriority,
                                    selectedNewChoreCategoryId,
                                    selectedRecurrence,
                                    rotateNewChore
                                )
                                newChoreText = ""
                            }
                        },
                        modifier = Modifier
                            .background(HearthWarmBronze, CircleShape)
                            .testTag("add_chore_submit")
                            .dpadFocusHighlight(shape = CircleShape)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add Task", tint = Color.White)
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
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(sortedChores, key = { it.id }) { item ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { dismissValue ->
                                if (dismissValue != SwipeToDismissBoxValue.Settled) {
                                    onToggleChore(item)
                                }
                                false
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
                                        imageVector = if (item.isCompleted) Icons.AutoMirrored.Filled.Undo else Icons.Default.CheckCircle,
                                        contentDescription = "Toggle task status",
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                                color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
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
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            TaskCategoryBadge(
                                                category = item.categoryId?.let { categoryMap[it] },
                                                onClick = { choreForCategoryAssignment = item }
                                            )
                                            val dailyLbl = stringResource(R.string.repeat_daily)
                                            val weeklyLbl = stringResource(R.string.repeat_weekly)
                                            val ptsLbl = stringResource(R.string.pts_fmt, item.points)
                                            val choreMeta = buildString {
                                                append("${item.assignedTo} • ${item.dayOfWeek} • +$ptsLbl")
                                                if (item.recurrence == "DAILY") append(" • 🔁 $dailyLbl")
                                                else if (item.recurrence == "WEEKLY") append(" • 📅 $weeklyLbl")
                                                if (item.rotateAssignee) append(" 🔄")
                                                if (item.streakCount > 0) append(" • 🔥${item.streakCount}")
                                            }
                                            Text(
                                                text = choreMeta,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("master_split_ledger")
    ) {
        val isMobile = maxWidth < 600.dp

        if (isMobile) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Full-height pane toggle on mobile phones for comfortable scrolling
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mobileLedgerPane == 0,
                        onClick = { mobileLedgerPane = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("mobile_ledger_tasks_tab")
                    ) {
                        Text(
                            text = stringResource(R.string.tab_tasks_count_fmt, chores.count { !it.isCompleted }),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    SegmentedButton(
                        selected = mobileLedgerPane == 1,
                        onClick = { mobileLedgerPane = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("mobile_ledger_groceries_tab")
                    ) {
                        Text(
                            text = stringResource(R.string.tab_groceries_count_fmt, groceries.count { !it.isCompleted }),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    if (mobileLedgerPane == 0) {
                        ChoresCardContent()
                    } else {
                        GroceriesCardContent()
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    GroceriesCardContent()
                }
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    ChoresCardContent()
                }
            }
        }
    }

    if (showCreateCategoryDialog) {
        CreateCategoryDialog(
            onDismiss = { showCreateCategoryDialog = false },
            onCreate = { name, colorHex, iconName ->
                onAddTaskCategory(name, colorHex, iconName)
                showCreateCategoryDialog = false
            }
        )
    }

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
}

// 2. VISUAL CALENDAR HEATMAP
@Composable
fun VisualCalendarHeatmap(events: List<FamilyEvent>) {
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    @Composable
    fun HeatmapDayCard(day: String, modifier: Modifier) {
        val dayEvents = events.filter { it.dayOfWeek == day }
        val totalIntensity = dayEvents.sumOf { it.intensity }

        val cardColor = when {
            totalIntensity == 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            totalIntensity <= 2 -> Color(0xFFD1FAE5)
            totalIntensity <= 4 -> Color(0xFFFEF3C7)
            else -> Color(0xFFFEE2E2)
        }
        val headerColor = if (totalIntensity == 0) MaterialTheme.colorScheme.onSurface else Color(0xFF1F2937)

        Card(
            modifier = modifier.height(280.dp),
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
                    color = headerColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Badge(
                    containerColor = if (totalIntensity > 3) Color(0xFFEF4444) else HearthWarmBronze
                ) {
                    Text(stringResource(R.string.heatmap_events_count_fmt, dayEvents.size), color = Color.White)
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(dayEvents) { ev ->
                        Surface(
                            color = Color.White.copy(alpha = 0.9f),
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
                                    color = Color(0xFF111827),
                                    maxLines = 2
                                )
                                Text(
                                    text = "👤 ${ev.memberName}",
                                    fontSize = 10.sp,
                                    color = Color(0xFF4B5563)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calendar_heatmap_widget"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isMobile = maxWidth < 600.dp

            Column(modifier = Modifier.padding(if (isMobile) 14.dp else 20.dp)) {
                if (isMobile) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.heatmap_header),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = stringResource(R.string.heatmap_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HeatmapLegendChip(stringResource(R.string.low), Color(0xFFC6F6D5))
                            HeatmapLegendChip(stringResource(R.string.medium), Color(0xFFFDE68A))
                            HeatmapLegendChip(stringResource(R.string.high), Color(0xFFFCA5A5))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.heatmap_header),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HearthWarmBronze,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = stringResource(R.string.heatmap_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeatmapLegendChip(stringResource(R.string.low), Color(0xFFC6F6D5))
                            HeatmapLegendChip(stringResource(R.string.medium), Color(0xFFFDE68A))
                            HeatmapLegendChip(stringResource(R.string.heatmap_high_crunch), Color(0xFFFCA5A5))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isMobile) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(days) { day ->
                            HeatmapDayCard(day = day, modifier = Modifier.width(154.dp))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        days.forEach { day ->
                            HeatmapDayCard(day = day, modifier = Modifier.weight(1f))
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
data class ScribblePathData(
    val path: Path,
    val color: Color,
    val points: List<Offset> = emptyList()
)

private fun serializeScribblePaths(paths: List<ScribblePathData>, canvasSize: IntSize): String {
    if (paths.isEmpty() || canvasSize.width <= 0 || canvasSize.height <= 0) return ""
    val strokes = JSONArray()
    val w = canvasSize.width.toFloat()
    val h = canvasSize.height.toFloat()
    paths.forEach { stroke ->
        if (stroke.points.isNotEmpty()) {
            val ptsArr = JSONArray()
            stroke.points.forEach { pt ->
                ptsArr.put(JSONArray().put((pt.x / w).toDouble()).put((pt.y / h).toDouble()))
            }
            strokes.put(
                JSONObject()
                    .put("c", stroke.color.toArgb())
                    .put("p", ptsArr)
            )
        }
    }
    return strokes.toString()
}

private data class SerializedStroke(val color: Color, val normalizedPoints: List<Offset>)

private fun deserializeScribblePaths(json: String): List<SerializedStroke> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val color = Color(obj.optInt("c", 0xFF2563EB.toInt()))
                val ptsJson = obj.optJSONArray("p") ?: continue
                val pts = buildList {
                    for (j in 0 until ptsJson.length()) {
                        val pair = ptsJson.optJSONArray(j) ?: continue
                        if (pair.length() >= 2) {
                            add(Offset(pair.optDouble(0, 0.0).toFloat(), pair.optDouble(1, 0.0).toFloat()))
                        }
                    }
                }
                if (pts.isNotEmpty()) add(SerializedStroke(color, pts))
            }
        }
    }.getOrDefault(emptyList())
}

@Composable
fun ScribbleWallCanvas(
    notes: List<ScribbleNote>,
    onAddNote: (author: String, text: String, drawingPathsJson: String, isEmergency: Boolean) -> Unit,
    onDeleteNote: (ScribbleNote) -> Unit
) {
    var drawnPaths by remember { mutableStateOf(listOf<ScribblePathData>()) }
    var currentPath by remember { mutableStateOf<Path?>(null) }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var strokeVersion by remember { mutableIntStateOf(0) }
    var selectedColor by remember { mutableStateOf(Color(0xFF2563EB)) }
    var newPostItText by remember { mutableStateOf("") }

    @Composable
    fun WhiteboardCard(modifier: Modifier) {
        Card(
            modifier = modifier,
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.scribble_header),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = stringResource(R.string.scribble_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1F2937)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(Color(0xFF2563EB), Color(0xFFDC2626), Color(0xFF16A34A), Color(0xFFD97706), Color.Black).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(c, CircleShape)
                                    .border(
                                        width = if (selectedColor == c) 3.dp else 0.dp,
                                        color = if (selectedColor == c) HearthWarmGold else Color.Transparent,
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
                            Icon(imageVector = Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.undo), tint = Color(0xFF374151))
                        }
                        IconButton(onClick = {
                            drawnPaths = emptyList()
                            currentPath = null
                            currentPoints = emptyList()
                            strokeVersion++
                        }) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = stringResource(R.string.scribble_clear_canvas), tint = Color(0xFF374151))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Interactive Canvas with live stroke rendering via strokeVersion invalidation
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, Color.LightGray, RoundedCornerShape(16.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(selectedColor) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val path = Path().apply { moveTo(offset.x, offset.y) }
                                    currentPath = path
                                    currentPoints = listOf(offset)
                                    strokeVersion++
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentPath?.lineTo(change.position.x, change.position.y)
                                    currentPoints = currentPoints + change.position
                                    strokeVersion++
                                },
                                onDragEnd = {
                                    currentPath?.let { p ->
                                        drawnPaths = drawnPaths + ScribblePathData(p, selectedColor, currentPoints)
                                    }
                                    currentPath = null
                                    currentPoints = emptyList()
                                    strokeVersion++
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Observe strokeVersion so live drag segments render smoothly every frame
                        @Suppress("UNUSED_VARIABLE")
                        val renderTick = strokeVersion
                        val strokeStyle = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        drawnPaths.forEach { data ->
                            drawPath(path = data.path, color = data.color, style = strokeStyle)
                        }
                        currentPath?.let { path ->
                            drawPath(path = path, color = selectedColor, style = strokeStyle)
                        }
                    }

                    if (drawnPaths.isEmpty() && currentPath == null) {
                        Text(
                            text = stringResource(R.string.scribble_canvas_hint),
                            color = Color.LightGray,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 16.dp)
                        )
                    }

                    if (drawnPaths.isNotEmpty()) {
                        val kitchenAuthor = stringResource(R.string.kitchen_tablet_author)
                        val canvasMemoDefault = stringResource(R.string.scribble_canvas_memo_default)
                        Button(
                            onClick = {
                                val serialized = serializeScribblePaths(drawnPaths, canvasSize)
                                onAddNote(kitchenAuthor, canvasMemoDefault, serialized, false)
                                drawnPaths = emptyList()
                                currentPath = null
                                currentPoints = emptyList()
                                strokeVersion++
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = HearthWarmGold, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.scribble_pin_drawing), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun PostItWallCard(modifier: Modifier) {
        val kitchenAuthor = stringResource(R.string.kitchen_tablet_author)
        Card(
            modifier = modifier,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = stringResource(R.string.postit_header),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = HearthWarmBronze,
                    letterSpacing = 1.sp
                )
                Text(
                    text = stringResource(R.string.postit_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newPostItText,
                        onValueChange = { newPostItText = it },
                        placeholder = { Text(stringResource(R.string.postit_placeholder)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (newPostItText.isNotBlank()) {
                                onAddNote(kitchenAuthor, newPostItText, "", false)
                                newPostItText = ""
                            }
                        },
                        enabled = newPostItText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze)
                    ) {
                        Text(stringResource(R.string.btn_pin))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(notes, key = { it.id }) { note ->
                        val parsedStrokes = remember(note.drawingPathsJson) {
                            deserializeScribblePaths(note.drawingPathsJson)
                        }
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
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(R.string.delete), tint = Color.Gray)
                                    }
                                }
                                Text(
                                    text = note.textNote,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                if (parsedStrokes.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White)
                                            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(8.dp))
                                    ) {
                                        val strokeStyle = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                        parsedStrokes.forEach { stroke ->
                                            val path = Path().apply {
                                                val first = stroke.normalizedPoints.first()
                                                moveTo(first.x * size.width, first.y * size.height)
                                                for (k in 1 until stroke.normalizedPoints.size) {
                                                    val p = stroke.normalizedPoints[k]
                                                    lineTo(p.x * size.width, p.y * size.height)
                                                }
                                            }
                                            drawPath(path = path, color = stroke.color, style = strokeStyle)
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("scribble_wall_widget")
    ) {
        val isMobile = maxWidth < 600.dp
        if (isMobile) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WhiteboardCard(modifier = Modifier.weight(1f).fillMaxWidth())
                PostItWallCard(modifier = Modifier.weight(1f).fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                WhiteboardCard(modifier = Modifier.weight(1.3f).fillMaxHeight())
                PostItWallCard(modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

// 4. RECIPE-TO-LIST & SMART PANTRY MATCHER ("What Can We Cook?" — 100% offline)
@Composable
fun RecipeToWeekIntegration(
    recipes: List<Recipe>,
    groceries: List<GroceryItem> = emptyList(),
    onToggleRecipeToWeek: (Recipe) -> Unit,
    onAddMissingRecipeIngredients: (recipeTitle: String, missingIngredients: List<String>) -> Unit = { _, _ -> }
) {
    val rankedMatches = remember(recipes, groceries) {
        RecipeMatcher.rankRecipes(recipes, groceries)
    }
    val onHandCount = remember(groceries) {
        groceries.count { it.isCompleted || it.targetSection == "PURCHASED" }
    }

    Card(
        modifier = Modifier
            .fillMaxSize()
            .testTag("recipes_integration_widget"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isMobile = maxWidth < 600.dp
            Column(modifier = Modifier.padding(if (isMobile) 12.dp else 20.dp)) {
                if (isMobile) {
                    Column {
                        Text(
                            text = stringResource(R.string.smart_pantry_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = stringResource(R.string.pantry_ranked_fmt, onHandCount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.pantry_hint_mobile),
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
                                text = stringResource(R.string.smart_pantry_label),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HearthWarmBronze,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = stringResource(R.string.pantry_ranked_fmt, onHandCount),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Text(
                            text = stringResource(R.string.pantry_hint_tablet),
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
                    items(rankedMatches, key = { it.recipe.id }) { match ->
                        val recipe = match.recipe
                        val matchBadgeColor = when {
                            match.matchPercent >= 75 -> KinshipSageDark
                            match.matchPercent >= 40 -> HearthWarmBronze
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (recipe.isAddedToWeek) HearthAmberLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(if (isMobile) 14.dp else 18.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        color = HearthWarmBronze,
                                        shape = CircleShape,
                                        modifier = Modifier.size(if (isMobile) 36.dp else 44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.RestaurantMenu,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(if (isMobile) 16.dp else 20.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = recipe.title,
                                            style = if (isMobile) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (recipe.isAddedToWeek) Color(0xFF78350F) else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "⏱️ ${recipe.prepTime} • ${recipe.mealType}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Surface(
                                        color = matchBadgeColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = if (match.matchPercent == 100) {
                                                stringResource(R.string.ready_to_cook)
                                            } else {
                                                stringResource(R.string.match_percent_fmt, match.matchPercent)
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = matchBadgeColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Visual Have vs Missing Ingredient Chips
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(match.matchedIngredients) { ing ->
                                        Surface(
                                            color = KinshipSage.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "✓ $ing",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = KinshipSageDark,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    items(match.missingIngredients) { ing ->
                                        Surface(
                                            color = HearthWarmBronze.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "+ $ing",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = HearthWarmBronze,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (match.missingIngredients.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                onAddMissingRecipeIngredients(recipe.title, match.missingIngredients)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("add_missing_recipe_${recipe.id}")
                                                .dpadFocusHighlight(),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AddShoppingCart,
                                                contentDescription = null,
                                                tint = HearthWarmBronze,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.btn_add_missing_fmt, match.missingIngredients.size),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = HearthWarmBronze
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { onToggleRecipeToWeek(recipe) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (recipe.isAddedToWeek) KinshipSageDark else HearthWarmBronze
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .dpadFocusHighlight(),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (recipe.isAddedToWeek) Icons.Default.Check else Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (recipe.isAddedToWeek) {
                                                stringResource(R.string.btn_added_to_week)
                                            } else {
                                                stringResource(R.string.btn_add_to_week)
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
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
