package com.example.ui.views

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FamilyEvent
import com.example.data.Recipe
import com.example.ui.theme.*
import com.example.util.dpadFocusHighlight

@Composable
fun AmbientMuralView(
    events: List<FamilyEvent>,
    recipes: List<Recipe>,
    activeToastNotification: String?,
    onTriggerDinnerBell: () -> Unit
) {
    val timeFormat = remember { java.text.SimpleDateFormat("hh:mm:ss a", java.util.Locale.getDefault()) }
    val dateFormat = remember { java.text.SimpleDateFormat("EEEE, MMMM d, yyyy", java.util.Locale.getDefault()) }
    var photoIndex by remember { mutableIntStateOf(0) }
    var currentTimeStr by remember { mutableStateOf(timeFormat.format(java.util.Date())) }
    var currentDateStr by remember { mutableStateOf(dateFormat.format(java.util.Date())) }

    // Update real-time clock every second & auto-cycle photo frame every 10 seconds
    LaunchedEffect(Unit) {
        var tickCount = 0
        while (true) {
            val now = java.util.Date()
            currentTimeStr = timeFormat.format(now)
            currentDateStr = dateFormat.format(now)
            kotlinx.coroutines.delay(1000)
            tickCount++
            if (tickCount % 10 == 0) {
                photoIndex++
            }
        }
    }

    // Simulated family photo backdrop themes
    val photoBackdrops = listOf(
        Brush.verticalGradient(colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155))),
        Brush.horizontalGradient(colors = listOf(Color(0xFF1F2937), Color(0xFF111827), Color(0xFF374151))),
        Brush.radialGradient(colors = listOf(Color(0xFF2E1065), Color(0xFF0F172A))),
        Brush.verticalGradient(colors = listOf(Color(0xFF064E3B), Color(0xFF022C22), Color(0xFF0F172A)))
    )

    val dinnerRecipe = recipes.firstOrNull { it.isAddedToWeek } ?: recipes.firstOrNull()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ambient_mural_view")
    ) {
        val isMobile = maxWidth < 600.dp

        // Smooth ambient wallpaper crossfade transition
        Crossfade(
            targetState = photoIndex % photoBackdrops.size,
            animationSpec = tween(durationMillis = 700),
            label = "ambientMuralWallpaperCrossfade",
            modifier = Modifier.fillMaxSize()
        ) { bgIndex ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(photoBackdrops[bgIndex])
            )
        }

        if (isMobile) {
            // Mobile optimized view: Stack items vertically inside a scrollable column to prevent overlap
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Clock & Header Info
                item {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = CircleShape,
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Collections,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Real-Time Ambient Display Clock
                        Text(
                            text = currentTimeStr.ifEmpty { "07:30:00 PM" },
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = currentDateStr.ifEmpty { "Thursday, October 24, 2026" },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = HearthWarmGold,
                            letterSpacing = 0.5.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.mural_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = Color.White.copy(alpha = 0.8f),
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            text = stringResource(R.string.mural_subtitle_mobile),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.5f)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = { photoIndex++ },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.dpadFocusHighlight(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_cycle_wallpaper_short), color = Color.White, fontSize = 11.sp)
                        }
                    }
                }

                // Weather and Estimated Commute
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color.Black.copy(alpha = 0.65f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .dpadFocusHighlight(focusable = true)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("☀️ 72°F", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Oakridge", style = MaterialTheme.typography.labelSmall, color = HearthWarmGold)
                            }

                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.DirectionsCar, contentDescription = null, tint = HearthWarmGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(stringResource(R.string.estimated_commute), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.LightGray)
                                    Text(stringResource(R.string.commute_sample_route), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                }
                            }
                        }
                    }
                }

                // What's for Dinner
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color.Black.copy(alpha = 0.65f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .dpadFocusHighlight(focusable = true)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = HearthWarmGold,
                                shape = CircleShape,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(imageVector = Icons.Default.DinnerDining, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(stringResource(R.string.whats_for_dinner), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = HearthWarmGold, letterSpacing = 1.sp)
                                Text(
                                    text = dinnerRecipe?.title ?: "Tuscan Pasta",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = stringResource(R.string.prep_time_fmt, dinnerRecipe?.prepTime ?: "20m"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.LightGray
                                )
                            }
                        }
                    }
                }

                // Schedule Ticker / Quick Dinner Bell Call
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color.Black.copy(alpha = 0.75f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Surface(
                                color = HearthWarmBronze,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.todays_schedule),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (events.isEmpty()) {
                                    Text(stringResource(R.string.no_events_today), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                                } else {
                                    events.take(3).forEach { ev ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("⏰ ${ev.timeLabel}", fontWeight = FontWeight.Bold, color = HearthWarmGold, fontSize = 12.sp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("${ev.title} (${ev.memberName})", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = onTriggerDinnerBell,
                                colors = ButtonDefaults.buttonColors(containerColor = HearthWarmGold, contentColor = Color.Black),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .dpadFocusHighlight(),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.btn_dinner_bell_call), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        } else {
            // Desktop/Tablet landscape full layout
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = CircleShape,
                    modifier = Modifier.size(100.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Collections,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(50.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Real-Time Ambient Display Clock
                Text(
                    text = currentTimeStr.ifEmpty { "07:30:00 PM" },
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 2.sp
                )
                Text(
                    text = currentDateStr.ifEmpty { "Thursday, October 24, 2026" },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = HearthWarmGold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.mural_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White.copy(alpha = 0.8f),
                    letterSpacing = 2.sp
                )
                Text(
                    text = stringResource(R.string.mural_subtitle_tablet),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { photoIndex++ },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.dpadFocusHighlight()
                ) {
                    Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_cycle_wallpaper_long), color = Color.White, fontSize = 12.sp)
                }
            }

            // TOP CORNER WIDGET: Weather & Estimated Time to Destination
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.Black.copy(alpha = 0.65f)
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(24.dp)
                    .width(280.dp)
                    .dpadFocusHighlight(focusable = true)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("☀️ 72°F", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelMedium, color = HearthWarmGold)
                    }

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.DirectionsCar, contentDescription = null, tint = HearthWarmGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(stringResource(R.string.estimated_commute), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.LightGray)
                            Text(stringResource(R.string.commute_sample_route), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }

            // TOP LEFT CORNER: Dinner Menu Preview on TV
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.Black.copy(alpha = 0.65f)
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(24.dp)
                    .width(300.dp)
                    .dpadFocusHighlight(focusable = true)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = HearthWarmGold,
                        shape = CircleShape,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(imageVector = Icons.Default.DinnerDining, contentDescription = null, tint = Color.Black)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(stringResource(R.string.whats_for_dinner), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = HearthWarmGold, letterSpacing = 1.sp)
                        Text(
                            text = dinnerRecipe?.title ?: "Tuscan Pasta",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.prep_time_fmt, dinnerRecipe?.prepTime ?: "20m"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.LightGray
                        )
                    }
                }
            }

            // BOTTOM CORNER: Ticker Tape of Remaining Schedule
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.Black.copy(alpha = 0.75f)
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = HearthWarmBronze,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.todays_schedule_ticker),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        events.take(3).forEach { ev ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("⏰ ${ev.timeLabel}", fontWeight = FontWeight.Bold, color = HearthWarmGold, fontSize = 13.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${ev.title} (${ev.memberName})", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    // Ring Dinner Bell Button on TV
                    Button(
                        onClick = onTriggerDinnerBell,
                        colors = ButtonDefaults.buttonColors(containerColor = HearthWarmGold, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.dpadFocusHighlight()
                    ) {
                        Icon(imageVector = Icons.Default.Restaurant, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_dinner_bell_call), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // INTERRUPTION LAYER: Floating Real-time Toast Banner
        AnimatedVisibility(
            visible = activeToastNotification != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -100 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -100 }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1E293B)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.NotificationsActive, contentDescription = null, tint = HearthWarmGold)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = activeToastNotification ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
