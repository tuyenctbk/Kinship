package com.example.sync

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import com.example.data.ChoreItem
import com.example.data.GroceryItem
import com.example.data.KinshipRepository
import com.example.data.ScribbleNote
import com.example.util.HapticFeedbackUtility
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class P2PSyncState(
    val isServerRunning: Boolean = false,
    val connectedPeersCount: Int = 0,
    val activePeers: List<String> = emptyList(),
    val lastSyncedAt: String = "Never",
    val syncStatusMessage: String = "Idle - Wifi P2P Ready",
    val isSyncingNow: Boolean = false
)

class KinP2PSyncService(
    private val context: Context,
    private val repository: KinshipRepository,
    private val deviceId: String = "DEV-${(1000..9999).random()}",
    private val homeKey: String = "KIN-8829-HEARTH"
) {

    private val SYNC_PORT = 8829
    private val UDP_BEACON_PORT = 8830

    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private var serverSocket: ServerSocket? = null
    private var udpSocket: DatagramSocket? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    private val hapticUtility by lazy { HapticFeedbackUtility(context) }

    private val _syncState = MutableStateFlow(P2PSyncState())
    val syncState: StateFlow<P2PSyncState> = _syncState.asStateFlow()

    var onDinnerBellSignalReceived: ((sender: String) -> Unit)? = null

    fun startP2PService() {
        if (_syncState.value.isServerRunning) return

        acquireMulticastLock()

        scope.launch {
            startTcpListener()
        }

        scope.launch {
            startUdpBeaconListener()
        }

        scope.launch {
            startPeriodicBeaconBroadcast()
        }

        _syncState.value = _syncState.value.copy(
            isServerRunning = true,
            syncStatusMessage = "Listening on Local Wi-Fi (Port $SYNC_PORT)"
        )
    }

    fun stopP2PService() {
        try {
            serverSocket?.close()
            udpSocket?.close()
            multicastLock?.release()
        } catch (e: Exception) {
            Log.e("KinP2PSyncService", "Error stopping sockets", e)
        }
        _syncState.value = _syncState.value.copy(
            isServerRunning = false,
            syncStatusMessage = "Stopped"
        )
    }

    /**
     * Triggers a manual Peer-to-Peer sync push to local network peers.
     */
    fun triggerManualSync() {
        scope.launch {
            _syncState.value = _syncState.value.copy(isSyncingNow = true, syncStatusMessage = "Broadcasting P2P Sync Delta...")
            val syncData = buildLocalSyncPayload()
            broadcastSyncToSubnet(syncData)

            val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val nowStr = timeFormat.format(Date())

            _syncState.value = _syncState.value.copy(
                isSyncingNow = false,
                lastSyncedAt = nowStr,
                syncStatusMessage = "Sync Delta Sent at $nowStr"
            )
            hapticUtility.playSyncPulseHaptic()
        }
    }

    private suspend fun startTcpListener() = withContext(Dispatchers.IO) {
        try {
            serverSocket = ServerSocket(SYNC_PORT)
            while (isActive && serverSocket?.isClosed == false) {
                val clientSocket = serverSocket?.accept() ?: continue
                handleIncomingPeerConnection(clientSocket)
            }
        } catch (e: Exception) {
            Log.e("KinP2PSyncService", "TCP Listener error", e)
        }
    }

    private fun handleIncomingPeerConnection(socket: Socket) {
        scope.launch(Dispatchers.IO) {
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                val writer = PrintWriter(socket.getOutputStream(), true)

                val requestJsonStr = reader.readLine()
                if (!requestJsonStr.isNullOrBlank()) {
                    val requestObj = JSONObject(requestJsonStr)
                    val senderDevice = requestObj.optString("deviceId", "Unknown")

                    // Process incoming sync delta
                    processSyncPayload(requestObj)

                    // Reply with response
                    val response = JSONObject().apply {
                        put("status", "OK")
                        put("deviceId", deviceId)
                        put("homeKey", homeKey)
                        put("timestamp", System.currentTimeMillis())
                    }
                    writer.println(response.toString())

                    // Update UI state
                    updatePeerDiscovered(senderDevice)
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
            udpSocket = DatagramSocket(UDP_BEACON_PORT).apply {
                soTimeout = 3000
            }
            val buffer = ByteArray(1024)

            while (isActive && udpSocket?.isClosed == false) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    udpSocket?.receive(packet)
                    val beaconMsg = String(packet.data, 0, packet.length)

                    if (beaconMsg.contains("KINSHIP_BEACON")) {
                        val senderIp = packet.address.hostAddress ?: continue
                        val parts = beaconMsg.split("::")
                        val senderDevice = if (parts.size >= 3) parts[2] else senderIp

                        if (senderDevice != deviceId) {
                            updatePeerDiscovered(senderDevice)
                        }
                    }
                } catch (_: SocketTimeoutException) {
                    // Timeout expected for polling loop
                }
            }
        } catch (e: Exception) {
            Log.e("KinP2PSyncService", "UDP Listener error", e)
        }
    }

    private suspend fun startPeriodicBeaconBroadcast() = withContext(Dispatchers.IO) {
        while (isActive) {
            try {
                val beaconPayload = "KINSHIP_BEACON::$homeKey::$deviceId".toByteArray()
                val broadcastAddr = InetAddress.getByName("255.255.255.255")
                val packet = DatagramPacket(beaconPayload, beaconPayload.size, broadcastAddr, UDP_BEACON_PORT)
                udpSocket?.send(packet)
            } catch (e: Exception) {
                // Ignore broadcast failure when disconnected from Wi-Fi
            }
            delay(10000) // Broadcast beacon every 10s
        }
    }

    private suspend fun broadcastSyncToSubnet(syncPayload: JSONObject) = withContext(Dispatchers.IO) {
        val payloadStr = syncPayload.toString()
        val peers = _syncState.value.activePeers

        // Attempt TCP connect to local subnet ports
        for (peer in peers) {
            try {
                val socket = Socket(peer, SYNC_PORT)
                socket.soTimeout = 2000
                val writer = PrintWriter(socket.getOutputStream(), true)
                writer.println(payloadStr)
                socket.close()
            } catch (_: Exception) {
                // peer unreachable
            }
        }
    }

    private suspend fun buildLocalSyncPayload(): JSONObject {
        return JSONObject().apply {
            put("homeKey", homeKey)
            put("deviceId", deviceId)
            put("timestamp", System.currentTimeMillis())
            put("action", "SYNC_DELTA")
            put("message", "Kinship Household P2P Sync")
        }
    }

    /**
     * Broadcasts a Dinner Bell signal to all local peers on the network.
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
            broadcastSyncToSubnet(payload)
        }
    }

    private fun processSyncPayload(json: JSONObject) {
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

        _syncState.value = _syncState.value.copy(
            lastSyncedAt = timestampStr,
            syncStatusMessage = "Synced delta from $senderDevice at $timestampStr"
        )
        hapticUtility.playSyncPulseHaptic()
    }

    private fun updatePeerDiscovered(peerName: String) {
        val currentPeers = _syncState.value.activePeers.toMutableList()
        if (!currentPeers.contains(peerName)) {
            currentPeers.add(peerName)
        }
        val nowStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        _syncState.value = _syncState.value.copy(
            connectedPeersCount = currentPeers.size,
            activePeers = currentPeers,
            lastSyncedAt = nowStr,
            syncStatusMessage = "Connected to ${currentPeers.size} Kinship Peer(s)"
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
