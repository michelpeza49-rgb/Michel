package com.example.game.network

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket

data class RemoteLanPlayerState(
    val connected: Boolean = false,
    val statusMessage: String = "Non connecté",
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 26f,
    val yawRad: Float = 0f,
    val hp: Int = 100,
    val kills: Int = 0
)

/**
 * Real TCP socket LAN multiplayer sync for players on the same Wi-Fi network.
 */
class LanMultiplayerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val port = 45678

    private val _remoteState = MutableStateFlow(RemoteLanPlayerState())
    val remoteState: StateFlow<RemoteLanPlayerState> = _remoteState.asStateFlow()

    private var networkJob: Job? = null
    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var writer: PrintWriter? = null

    fun getLocalIpAddress(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return addr.hostAddress ?: "127.0.0.1"
                    }
                }
            }
            "127.0.0.1"
        } catch (_: Exception) {
            "127.0.0.1"
        }
    }

    fun startHost() {
        stop()
        val ip = getLocalIpAddress()
        _remoteState.value = RemoteLanPlayerState(
            connected = false,
            statusMessage = "Hôte actif sur $ip:$port — En attente d'un joueur…"
        )
        networkJob = scope.launch {
            try {
                val ss = ServerSocket(port)
                serverSocket = ss
                val sock = ss.accept()
                clientSocket = sock
                handleConnectedSocket(sock, "Joueur LAN connecté !")
            } catch (e: Exception) {
                if (isActive) {
                    _remoteState.value = _remoteState.value.copy(
                        connected = false,
                        statusMessage = "Hôte LAN arrêté (${e.localizedMessage ?: "erreur"})"
                    )
                }
            }
        }
    }

    fun connectToHost(hostIp: String) {
        stop()
        val cleanIp = hostIp.trim()
        if (cleanIp.isBlank()) return
        _remoteState.value = RemoteLanPlayerState(
            connected = false,
            statusMessage = "Connexion à $cleanIp:$port…"
        )
        networkJob = scope.launch {
            try {
                val sock = Socket(cleanIp, port)
                clientSocket = sock
                handleConnectedSocket(sock, "Connecté à l'hôte $cleanIp !")
            } catch (e: Exception) {
                if (isActive) {
                    _remoteState.value = _remoteState.value.copy(
                        connected = false,
                        statusMessage = "Impossible de joindre $cleanIp (${e.localizedMessage ?: "délai"})"
                    )
                }
            }
        }
    }

    private suspend fun handleConnectedSocket(sock: Socket, connectedMsg: String) {
        writer = PrintWriter(sock.getOutputStream(), true)
        val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
        _remoteState.value = _remoteState.value.copy(connected = true, statusMessage = connectedMsg)

        while (scope.isActive && !sock.isClosed) {
            val line = reader.readLine() ?: break
            val parts = line.split(',')
            if (parts.size >= 6) {
                _remoteState.value = _remoteState.value.copy(
                    connected = true,
                    x = parts[0].toFloatOrNull() ?: 0f,
                    y = parts[1].toFloatOrNull() ?: 0f,
                    z = parts[2].toFloatOrNull() ?: 26f,
                    yawRad = parts[3].toFloatOrNull() ?: 0f,
                    hp = parts[4].toIntOrNull() ?: 100,
                    kills = parts[5].toIntOrNull() ?: 0
                )
            }
        }
        _remoteState.value = _remoteState.value.copy(connected = false, statusMessage = "Session LAN terminée")
    }

    fun sendLocalState(x: Float, y: Float, z: Float, yawRad: Float, hp: Int, kills: Int) {
        val w = writer ?: return
        scope.launch {
            runCatching {
                w.println("$x,$y,$z,$yawRad,$hp,$kills")
            }
        }
    }

    fun stop() {
        networkJob?.cancel()
        networkJob = null
        runCatching { writer?.close() }
        writer = null
        runCatching { clientSocket?.close() }
        clientSocket = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _remoteState.value = RemoteLanPlayerState()
    }
}
