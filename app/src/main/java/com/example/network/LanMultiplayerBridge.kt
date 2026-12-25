package com.example.network

import com.example.model.LanBridgeStatus
import com.example.model.LanPeerInfo
import com.example.model.Squad
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

sealed class LanMessage {
  data class Join(
    val playerId: String,
    val playerName: String,
    val roomCode: String,
    val squad: Squad,
    val hp: Int,
  ) : LanMessage()

  data class Hit(
    val attackerId: String,
    val attackerName: String,
    val victimId: String,
    val damage: Int,
    val weaponShort: String,
    val roomCode: String,
  ) : LanMessage()

  data class StateSync(
    val playerId: String,
    val playerName: String,
    val roomCode: String,
    val squad: Squad,
    val hp: Int,
    val kills: Int,
    val deaths: Int,
  ) : LanMessage()
}

/**
 * Lightweight local LAN UDP broadcast bridge (port 45454) for nearby Android devices on the same Wi-Fi/hotspot.
 * No external server or heavy networking dependency required.
 */
class LanMultiplayerBridge {
  companion object {
    const val BROADCAST_PORT = 45454
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var listenJob: Job? = null
  private var heartbeatJob: Job? = null
  private var socket: DatagramSocket? = null

  private val _status = MutableStateFlow(LanBridgeStatus(localIp = resolveLocalIpv4()))
  val status: StateFlow<LanBridgeStatus> = _status.asStateFlow()

  private val _incoming = MutableSharedFlow<LanMessage>(extraBufferCapacity = 32)
  val incoming: SharedFlow<LanMessage> = _incoming.asSharedFlow()

  private var localPlayerId: String = "p_local"

  fun start(
    roomCode: String,
    playerId: String,
    playerName: String,
    squad: Squad,
    hpProvider: () -> Int,
  ) {
    stop()
    localPlayerId = playerId
    val ip = resolveLocalIpv4()
    _status.update {
      it.copy(
        isListening = true,
        localIp = ip,
        lastEvent = "Binding UDP broadcast :$BROADCAST_PORT for room $roomCode",
      )
    }

    listenJob = scope.launch {
      try {
        val sock = DatagramSocket(BROADCAST_PORT).apply {
          broadcast = true
          reuseAddress = true
        }
        socket = sock
        val buffer = ByteArray(2048)
        _status.update { it.copy(lastEvent = "Listening on LAN :$BROADCAST_PORT ($roomCode)") }
        while (isActive) {
          val packet = DatagramPacket(buffer, buffer.size)
          sock.receive(packet)
          val raw = String(packet.data, 0, packet.length, Charsets.UTF_8)
          val senderIp = packet.address?.hostAddress ?: "LAN"
          handlePacket(raw, senderIp, roomCode)
        }
      } catch (t: Throwable) {
        if (isActive) {
          _status.update {
            it.copy(
              isListening = false,
              lastEvent = "LAN preview fallback: ${t.message ?: "Socket unavailable"}",
            )
          }
        }
      }
    }

    heartbeatJob = scope.launch {
      while (isActive) {
        broadcastJoin(playerId, playerName, roomCode, squad, hpProvider())
        pruneStalePeers()
        delay(2500L)
      }
    }
  }

  fun stop() {
    heartbeatJob?.cancel()
    heartbeatJob = null
    listenJob?.cancel()
    listenJob = null
    try {
      socket?.close()
    } catch (_: Throwable) {
    }
    socket = null
    _status.update {
      it.copy(
        isListening = false,
        lastEvent = "LAN bridge stopped",
      )
    }
  }

  fun broadcastJoin(
    playerId: String,
    playerName: String,
    roomCode: String,
    squad: Squad,
    hp: Int,
  ) {
    val json = JSONObject()
      .put("type", "JOIN")
      .put("playerId", playerId)
      .put("playerName", playerName)
      .put("roomCode", roomCode)
      .put("squad", squad.name)
      .put("hp", hp)
    sendBroadcast(json.toString())
  }

  fun broadcastHit(
    attackerId: String,
    attackerName: String,
    victimId: String,
    damage: Int,
    weaponShort: String,
    roomCode: String,
  ) {
    val json = JSONObject()
      .put("type", "HIT")
      .put("attackerId", attackerId)
      .put("attackerName", attackerName)
      .put("victimId", victimId)
      .put("damage", damage)
      .put("weaponShort", weaponShort)
      .put("roomCode", roomCode)
    sendBroadcast(json.toString())
  }

  fun broadcastStateSync(
    playerId: String,
    playerName: String,
    roomCode: String,
    squad: Squad,
    hp: Int,
    kills: Int,
    deaths: Int,
  ) {
    val json = JSONObject()
      .put("type", "SYNC")
      .put("playerId", playerId)
      .put("playerName", playerName)
      .put("roomCode", roomCode)
      .put("squad", squad.name)
      .put("hp", hp)
      .put("kills", kills)
      .put("deaths", deaths)
    sendBroadcast(json.toString())
  }

  private fun sendBroadcast(payload: String) {
    scope.launch {
      try {
        val sock = socket ?: return@launch
        val bytes = payload.toByteArray(Charsets.UTF_8)
        val packet = DatagramPacket(
          bytes,
          bytes.size,
          InetAddress.getByName("255.255.255.255"),
          BROADCAST_PORT,
        )
        sock.send(packet)
        _status.update {
          it.copy(packetsSent = it.packetsSent + 1)
        }
      } catch (_: Throwable) {
        // Ignore broadcast errors in isolated emulator sandboxes
      }
    }
  }

  private fun handlePacket(raw: String, senderIp: String, activeRoom: String) {
    try {
      val json = JSONObject(raw)
      val roomCode = json.optString("roomCode", "")
      if (roomCode != activeRoom) return

      val type = json.optString("type", "")
      when (type) {
        "JOIN" -> {
          val playerId = json.optString("playerId")
          if (playerId.isBlank() || playerId == localPlayerId) return
          val name = json.optString("playerName", "PEER")
          val squad = runCatching { Squad.valueOf(json.optString("squad", "BRAVO")) }.getOrDefault(Squad.BRAVO)
          val hp = json.optInt("hp", 200)
          upsertPeer(LanPeerInfo(playerId, name, senderIp, roomCode, squad, hp, System.currentTimeMillis()))
          _incoming.tryEmit(LanMessage.Join(playerId, name, roomCode, squad, hp))
          _status.update {
            it.copy(
              packetsReceived = it.packetsReceived + 1,
              lastEvent = "Peer joined: $name ($senderIp)",
            )
          }
        }

        "HIT" -> {
          val attackerId = json.optString("attackerId")
          if (attackerId == localPlayerId) return
          val attackerName = json.optString("attackerName", "PEER")
          val victimId = json.optString("victimId")
          val damage = json.optInt("damage", 0)
          val weaponShort = json.optString("weaponShort", "PULSE")
          _incoming.tryEmit(LanMessage.Hit(attackerId, attackerName, victimId, damage, weaponShort, roomCode))
          _status.update {
            it.copy(
              packetsReceived = it.packetsReceived + 1,
              lastEvent = "LAN hit packet: $attackerName -> $victimId (-$damage)",
            )
          }
        }

        "SYNC" -> {
          val playerId = json.optString("playerId")
          if (playerId.isBlank() || playerId == localPlayerId) return
          val name = json.optString("playerName", "PEER")
          val squad = runCatching { Squad.valueOf(json.optString("squad", "BRAVO")) }.getOrDefault(Squad.BRAVO)
          val hp = json.optInt("hp", 200)
          val kills = json.optInt("kills", 0)
          val deaths = json.optInt("deaths", 0)
          upsertPeer(LanPeerInfo(playerId, name, senderIp, roomCode, squad, hp, System.currentTimeMillis()))
          _incoming.tryEmit(LanMessage.StateSync(playerId, name, roomCode, squad, hp, kills, deaths))
          _status.update { it.copy(packetsReceived = it.packetsReceived + 1) }
        }
      }
    } catch (_: Throwable) {
      // Ignore malformed LAN packet
    }
  }

  private fun upsertPeer(peer: LanPeerInfo) {
    _status.update { state ->
      val updated = state.peers.filterNot { it.playerId == peer.playerId } + peer
      state.copy(peers = updated.sortedBy { it.playerName })
    }
  }

  private fun pruneStalePeers() {
    val cutoff = System.currentTimeMillis() - 10_000L
    _status.update { state ->
      state.copy(peers = state.peers.filter { it.lastSeenMs >= cutoff })
    }
  }

  private fun resolveLocalIpv4(): String {
    return try {
      val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "No Wi-Fi"
      for (intf in interfaces) {
        if (!intf.isUp || intf.isLoopback) continue
        val addresses = intf.inetAddresses
        for (addr in addresses) {
          if (addr is Inet4Address && !addr.isLoopbackAddress) {
            return addr.hostAddress ?: "LAN Ready"
          }
        }
      }
      "No Wi-Fi"
    } catch (_: Throwable) {
      "No Wi-Fi"
    }
  }
}
