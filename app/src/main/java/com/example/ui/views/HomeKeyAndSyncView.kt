package com.example.ui.views

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FamilyMember
import com.example.kid.KidSafeModeManager
import com.example.sync.KinP2PSyncService
import com.example.ui.components.HomeKeyQrCodeCard
import com.example.ui.theme.HearthWarmBronze
import com.example.ui.theme.HearthWarmGold
import com.example.ui.theme.KinshipSage
import com.example.ui.theme.KinshipSageDark
import com.example.util.HapticFeedbackUtility
import com.example.util.SmartEngagementManager
import com.example.util.dpadFocusHighlight

@Composable
fun HomeKeyAndSyncView(
    members: List<FamilyMember>,
    isKidSafeMode: Boolean,
    homeKey: String = "KIN-8829-HEARTH",
    deviceId: String = "KINSHIP-HUB",
    hasPendingEncryptedRestore: Boolean = false,
    onToggleKidSafeMode: () -> Unit,
    p2pService: KinP2PSyncService? = null,
    kidSafeManager: KidSafeModeManager? = null,
    smartEngagementManager: SmartEngagementManager? = null,
    onUpdateHomeKey: (String) -> Unit = {},
    onGenerateNewHomeKey: () -> Unit = {},
    onExportBackup: (Uri, String?) -> Unit = { _, _ -> },
    onImportBackup: (Uri) -> Unit = {},
    onDecryptPendingBackup: (String) -> Unit = {},
    onCancelPendingBackup: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val haptic = remember { HapticFeedbackUtility(context) }
    val engagementManager = remember(context, smartEngagementManager) {
        smartEngagementManager ?: SmartEngagementManager(context)
    }

    var showPairHomeKeyDialog by remember { mutableStateOf(false) }
    var showEncryptPinDialog by remember { mutableStateOf(false) }
    var pendingExportPin by rememberSaveable { mutableStateOf<String?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri, pendingExportPin)
        }
        pendingExportPin = null
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackup(uri)
        }
    }

    val syncState = p2pService?.syncState?.collectAsStateWithLifecycle()?.value

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("privacy_sync_view"),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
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
                            text = stringResource(R.string.privacy_banner_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinshipSageDark
                        )
                        Text(
                            text = stringResource(R.string.privacy_banner_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 1. Unique QR Code Representing Home Key & Dynamic Pairing Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeKeyQrCodeCard(
                    homeKey = homeKey,
                    deviceId = deviceId,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(homeKey))
                            haptic.playTaskUpdatedHaptic()
                            Toast.makeText(context, "Copied Home Key: $homeKey", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_home_key_button")
                            .dpadFocusHighlight()
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Home Key",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_copy), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = { showPairHomeKeyDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pair_home_key_button")
                            .dpadFocusHighlight()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = stringResource(R.string.btn_pair_key),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_pair_key), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onGenerateNewHomeKey,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rotate_home_key_button")
                            .dpadFocusHighlight()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Autorenew,
                            contentDescription = stringResource(R.string.btn_rotate),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_rotate), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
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
                                    text = stringResource(R.string.p2p_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = KinshipSageDark,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = stringResource(R.string.p2p_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Badge(containerColor = KinshipSage) {
                            Text(
                                text = if (syncState?.isServerRunning == true) {
                                    stringResource(R.string.p2p_active)
                                } else {
                                    stringResource(R.string.p2p_ready)
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = syncState?.syncStatusMessage ?: stringResource(R.string.p2p_listening_default),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        P2PDeviceStatusRow(
                            name = stringResource(R.string.this_household_hub),
                            type = stringResource(R.string.local_listener),
                            status = if (syncState?.isServerRunning == true) {
                                stringResource(R.string.listening_port_8829)
                            } else {
                                stringResource(R.string.starting_socket)
                            },
                            isOnline = syncState?.isServerRunning == true
                        )
                        val peers = syncState?.activePeers.orEmpty()
                        if (peers.isEmpty()) {
                            P2PDeviceStatusRow(
                                name = stringResource(R.string.scanning_lan),
                                type = stringResource(R.string.udp_beacon_8830),
                                status = stringResource(R.string.open_kinship_another),
                                isOnline = false
                            )
                        } else {
                            peers.forEach { peerId ->
                                P2PDeviceStatusRow(
                                    name = peerId,
                                    type = stringResource(R.string.verified_lan_peer),
                                    status = stringResource(R.string.synced_at_fmt, syncState?.lastSyncedAt ?: "—"),
                                    isOnline = true
                                )
                            }
                        }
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
                            text = stringResource(R.string.btn_trigger_p2p_sync),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // 2b. Keyless Local Backup & Restore (Zero Cloud / Zero API Keys)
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
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderZip,
                            contentDescription = null,
                            tint = HearthWarmBronze
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.local_backup_label),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HearthWarmBronze,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = stringResource(R.string.local_backup_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.local_backup_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { showEncryptPinDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_encrypted_backup_button")
                            .dpadFocusHighlight(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(R.string.btn_export_encrypted),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.btn_export_encrypted), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                pendingExportPin = null
                                exportBackupLauncher.launch("kinship_household_backup.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_backup_button")
                                .dpadFocusHighlight(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Upload,
                                contentDescription = stringResource(R.string.btn_plain_json),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.btn_plain_json), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        }

                        Button(
                            onClick = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_backup_button")
                                .dpadFocusHighlight(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KinshipSageDark)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = stringResource(R.string.btn_restore_file),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.btn_restore_file), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 3. Kid-Safe Mode Toggle & Manager Controls
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isKidSafeMode) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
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
                                tint = if (isKidSafeMode) MaterialTheme.colorScheme.onSecondaryContainer else HearthWarmBronze
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.kid_safe_manager_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isKidSafeMode) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.kid_safe_manager_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isKidSafeMode) {
                                MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    Switch(
                        checked = isKidSafeMode,
                        onCheckedChange = { onToggleKidSafeMode() },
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
                        text = stringResource(R.string.community_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.community_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { engagementManager.launchAppShare() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_app_button")
                                .dpadFocusHighlight(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KinshipSageDark)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.share_app),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.share_app), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        }

                        Button(
                            onClick = { engagementManager.launchPlayStoreRating() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rate_app_button")
                                .dpadFocusHighlight(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = stringResource(R.string.rate_app),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.rate_app), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    // Dialog: Enter or Pair Household Home Key
    if (showPairHomeKeyDialog) {
        var keyDraft by remember(homeKey) { mutableStateOf(homeKey) }
        AlertDialog(
            onDismissRequest = { showPairHomeKeyDialog = false },
            title = { Text(stringResource(R.string.pair_key_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.pair_key_dialog_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it.uppercase() },
                        label = { Text(stringResource(R.string.pair_key_input_label)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pair_home_key_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateHomeKey(keyDraft)
                        showPairHomeKeyDialog = false
                    },
                    enabled = keyDraft.trim().length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze)
                ) {
                    Text(stringResource(R.string.btn_pair_device), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPairHomeKeyDialog = false }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }

    // Dialog: Set Household PIN for AES-256-GCM Encrypted Export
    if (showEncryptPinDialog) {
        var pinDraft by remember { mutableStateOf("") }
        var confirmPinDraft by remember { mutableStateOf("") }
        val isPinValid = pinDraft.length >= 4 && pinDraft == confirmPinDraft
        AlertDialog(
            onDismissRequest = { showEncryptPinDialog = false },
            title = { Text(stringResource(R.string.encrypt_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.encrypt_dialog_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = { pinDraft = it },
                        label = { Text(stringResource(R.string.pin_input_label)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPinDraft,
                        onValueChange = { confirmPinDraft = it },
                        label = { Text(stringResource(R.string.confirm_pin_label)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingExportPin = pinDraft
                        showEncryptPinDialog = false
                        exportBackupLauncher.launch("kinship_encrypted_backup.json")
                    },
                    enabled = isPinValid,
                    colors = ButtonDefaults.buttonColors(containerColor = HearthWarmBronze)
                ) {
                    Text(stringResource(R.string.btn_choose_save_location), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEncryptPinDialog = false }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }

    // Dialog: Unlock Encrypted Backup with Household PIN
    if (hasPendingEncryptedRestore) {
        var unlockPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = onCancelPendingBackup,
            title = { Text(stringResource(R.string.unlock_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.unlock_dialog_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = unlockPin,
                        onValueChange = { unlockPin = it },
                        label = { Text(stringResource(R.string.pin_input_label)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_backup_pin_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onDecryptPendingBackup(unlockPin) },
                    enabled = unlockPin.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = KinshipSageDark)
                ) {
                    Text(stringResource(R.string.btn_decrypt_restore), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelPendingBackup) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }
}

@Composable
private fun P2PDeviceStatusRow(name: String, type: String, status: String, isOnline: Boolean = true) {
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
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(text = type, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${if (isOnline) "🟢" else "🟡"} $status",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isOnline) KinshipSageDark else HearthWarmBronze
            )
        }
    }
}
