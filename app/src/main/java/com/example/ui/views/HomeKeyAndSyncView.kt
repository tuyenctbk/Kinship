package com.example.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FamilyMember
import com.example.kid.KidSafeModeManager
import com.example.sync.KinP2PSyncService
import com.example.ui.components.HomeKeyQrCodeCard
import com.example.ui.theme.HearthWarmBronze
import com.example.ui.theme.HearthWarmGold
import com.example.ui.theme.KinshipSage
import com.example.ui.theme.KinshipSageDark
import com.example.util.HapticFeedbackUtility
import com.example.util.dpadFocusHighlight

@Composable
fun HomeKeyAndSyncView(
    members: List<FamilyMember>,
    isKidSafeMode: Boolean,
    onToggleKidSafeMode: () -> Unit,
    p2pService: KinP2PSyncService? = null,
    kidSafeManager: KidSafeModeManager? = null
) {
    val context = LocalContext.current
    val haptic = remember { HapticFeedbackUtility(context) }
    var homeKey by remember { mutableStateOf("KIN-8829-HEARTH") }
    var deviceId by remember { mutableStateOf("TABLET-KITCHEN-8829") }

    val syncState = p2pService?.syncState?.collectAsState()?.value

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("privacy_sync_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Privacy Banner
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = KinshipSageDark.copy(alpha = 0.12f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = KinshipSageDark,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "PRIVACY-FIRST LIVING INFRASTRUCTURE",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinshipSageDark
                        )
                        Text(
                            text = "Zero corporate tracking, no user ads, direct local Kin-Sync.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 1. Unique QR Code Representing Home Key & Local Device ID
        item {
            HomeKeyQrCodeCard(
                homeKey = homeKey,
                deviceId = deviceId,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 2. Peer-to-Peer Kin-Sync Status over Local Network
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.WifiTethering,
                                contentDescription = null,
                                tint = KinshipSage
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "PEER-TO-PEER KIN-SYNC",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = KinshipSageDark,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Socket & UDP Local Wi-Fi Mesh",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Badge(containerColor = KinshipSage) {
                            Text(
                                text = if (syncState?.isServerRunning == true) "P2P ACTIVE" else "P2P READY",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = syncState?.syncStatusMessage ?: "Local P2P socket listening on port 8829",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        P2PDeviceStatusRow(
                            name = "Kitchen Command Hub",
                            type = "Primary Tablet",
                            status = "Listening on Socket 8829"
                        )
                        P2PDeviceStatusRow(
                            name = "Pocket Pulse Mobile (Maya)",
                            type = "Connected Peer",
                            status = "Last synced ${syncState?.lastSyncedAt ?: "1m ago"}"
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            p2pService?.triggerManualSync()
                            haptic.playSyncPulseHaptic()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .dpadFocusHighlight(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = KinshipSageDark)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TRIGGER P2P NETWORK SYNC PULSE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // 3. Kid-Safe Mode Toggle & Manager Controls
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isKidSafeMode) Color(0xFFFEF3C7) else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ChildCare,
                                contentDescription = null,
                                tint = HearthWarmBronze
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "KID-SAFE MODE MANAGER",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isKidSafeMode) Color(0xFF78350F) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Hides admin panels, external links, and recipe settings. Displays assigned chores and a prominent 'Call Parents' button.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isKidSafeMode) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Switch(
                        checked = isKidSafeMode,
                        onCheckedChange = {
                            onToggleKidSafeMode()
                            kidSafeManager?.toggleKidSafeMode(!isKidSafeMode)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = HearthWarmGold,
                            checkedTrackColor = HearthWarmBronze
                        )
                    )
                }
            }
        }

        // 4. Community & Sharing Hub
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "COMMUNITY & FAMILY SHARING",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Loved using Kinship? Share it with other households or rate us on Google Play.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                val manager = com.example.util.SmartEngagementManager(context)
                                manager.launchAppShare()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .dpadFocusHighlight(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KinshipSageDark)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Share App", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Button(
                            onClick = {
                                val manager = com.example.util.SmartEngagementManager(context)
                                manager.launchPlayStoreRating()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .dpadFocusHighlight(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Rate App", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun P2PDeviceStatusRow(name: String, type: String, status: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(text = type, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "🟢 $status",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = KinshipSageDark
            )
        }
    }
}
