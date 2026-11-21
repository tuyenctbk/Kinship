package com.example.sync

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import com.example.data.KinshipRepository
import com.example.util.HapticFeedbackUtility
import com.example.util.HouseholdBackupManager
import com.example.widget.KinshipAppWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class P2PSyncState(
    val isServerRunning: Boolean = false,
    val connectedPeersCount: Int = 0,
    val activePeers: List<String> = emptyList(),
    val lastSyncedAt: String = "Never",
    val syncStatusMessage: String = "Idle - Wi-Fi P2P Ready",
    val isSyncingNow: Boolean = false
)

class KinP2PSyncService(
    private val context: Context,
    private val repository: KinshipRepository,
    val deviceId: String = "DEV-${(1000..9999).random()}",
    @Volatile var homeKey: String = "KIN-8829-HEARTH"
) {

    fun updateHomeKey(newHomeKey: String) {
        val cleaned = newHomeKey.trim().uppercase()
        if (cleaned.length < 4) return
        homeKey = cleaned
        peerIpByDeviceId.clear()
        _syncState.value = _syncState.value.copy(
            activePeers = emptyList(),
            connectedPeersCount = 0,
            syncStatusMessage = "Paired to Home Key $cleaned • Scanning LAN..."
        )
        broadcastDiscoveryBeacon()
    }

    private val syncPort = 8829
    private val udpBeaconPort = 8830

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var udpSocket: DatagramSocket? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    // Maps discovered peer deviceId -> reachable LAN IP address
    private val peerIpByDeviceId = ConcurrentHashMap<String, String>()

    private val hapticUtility by lazy { HapticFeedbackUtility(context) }

    private val _syncState = MutableStateFlow(P2PSyncState())
    val syncState: StateFlow<P2PSyncState> = _syncState.asStateFlow()

    var onDinnerBellSignalReceived: ((sender: String) -> Unit)? = null

    fun startP2PService() {
        if (_syncState.value.isServerRunning) return

        acquireMulticastLock()

        scope.launch { startTcpListener() }
        scope.launch { startUdpBeaconListener() }
        scope.launch { startPeriodicBeaconBroadcast() }

        _syncState.value = _syncState.value.copy(
            isServerRunning = true,
            syncStatusMessage = "Listening on Local Wi-Fi (Port $syncPort)"
        )
    }

    fun stopP2PService() {
        try {
            serverSocket?.close()
            serverSocket = null
            udpSocket?.close()
            udpSocket = null
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
            multicastLock = null
        } catch (e: Exception) {
            Log.e("KinP2PSyncService", "Error stopping sockets", e)
        }
        scope.cancel()
        _syncState.value = _syncState.value.copy(
            isServerRunning = false,
            syncStatusMessage = "Stopped"
        )
    }

    /**
     * Triggers a manual Peer-to-Peer sync push of the current local Room snapshot to discovered LAN peers.
     */
    fun triggerManualSync() {
        scope.launch {
            _syncState.value = _syncState.value.copy(
                isSyncingNow = true,
                syncStatusMessage = "Broadcasting P2P Sync Snapshot..."
            )
            val syncData = buildLocalSyncPayload()
            val deliveredCount = broadcastSyncToPeers(syncData)

            val nowStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val statusMsg = if (deliveredCount > 0) {
                "Synced with $deliveredCount local peer(s) at $nowStr"
            } else {
                "Local Wi-Fi beacon pulsed at $nowStr (no nearby peers yet)"
            }

            _syncState.value = _syncState.value.copy(
                isSyncingNow = false,
                lastSyncedAt = nowStr,
                syncStatusMessage = statusMsg
            )
            hapticUtility.playSyncPulseHaptic()
        }
    }

    private suspend fun startTcpListener() = withContext(Dispatchers.IO) {
        try {
            serverSocket = ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(syncPort))
            }
            while (isActive && serverSocket?.isClosed == false) {
                val clientSocket = serverSocket?.accept() ?: continue
                handleIncomingPeerConnection(clientSocket)
            }
        } catch (e: Exception) {
            Log.e("KinP2PSyncService", "TCP Listener stopped", e)
        }
    }

    private fun handleIncomingPeerConnection(socket: Socket) {
        scope.launch(Dispatchers.IO) {
            try {
                socket.soTimeout = 5000
                val remoteIp = socket.inetAddress?.hostAddress
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                val writer = PrintWriter(socket.getOutputStream(), true)

                val requestJsonStr = reader.readLine()
                if (!requestJsonStr.isNullOrBlank()) {
                    val requestObj = JSONObject(requestJsonStr)
                    val incomingKey = requestObj.optString("homeKey", "")
                    if (incomingKey != homeKey) {
                        writer.println(JSONObject().put("status", "REJECTED_KEY").toString())
                        return@launch
                    }

                    val senderDevice = requestObj.optString("deviceId", remoteIp ?: "Unknown")
                    if (!remoteIp.isNullOrBlank() && senderDevice != deviceId) {
                        updatePeerDiscovered(senderDevice, remoteIp)
                    }

                    processSyncPayload(requestObj)

                    val response = JSONObject().apply {
                        put("status", "OK")
                        put("deviceId", deviceId)
                        put("homeKey", homeKey)
                        put("timestamp", System.currentTimeMillis())
                    }
                    writer.println(response.toString())
                }
            } catch (e: Exception) {
                Log.e("KinP2PSyncService", "Error handling socket client", e)
            } finally {
                try { socket.close() } catch (_: Exception) {}
            }
        }
    }

    private suspend fun startUdpBeaconListener() = withContext(Dispatchers.IO) {
        try {
            udpSocket = DatagramSocket(null).apply {
                reuseAddress = true
                bind(InetSocketAddress(udpBeaconPort))
                broadcast = true
                soTimeout = 3000
            }
            val buffer = ByteArray(1024)

            while (isActive && udpSocket?.isClosed == false) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    udpSocket?.receive(packet)
                    val beaconMsg = String(packet.data, 0, packet.length)

                    if (beaconMsg.startsWith("KINSHIP_BEACON::")) {
                        val senderIp = packet.address.hostAddress ?: continue
                        val parts = beaconMsg.split("::")
                        val beaconHomeKey = parts.getOrNull(1).orEmpty()
                        val senderDevice = parts.getOrNull(2).orEmpty().ifBlank { senderIp }

                        if (beaconHomeKey == homeKey && senderDevice != deviceId) {
                            updatePeerDiscovered(senderDevice, senderIp)
                        }
                    }
                } catch (_: SocketTimeoutException) {
                    // Timeout expected for polling loop
                }
            }
        } catch (e: Exception) {
            Log.e("KinP2PSyncService", "UDP Listener stopped", e)
        }
    }

    private fun broadcastDiscoveryBeacon() {
        scope.launch(Dispatchers.IO) {
            sendSingleBeaconPacket()
        }
    }

    private fun sendSingleBeaconPacket() {
        try {
            val beaconPayload = "KINSHIP_BEACON::$homeKey::$deviceId".toByteArray(Charsets.UTF_8)
            val broadcastAddr = InetAddress.getByName("255.255.255.255")
            val packet = DatagramPacket(beaconPayload, beaconPayload.size, broadcastAddr, udpBeaconPort)
            udpSocket?.send(packet)
        } catch (_: Exception) {
            // Ignore broadcast failure when offline
        }
    }

    private suspend fun startPeriodicBeaconBroadcast() = withContext(Dispatchers.IO) {
        while (isActive) {
            sendSingleBeaconPacket()
            delay(10_000)
        }
    }

    private suspend fun broadcastSyncToPeers(syncPayload: JSONObject): Int = withContext(Dispatchers.IO) {
        val payloadStr = syncPayload.toString()
        var delivered = 0

        for ((_, peerIp) in peerIpByDeviceId) {
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(peerIp, syncPort), 2000)
                    socket.soTimeout = 2000
                    val writer = PrintWriter(socket.getOutputStream(), true)
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                    writer.println(payloadStr)
                    val ackLine = reader.readLine()
                    val ackOk = if (!ackLine.isNullOrBlank()) {
                        runCatching { JSONObject(ackLine).optString("status") == "OK" }.getOrDefault(false)
                    } else {
                        false
                    }
                    if (ackOk) {
                        delivered++
                    }
                }
            } catch (_: Exception) {
                // Peer temporarily unreachable on LAN
            }
        }
        delivered
    }

    private suspend fun buildLocalSyncPayload(): JSONObject {
        val snapshot = repository.exportBackupSnapshot()
        val snapshotJson = HouseholdBackupManager.serialize(snapshot)
        return JSONObject().apply {
            put("homeKey", homeKey)
            put("deviceId", deviceId)
            put("timestamp", System.currentTimeMillis())
            put("action", "SYNC_DELTA")
            put("snapshot", snapshotJson)
        }
    }

    /**
     * Broadcasts a Dinner Bell signal to all discovered local peers on the home network.
     */
    fun broadcastDinnerBellSignal(senderName: String) {
        scope.launch {
            val payload = JSONObject().apply {
                put("homeKey", homeKey)
                put("deviceId", deviceId)
                put("senderName", senderName)
                put("timestamp", System.currentTimeMillis())
                put("action", "DINNER_BELL")
                put("message", "DINNER IS READY!")
            }
            broadcastSyncToPeers(payload)
        }
    }

    private suspend fun processSyncPayload(json: JSONObject) {
        val senderDevice = json.optString("deviceId", "Unknown")
        val action = json.optString("action", "SYNC_DELTA")
        val timestampStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

        if (action == "DINNER_BELL") {
            val senderName = json.optString("senderName", senderDevice)
            onDinnerBellSignalReceived?.invoke(senderName)
            _syncState.value = _syncState.value.copy(
                lastSyncedAt = timestampStr,
                syncStatusMessage = "🔔 DINNER BELL SIGNAL from $senderName"
            )
            return
        }

        val snapshotStr = json.optString("snapshot", "")
        if (snapshotStr.isNotBlank()) {
            runCatching {
                val restoredData = HouseholdBackupManager.deserialize(snapshotStr)
                repository.restoreBackupSnapshot(restoredData)
                KinshipAppWidgetProvider.requestWidgetUpdate(context)
            }.onFailure { e ->
                Log.w("KinP2PSyncService", "Could not apply incoming snapshot delta", e)
            }
        }

        _syncState.value = _syncState.value.copy(
            lastSyncedAt = timestampStr,
            syncStatusMessage = "Synced household data from $senderDevice at $timestampStr"
        )
        hapticUtility.playSyncPulseHaptic()
    }

    private fun updatePeerDiscovered(peerName: String, peerIp: String) {
        peerIpByDeviceId[peerName] = peerIp
        val peerLabels = peerIpByDeviceId.entries.map { (id, ip) -> "$id ($ip)" }
        val nowStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        _syncState.value = _syncState.value.copy(
            connectedPeersCount = peerLabels.size,
            activePeers = peerLabels,
            lastSyncedAt = nowStr,
            syncStatusMessage = "Connected to ${peerLabels.size} Kinship Peer(s)"
        )
    }

    private fun acquireMulticastLock() {
        try {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wifi?.createMulticastLock("KinshipMulticastLock")?.apply {
                setReferenceCounted(true)
                acquire()
            }
        } catch (e: Exception) {
            Log.e("KinP2PSyncService", "Could not acquire MulticastLock", e)
        }
    }
}
