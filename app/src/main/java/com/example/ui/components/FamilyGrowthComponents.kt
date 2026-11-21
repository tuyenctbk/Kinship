package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChoreItem
import com.example.data.FamilyMember
import com.example.data.TaskCategory
import com.example.ui.theme.HearthWarmBronze
import com.example.ui.theme.HearthWarmGold
import com.example.ui.theme.KinshipSage
import com.example.ui.theme.KinshipSageDark
import com.example.util.SmartCaptureParser
import com.example.util.SmartCaptureResult
import com.example.util.dpadFocusHighlight
import java.util.Locale

/**
 * Tier-1 Always-Free On-Device Smart Quick-Capture ($0 API cost, zero cloud dependency).
 * Uses Android's zero-permission RecognizerIntent for voice input + instant on-device NLP parsing
 * into groceries and categorized, prioritized, recurring tasks.
 */
@Composable
fun SmartCaptureCard(
    members: List<FamilyMember>,
    categories: List<TaskCategory>,
    onCommitCapture: (SmartCaptureResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }

    val parsedPreview = remember(inputText, members, categories) {
        SmartCaptureParser.parse(inputText, members, categories)
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            if (spoken.isNotBlank()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText, $spoken"
            }
        }
    }

    val sample1 = stringResource(R.string.sample_capture_1)
    val sample2 = stringResource(R.string.sample_capture_2)
    val sample3 = stringResource(R.string.sample_capture_3)
    val samplePrompts = remember(sample1, sample2, sample3) {
        listOf(sample1, sample2, sample3)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("smart_capture_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = HearthWarmGold.copy(alpha = 0.22f),
                        shape = CircleShape,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "On-Device Smart Capture",
                                tint = HearthWarmBronze,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.smart_capture_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = stringResource(R.string.smart_capture_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = KinshipSage.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = stringResource(R.string.badge_on_device),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinshipSageDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.smart_capture_hint),
                            fontSize = 12.sp
                        )
                    },
                    singleLine = false,
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("smart_capture_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                            putExtra(
                                RecognizerIntent.EXTRA_PROMPT,
                                context.getString(R.string.smart_capture_voice_prompt)
                            )
                        }
                        runCatching {
                            speechLauncher.launch(intent)
                        }.onFailure {
                            Toast.makeText(
                                context,
                                context.getString(R.string.smart_capture_voice_unavailable),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .background(HearthWarmBronze, CircleShape)
                        .testTag("smart_capture_mic_button")
                        .dpadFocusHighlight(shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Speak Smart Capture",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick tappable example chips when field is empty
            AnimatedVisibility(visible = inputText.isBlank()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(samplePrompts) { sample ->
                        AssistChip(
                            onClick = { inputText = sample },
                            label = { Text(sample, fontSize = 11.sp) }
                        )
                    }
                }
            }

            // Live structured preview of parsed items
            AnimatedVisibility(visible = !parsedPreview.isEmpty) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = stringResource(R.string.smart_capture_detected_fmt, parsedPreview.totalCount),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(parsedPreview.groceries) { g ->
                            Surface(
                                color = KinshipSage.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "🛒 ${g.name} (${g.category})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KinshipSageDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                        items(parsedPreview.tasks) { t ->
                            val dailyLbl = stringResource(R.string.repeat_daily)
                            val weeklyLbl = stringResource(R.string.repeat_weekly)
                            val rotateLbl = stringResource(R.string.btn_rotate)
                            val recurTag = when (t.recurrence) {
                                "DAILY" -> " • 🔁 $dailyLbl"
                                "WEEKLY" -> " • 📅 $weeklyLbl"
                                else -> ""
                            }
                            val rotTag = if (t.rotateAssignee) " • 🔄 $rotateLbl" else ""
                            Surface(
                                color = HearthWarmGold.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "✅ ${t.title} → ${t.assignedTo} [${t.categoryName}]$recurTag$rotTag",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = HearthWarmBronze,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            onCommitCapture(parsedPreview)
                            inputText = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("smart_capture_commit_button")
                            .dpadFocusHighlight()
                    ) {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = "Add All Parsed Items",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.smart_capture_add_all_fmt, parsedPreview.totalCount),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * Weekly Family Leaderboard, Streak Tracker & Shared Family Reward Goal Card.
 * Motivates recurring chore completion and allows 1-tap Chore Rotation.
 */
@Composable
fun FamilyLeaderboardCard(
    members: List<FamilyMember>,
    chores: List<ChoreItem>,
    rewardGoalTitle: String,
    rewardGoalPoints: Int,
    onUpdateRewardGoal: (title: String, targetPoints: Int) -> Unit,
    onRotateRecurring: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditGoalDialog by remember { mutableStateOf(false) }

    val memberScores = remember(members, chores) {
        members.map { member ->
            val memberChores = chores.filter { it.assignedTo.equals(member.name, ignoreCase = true) }
            val earnedPoints = memberChores.filter { it.isCompleted }.sumOf { it.points }
            val completedCount = memberChores.count { it.isCompleted }
            val topStreak = memberChores.maxOfOrNull { it.streakCount } ?: 0
            Triple(member, earnedPoints, Pair(completedCount, topStreak))
        }.sortedWith(
            compareByDescending<Triple<FamilyMember, Int, Pair<Int, Int>>> { it.second }
                .thenByDescending { it.third.second }
                .thenBy { it.first.name }
        )
    }

    val totalHouseholdPoints = remember(chores) {
        chores.filter { it.isCompleted }.sumOf { it.points }
    }
    val safeTarget = rewardGoalPoints.coerceAtLeast(10)
    val rawProgress = (totalHouseholdPoints.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 550),
        label = "rewardGoalProgress"
    )
    val recurringCount = remember(chores) { chores.count { it.recurrence != "NONE" } }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("family_leaderboard_card"),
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
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Family Leaderboard",
                        tint = HearthWarmGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.family_streaks_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HearthWarmBronze
                        )
                        Text(
                            text = stringResource(R.string.recurring_active_fmt, recurringCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (recurringCount > 0) {
                    FilledTonalButton(
                        onClick = onRotateRecurring,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("rotate_recurring_button")
                            .dpadFocusHighlight()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Autorenew,
                            contentDescription = stringResource(R.string.btn_rotate),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_rotate), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Household Reward Goal Progress Banner
            Surface(
                color = HearthWarmGold.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.weekly_family_goal),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = HearthWarmBronze,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = rewardGoalTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = { showEditGoalDialog = true },
                            modifier = Modifier.testTag("edit_reward_goal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Family Reward Goal",
                                tint = HearthWarmBronze,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (rawProgress >= 1f) KinshipSageDark else HearthWarmBronze,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (rawProgress >= 1f) {
                                "🎉 " + stringResource(R.string.goal_unlocked_banner)
                            } else {
                                stringResource(R.string.points_earned_fmt, totalHouseholdPoints, safeTarget)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (rawProgress >= 1f) KinshipSageDark else HearthWarmBronze
                        )
                        Text(
                            text = "${(rawProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Ranked Member Rows
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                memberScores.forEachIndexed { idx, (member, points, stats) ->
                    val (completedCount, topStreak) = stats
                    val medal = when (idx) {
                        0 -> "🥇"
                        1 -> "🥈"
                        2 -> "🥉"
                        else -> "#${idx + 1}"
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = medal,
                                fontSize = 16.sp,
                                modifier = Modifier.width(28.dp)
                            )
                            Surface(
                                color = safeParseColor(member.colorHex, Color(0xFF3F51B5)),
                                shape = CircleShape,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = member.name.take(1),
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (topStreak > 0) {
                                        stringResource(R.string.done_streak_fmt, completedCount, topStreak)
                                    } else {
                                        stringResource(R.string.done_ready_fmt, completedCount)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = HearthWarmGold.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.pts_fmt, points),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HearthWarmBronze,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditGoalDialog) {
        EditRewardGoalDialog(
            currentTitle = rewardGoalTitle,
            currentPoints = rewardGoalPoints,
            onDismiss = { showEditGoalDialog = false },
            onSave = { title, pts ->
                onUpdateRewardGoal(title, pts)
                showEditGoalDialog = false
            }
        )
    }
}

@Composable
private fun EditRewardGoalDialog(
    currentTitle: String,
    currentPoints: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit
) {
    var title by remember { mutableStateOf(currentTitle) }
    var targetText by remember { mutableStateOf(currentPoints.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_goal_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.edit_goal_reward_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(stringResource(R.string.edit_goal_points_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pts = targetText.toIntOrNull()?.coerceIn(10, 10000) ?: 100
                    if (title.isNotBlank()) {
                        onSave(title.trim(), pts)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze)
            ) {
                Text(stringResource(R.string.btn_save_goal), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
        }
    )
}
