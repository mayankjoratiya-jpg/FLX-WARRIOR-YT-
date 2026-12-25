package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.TacticalAudioEngine
import com.example.model.ArenaUiState
import com.example.model.DamageNumberFx
import com.example.model.GameMode
import com.example.model.KillFeedEntry
import com.example.model.MATCH_DURATION_SECONDS
import com.example.model.MAX_PLAYER_HP
import com.example.model.NetworkTransportMode
import com.example.model.PlayerState
import com.example.model.RESPAWN_DURATION_MS
import com.example.model.ScreenRoute
import com.example.model.Squad
import com.example.model.TracerFx
import com.example.model.WeaponCatalog
import com.example.model.WeaponId
import com.example.network.LanMessage
import com.example.network.LanMultiplayerBridge
import com.example.sensors.TacticalSensorController
import com.example.ui.theme.AmberTactical
import com.example.ui.theme.CrimsonLaser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class ArenaViewModel(application: Application) : AndroidViewModel(application) {

  private val audioEngine = TacticalAudioEngine(application.applicationContext)
  private val lanBridge = LanMultiplayerBridge()
  private val sensorController = TacticalSensorController(application.applicationContext) { dx, dy ->
    applyGyroDelta(dx, dy)
  }

  private val fxIdCounter = AtomicLong(1L)
  private var gameLoopJob: Job? = null
  private var reloadJob: Job? = null
  private var burstJob: Job? = null
  private var lastShotTimeMs: Long = 0L
  private var matchSecondAccumulatorMs: Long = 0L
  private var syncBroadcastAccumulatorMs: Long = 0L

  private val _uiState = MutableStateFlow(
    ArenaUiState(
      gyroAvailable = sensorController.isGyroAvailable,
      players = buildRoster(GameMode.SQUADS_2V2, NetworkTransportMode.LOCAL_BOTS, "VANGUARD"),
    )
  )
  val uiState: StateFlow<ArenaUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      lanBridge.status.collect { status ->
        _uiState.update { it.copy(lanStatus = status) }
      }
    }
    viewModelScope.launch {
      lanBridge.incoming.collect { message ->
        handleLanMessage(message)
      }
    }
  }

  // --- Lobby & Setup ---

  fun selectGameMode(mode: GameMode) {
    _uiState.update { state ->
      state.copy(
        gameMode = mode,
        players = buildRoster(mode, state.transportMode, state.localPlayerName),
        controlledPlayerId = "p_local",
      )
    }
  }

  fun selectTransportMode(mode: NetworkTransportMode) {
    _uiState.update { state ->
      val updated = state.copy(
        transportMode = mode,
        players = buildRoster(state.gameMode, mode, state.localPlayerName),
        controlledPlayerId = "p_local",
      )
      updated
    }
    if (mode == NetworkTransportMode.LAN_UDP_BRIDGE) {
      startLanBridge()
    } else {
      lanBridge.stop()
    }
  }

  fun updateLocalPlayerName(raw: String) {
    val cleaned = raw.trim().uppercase().take(12).ifEmpty { "VANGUARD" }
    _uiState.update { state ->
      val updatedPlayers = state.players.map {
        if (it.id == "p_local") it.copy(name = cleaned) else it
      }
      state.copy(localPlayerName = cleaned, players = updatedPlayers)
    }
  }

  fun randomizeRoomCode() {
    val digits = Random.nextInt(100, 999)
    val prefix = listOf("AF", "LZ", "OP", "NX", "TX").random()
    val newCode = "$prefix-$digits"
    _uiState.update { it.copy(roomCode = newCode) }
    if (_uiState.value.transportMode == NetworkTransportMode.LAN_UDP_BRIDGE) {
      startLanBridge()
    }
  }

  fun updateRoomCode(raw: String) {
    val cleaned = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(8)
    _uiState.update { it.copy(roomCode = cleaned.ifEmpty { "AF-100" }) }
  }

  fun refreshLanBridge() {
    if (_uiState.value.transportMode == NetworkTransportMode.LAN_UDP_BRIDGE) {
      startLanBridge()
    } else {
      selectTransportMode(NetworkTransportMode.LAN_UDP_BRIDGE)
    }
  }

  private fun startLanBridge() {
    val s = _uiState.value
    val local = s.players.firstOrNull { it.id == "p_local" }
    lanBridge.start(
      roomCode = s.roomCode,
      playerId = "p_local",
      playerName = s.localPlayerName,
      squad = local?.squad ?: Squad.ALPHA,
      hpProvider = { _uiState.value.localPlayer?.hp ?: MAX_PLAYER_HP },
    )
  }

  // --- Navigation & Match Lifecycle ---

  fun deployToArena() {
    reloadJob?.cancel()
    burstJob?.cancel()
    matchSecondAccumulatorMs = 0L
    syncBroadcastAccumulatorMs = 0L
    lastShotTimeMs = 0L
    _uiState.update { state ->
      state.copy(
        route = ScreenRoute.ARENA,
        players = buildRoster(state.gameMode, state.transportMode, state.localPlayerName),
        controlledPlayerId = "p_local",
        weaponAmmo = WeaponCatalog.all.associate { it.id to it.magSize },
        isReloading = false,
        reloadProgress = 0f,
        matchTimeRemainingSec = MATCH_DURATION_SECONDS,
        isMatchOver = false,
        isMatchRunning = true,
        showScoreboardInMatch = false,
        tracers = emptyList(),
        damageNumbers = emptyList(),
        killFeed = emptyList(),
        aimOffsetX = 0f,
        aimOffsetY = 0f,
        crosshairSpread = 0f,
        muzzleFlashAlpha = 0f,
        hitMarkerAlpha = 0f,
        incomingDamageFlash = 0f,
        recoilShakeX = 0f,
        recoilShakeY = 0f,
        gunKickProgress = 0f,
        hitStreak = 0,
        shotCount = 0,
        hitCount = 0,
      )
    }
    if (_uiState.value.gyroEnabled && _uiState.value.gyroAvailable) {
      sensorController.start()
    }
    if (_uiState.value.transportMode == NetworkTransportMode.LAN_UDP_BRIDGE) {
      startLanBridge()
    }
    startGameLoop()
  }

  fun returnToLobby() {
    stopGameLoop()
    reloadJob?.cancel()
    burstJob?.cancel()
    sensorController.stop()
    _uiState.update {
      it.copy(
        route = ScreenRoute.LOBBY,
        isMatchRunning = false,
        showScoreboardInMatch = false,
      )
    }
  }

  fun openScoreboard(show: Boolean) {
    _uiState.update { it.copy(showScoreboardInMatch = show) }
  }

  fun showSystemNotes(show: Boolean) {
    _uiState.update { it.copy(showSystemNotesSheet = show) }
  }

  fun setCameraPermissionResult(granted: Boolean) {
    _uiState.update {
      it.copy(
        cameraPermissionGranted = granted,
        cameraPermissionDeniedOnce = if (!granted) true else it.cameraPermissionDeniedOnce,
        useLiveCamera = if (granted) true else false,
      )
    }
  }

  fun setCameraHardwareAvailable(available: Boolean) {
    _uiState.update {
      it.copy(
        cameraHardwareAvailable = available,
        useLiveCamera = if (available && it.cameraPermissionGranted) it.useLiveCamera else false,
      )
    }
  }

  fun toggleCameraMode() {
    _uiState.update { state ->
      if (!state.cameraPermissionGranted || !state.cameraHardwareAvailable) {
        state.copy(useLiveCamera = false)
      } else {
        state.copy(useLiveCamera = !state.useLiveCamera)
      }
    }
  }

  fun useSimulatedGridFallback() {
    _uiState.update { it.copy(useLiveCamera = false) }
  }

  fun toggleAudio() {
    _uiState.update { state ->
      val next = !state.audioEnabled
      audioEngine.audioEnabled = next
      state.copy(audioEnabled = next)
    }
  }

  fun toggleHaptics() {
    _uiState.update { state ->
      val next = !state.hapticsEnabled
      audioEngine.hapticsEnabled = next
      state.copy(hapticsEnabled = next)
    }
  }

  fun toggleGyro() {
    _uiState.update { state ->
      val next = !state.gyroEnabled
      if (next && state.route == ScreenRoute.ARENA && state.gyroAvailable) {
        sensorController.start()
      } else {
        sensorController.stop()
      }
      state.copy(gyroEnabled = next, aimOffsetX = if (!next) 0f else state.aimOffsetX, aimOffsetY = if (!next) 0f else state.aimOffsetY)
    }
  }

  fun switchControlledPlayer(playerId: String) {
    _uiState.update { state ->
      val target = state.players.firstOrNull { it.id == playerId } ?: return@update state
      state.copy(
        controlledPlayerId = target.id,
        selectedWeaponId = target.selectedWeapon,
        isReloading = false,
        reloadProgress = 0f,
      )
    }
  }

  // --- Aiming & Weapons ---

  fun applyDragAim(deltaXNorm: Float, deltaYNorm: Float) {
    _uiState.update { state ->
      state.copy(
        aimOffsetX = (state.aimOffsetX + deltaXNorm).coerceIn(-0.48f, 0.48f),
        aimOffsetY = (state.aimOffsetY + deltaYNorm).coerceIn(-0.28f, 0.28f),
      )
    }
  }

  private fun applyGyroDelta(dx: Float, dy: Float) {
    val s = _uiState.value
    if (s.route != ScreenRoute.ARENA || !s.gyroEnabled || !s.isMatchRunning) return
    _uiState.update { state ->
      state.copy(
        aimOffsetX = (state.aimOffsetX - dx).coerceIn(-0.48f, 0.48f),
        aimOffsetY = (state.aimOffsetY + dy).coerceIn(-0.28f, 0.28f),
      )
    }
  }

  fun resetAim() {
    _uiState.update { it.copy(aimOffsetX = 0f, aimOffsetY = 0f) }
  }

  fun selectWeapon(weaponId: WeaponId) {
    val state = _uiState.value
    if (state.selectedWeaponId == weaponId) return
    reloadJob?.cancel()
    _uiState.update { s ->
      val updatedPlayers = s.players.map {
        if (it.id == s.controlledPlayerId) it.copy(selectedWeapon = weaponId) else it
      }
      s.copy(
        selectedWeaponId = weaponId,
        isReloading = false,
        reloadProgress = 0f,
        players = updatedPlayers,
      )
    }
  }

  fun reloadCurrentWeapon() {
    val state = _uiState.value
    if (state.isReloading || state.isMatchOver) return
    val weapon = state.currentWeapon
    if (state.currentAmmo >= weapon.magSize) return

    audioEngine.playReload()
    reloadJob?.cancel()
    reloadJob = viewModelScope.launch {
      _uiState.update { it.copy(isReloading = true, reloadProgress = 0f) }
      val steps = 20
      val stepDelay = weapon.reloadMs / steps
      for (i in 1..steps) {
        delay(stepDelay)
        _uiState.update { it.copy(reloadProgress = i.toFloat() / steps) }
      }
      _uiState.update { s ->
        val updatedAmmo = s.weaponAmmo.toMutableMap().apply {
          put(weapon.id, weapon.magSize)
        }
        s.copy(
          weaponAmmo = updatedAmmo,
          isReloading = false,
          reloadProgress = 0f,
        )
      }
    }
  }

  fun fireTrigger() {
    val state = _uiState.value
    if (!state.isMatchRunning || state.isMatchOver || state.showScoreboardInMatch) return
    val shooter = state.localPlayer ?: return
    if (!shooter.isAlive) return
    if (state.isReloading) return

    val weapon = state.currentWeapon
    val now = System.currentTimeMillis()
    if (now - lastShotTimeMs < weapon.fireRateMs) return

    if (state.currentAmmo <= 0) {
      audioEngine.playEmptyClick()
      reloadCurrentWeapon()
      return
    }

    lastShotTimeMs = now

    if (weapon.burstCount > 1) {
      burstJob?.cancel()
      burstJob = viewModelScope.launch {
        repeat(weapon.burstCount) { idx ->
          if (_uiState.value.currentAmmo > 0 && !_uiState.value.isReloading && _uiState.value.isMatchRunning) {
            executeSingleShot(weapon)
          }
          if (idx < weapon.burstCount - 1) delay(68L)
        }
      }
    } else {
      executeSingleShot(weapon)
    }
  }

  private fun executeSingleShot(weapon: com.example.model.WeaponSpec) {
    val now = System.currentTimeMillis()
    audioEngine.playWeaponShot(weapon.audioPreset, weapon.recoilKick)

    val spreadNormX = (Random.nextFloat() - 0.5f) * 0.015f * weapon.recoilKick
    val spreadNormY = (Random.nextFloat() - 0.5f) * 0.012f * weapon.recoilKick
    val endX = (0.5f + spreadNormX).coerceIn(0.15f, 0.85f)
    val endY = (0.45f + spreadNormY).coerceIn(0.15f, 0.78f)
    val tracer = TracerFx(
      id = fxIdCounter.getAndIncrement(),
      startX = 0.5f,
      startY = 0.82f,
      endX = endX,
      endY = endY,
      color = weapon.accentColor,
      createdAtMs = now,
      durationMs = if (weapon.id == WeaponId.HEAVY_CANNON) 220L else 140L,
      thicknessPx = if (weapon.id == WeaponId.HEAVY_CANNON) 14f else 7f,
    )

    var hitTargetName: String? = null
    var hitTargetId: String? = null
    var didKo = false
    var isCrit = false
    var appliedDamage = weapon.damage
    var shouldAutoReload = false

    _uiState.update { state ->
      val shooter = state.localPlayer ?: return@update state
      val ammoNow = (state.weaponAmmo[weapon.id] ?: weapon.magSize) - 1
      val updatedAmmo = state.weaponAmmo.toMutableMap().apply { put(weapon.id, ammoNow.coerceAtLeast(0)) }
      if (ammoNow <= 0) shouldAutoReload = true

      // Hit detection against active hostile target closest to reticle center (0.5, 0.45)
      val hitTarget = findTargetUnderCrosshair(state, shooter)
      val updatedPlayers = state.players.toMutableList()
      val newDamageNumbers = state.damageNumbers.toMutableList()
      val newKillFeed = state.killFeed.toMutableList()

      var hitMarkerAlpha = state.hitMarkerAlpha
      var hitMarkerIsKo = state.hitMarkerIsKo
      var hitCount = state.hitCount
      var hitStreak = state.hitStreak

      if (hitTarget != null) {
        val targetScreenX = computeTargetScreenX(hitTarget, state.aimOffsetX)
        val targetScreenY = computeTargetScreenY(hitTarget, state.aimOffsetY)
        val distToCenter = abs(targetScreenX - 0.5f) + abs(targetScreenY - 0.45f)
        isCrit = distToCenter < 0.055f || weapon.id == WeaponId.HEAVY_CANNON
        appliedDamage = if (isCrit && weapon.id != WeaponId.HEAVY_CANNON) (weapon.damage * 1.25f).toInt() else weapon.damage

        val newHp = (hitTarget.hp - appliedDamage).coerceAtLeast(0)
        didKo = newHp <= 0
        hitTargetName = hitTarget.name
        hitTargetId = hitTarget.id
        hitCount += 1
        hitStreak += 1
        hitMarkerAlpha = 1f
        hitMarkerIsKo = didKo

        val targetIdx = updatedPlayers.indexOfFirst { it.id == hitTarget.id }
        if (targetIdx >= 0) {
          updatedPlayers[targetIdx] = hitTarget.copy(
            hp = newHp,
            isAlive = !didKo,
            respawnRemainingMs = if (didKo) RESPAWN_DURATION_MS else 0L,
            deaths = if (didKo) hitTarget.deaths + 1 else hitTarget.deaths,
            lastHitTimestamp = now,
            hitFlash = 1f,
          )
        }

        val shooterIdx = updatedPlayers.indexOfFirst { it.id == shooter.id }
        if (shooterIdx >= 0) {
          updatedPlayers[shooterIdx] = updatedPlayers[shooterIdx].copy(
            kills = if (didKo) updatedPlayers[shooterIdx].kills + 1 else updatedPlayers[shooterIdx].kills,
            damageDealt = updatedPlayers[shooterIdx].damageDealt + appliedDamage,
          )
        }

        newDamageNumbers.add(
          DamageNumberFx(
            id = fxIdCounter.getAndIncrement(),
            text = if (didKo) "KO! -$appliedDamage" else if (isCrit) "CRIT -$appliedDamage" else "-$appliedDamage",
            x = targetScreenX.coerceIn(0.15f, 0.85f),
            y = (targetScreenY - 0.06f).coerceIn(0.12f, 0.72f),
            color = if (didKo) CrimsonLaser else if (isCrit) AmberTactical else weapon.accentColor,
            isCritOrKo = didKo || isCrit,
            createdAtMs = now,
          )
        )

        if (didKo) {
          newKillFeed.add(
            0,
            KillFeedEntry(
              id = fxIdCounter.getAndIncrement(),
              attackerName = shooter.name,
              victimName = hitTarget.name,
              weaponShort = weapon.shortName,
              accentColor = weapon.accentColor,
              createdAtMs = now,
            )
          )
        }
      } else {
        hitStreak = 0
      }

      val shakeX = (Random.nextFloat() - 0.5f) * 14f * weapon.recoilKick
      val shakeY = (6f + Random.nextFloat() * 8f) * weapon.recoilKick

      state.copy(
        weaponAmmo = updatedAmmo,
        players = updatedPlayers,
        tracers = (state.tracers + tracer).takeLast(12),
        damageNumbers = newDamageNumbers.takeLast(10),
        killFeed = newKillFeed.take(4),
        muzzleFlashAlpha = 1f,
        crosshairSpread = (state.crosshairSpread + 12f * weapon.recoilKick).coerceAtMost(36f),
        recoilShakeX = shakeX,
        recoilShakeY = shakeY,
        gunKickProgress = 1f,
        hitMarkerAlpha = hitMarkerAlpha,
        hitMarkerIsKo = hitMarkerIsKo,
        shotCount = state.shotCount + 1,
        hitCount = hitCount,
        hitStreak = hitStreak,
      )
    }

    if (hitTargetName != null && hitTargetId != null) {
      audioEngine.playHitMarker(didKo)
      if (_uiState.value.transportMode == NetworkTransportMode.LAN_UDP_BRIDGE) {
        val local = _uiState.value.localPlayer
        lanBridge.broadcastHit(
          attackerId = local?.id ?: "p_local",
          attackerName = local?.name ?: _uiState.value.localPlayerName,
          victimId = hitTargetId!!,
          damage = appliedDamage,
          weaponShort = weapon.shortName,
          roomCode = _uiState.value.roomCode,
        )
      }
    }

    if (shouldAutoReload) {
      reloadCurrentWeapon()
    }
  }

  /**
   * Simulates an incoming hit on the currently controlled player (useful for single-device testing of the 200 HP HUD, flash, KO & respawn).
   */
  fun simulateIncomingHit(damage: Int = 45, attackerName: String = "BOT-STRIKER") {
    val controlledId = _uiState.value.controlledPlayerId
    applyIncomingDamageToPlayer(controlledId, damage, attackerName, "PULSE")
  }

  fun instantRespawnLocalPlayer() {
    val controlledId = _uiState.value.controlledPlayerId
    audioEngine.playRespawn()
    _uiState.update { state ->
      val updated = state.players.map {
        if (it.id == controlledId) {
          it.copy(hp = MAX_PLAYER_HP, isAlive = true, respawnRemainingMs = 0L, hitFlash = 0f)
        } else it
      }
      state.copy(players = updated, incomingDamageFlash = 0f)
    }
  }

  private fun applyIncomingDamageToPlayer(
    victimId: String,
    damage: Int,
    attackerName: String,
    weaponShort: String,
  ) {
    val now = System.currentTimeMillis()
    var wasKo = false
    var isControlled = false

    _uiState.update { state ->
      val idx = state.players.indexOfFirst { it.id == victimId }
      if (idx < 0) return@update state
      val victim = state.players[idx]
      if (!victim.isAlive || state.isMatchOver) return@update state

      isControlled = victim.id == state.controlledPlayerId
      val newHp = (victim.hp - damage).coerceAtLeast(0)
      wasKo = newHp <= 0

      val updated = state.players.toMutableList()
      updated[idx] = victim.copy(
        hp = newHp,
        isAlive = !wasKo,
        deaths = if (wasKo) victim.deaths + 1 else victim.deaths,
        respawnRemainingMs = if (wasKo) RESPAWN_DURATION_MS else 0L,
        lastHitTimestamp = now,
        hitFlash = 1f,
      )

      val attackerIdx = updated.indexOfFirst { it.name.equals(attackerName, ignoreCase = true) }
      if (attackerIdx >= 0) {
        updated[attackerIdx] = updated[attackerIdx].copy(
          kills = if (wasKo) updated[attackerIdx].kills + 1 else updated[attackerIdx].kills,
          damageDealt = updated[attackerIdx].damageDealt + damage,
        )
      }

      val newFeed = state.killFeed.toMutableList()
      if (wasKo) {
        newFeed.add(
          0,
          KillFeedEntry(
            id = fxIdCounter.getAndIncrement(),
            attackerName = attackerName,
            victimName = victim.name,
            weaponShort = weaponShort,
            accentColor = CrimsonLaser,
            createdAtMs = now,
          )
        )
      }

      state.copy(
        players = updated,
        killFeed = newFeed.take(4),
        incomingDamageFlash = if (isControlled) 1f else state.incomingDamageFlash,
        recoilShakeX = if (isControlled) (Random.nextFloat() - 0.5f) * 24f else state.recoilShakeX,
        recoilShakeY = if (isControlled) 14f else state.recoilShakeY,
      )
    }

    if (isControlled) {
      audioEngine.playIncomingDamage(wasKo)
    }
  }

  // --- Combat Loop ---

  private fun startGameLoop() {
    gameLoopJob?.cancel()
    gameLoopJob = viewModelScope.launch {
      val tickMs = 33L
      while (isActive) {
        delay(tickMs)
        stepSimulation(tickMs)
      }
    }
  }

  private fun stopGameLoop() {
    gameLoopJob?.cancel()
    gameLoopJob = null
  }

  private fun stepSimulation(tickMs: Long) {
    val now = System.currentTimeMillis()
    val state = _uiState.value
    if (!state.isMatchRunning || state.isMatchOver || state.showScoreboardInMatch) return

    matchSecondAccumulatorMs += tickMs
    syncBroadcastAccumulatorMs += tickMs
    var decrementTimer = false
    if (matchSecondAccumulatorMs >= 1000L) {
      matchSecondAccumulatorMs -= 1000L
      decrementTimer = true
    }

    var botAttackInfo: Triple<String, Int, String>? = null
    var respawnedLocal = false

    _uiState.update { current ->
      val shooter = current.localPlayer
      val updatedPlayers = current.players.map { p ->
        var next = p
        // Respawn countdown
        if (!next.isAlive) {
          val rem = (next.respawnRemainingMs - tickMs).coerceAtLeast(0L)
          if (rem == 0L) {
            if (next.id == current.controlledPlayerId) respawnedLocal = true
            next = next.copy(hp = MAX_PLAYER_HP, isAlive = true, respawnRemainingMs = 0L, hitFlash = 0f)
          } else {
            next = next.copy(respawnRemainingMs = rem)
          }
        }

        // Decay hit flash
        if (next.hitFlash > 0f) {
          next = next.copy(hitFlash = (next.hitFlash - 0.11f).coerceAtLeast(0f))
        }

        // Animate opponent AR target movement
        if (next.id != current.controlledPlayerId) {
          val nextPhase = next.movePhase + (tickMs / 1000f) * (1.25f + next.moveSpeedX)
          val newX = (sin(nextPhase) * 0.62f).toFloat()
          val newY = (-0.06f + sin(nextPhase * 1.7f) * 0.10f).toFloat()
          next = next.copy(movePhase = nextPhase, targetX = newX, targetY = newY)

          // Bot return-fire in LOCAL_BOTS mode
          if (
            current.transportMode == NetworkTransportMode.LOCAL_BOTS &&
            next.isBot &&
            next.isAlive &&
            shooter != null &&
            shooter.isAlive &&
            isHostile(shooter, next, current.gameMode)
          ) {
            val cd = next.nextShotCooldownMs - tickMs
            if (cd <= 0L) {
              val hitChance = Random.nextFloat()
              if (hitChance < 0.34f) {
                val dmg = Random.nextInt(14, 29)
                botAttackInfo = Triple(next.name, dmg, if (dmg > 22) "PULSE" else "RAPID")
              }
              next = next.copy(nextShotCooldownMs = Random.nextLong(2200L, 4600L))
            } else {
              next = next.copy(nextShotCooldownMs = cd)
            }
          }
        }
        next
      }

      val nextTime = if (decrementTimer) {
        (current.matchTimeRemainingSec - 1).coerceAtLeast(0)
      } else {
        current.matchTimeRemainingSec
      }
      val matchEnded = nextTime == 0

      val locked = if (shooter != null) {
        findTargetUnderCrosshair(current.copy(players = updatedPlayers), shooter)?.id
      } else null

      current.copy(
        players = updatedPlayers,
        matchTimeRemainingSec = nextTime,
        isMatchOver = matchEnded,
        showScoreboardInMatch = if (matchEnded) true else current.showScoreboardInMatch,
        lockedTargetId = locked,
        tracers = current.tracers.filter { now - it.createdAtMs <= it.durationMs },
        damageNumbers = current.damageNumbers.filter { now - it.createdAtMs <= it.durationMs },
        killFeed = current.killFeed.filter { now - it.createdAtMs <= 5500L },
        crosshairSpread = (current.crosshairSpread * 0.84f).let { if (it < 0.4f) 0f else it },
        muzzleFlashAlpha = (current.muzzleFlashAlpha - 0.24f).coerceAtLeast(0f),
        hitMarkerAlpha = (current.hitMarkerAlpha - 0.14f).coerceAtLeast(0f),
        incomingDamageFlash = (current.incomingDamageFlash - 0.09f).coerceAtLeast(0f),
        recoilShakeX = current.recoilShakeX * 0.65f,
        recoilShakeY = current.recoilShakeY * 0.65f,
        gunKickProgress = (current.gunKickProgress - 0.18f).coerceAtLeast(0f),
      )
    }

    if (respawnedLocal) {
      audioEngine.playRespawn()
    }

    botAttackInfo?.let { (name, dmg, weapon) ->
      applyIncomingDamageToPlayer(_uiState.value.controlledPlayerId, dmg, name, weapon)
    }

    if (syncBroadcastAccumulatorMs >= 1500L && _uiState.value.transportMode == NetworkTransportMode.LAN_UDP_BRIDGE) {
      syncBroadcastAccumulatorMs = 0L
      val local = _uiState.value.localPlayer
      if (local != null) {
        lanBridge.broadcastStateSync(
          playerId = local.id,
          playerName = local.name,
          roomCode = _uiState.value.roomCode,
          squad = local.squad,
          hp = local.hp,
          kills = local.kills,
          deaths = local.deaths,
        )
      }
    }
  }

  private fun handleLanMessage(message: LanMessage) {
    when (message) {
      is LanMessage.Join -> {
        _uiState.update { state ->
          if (state.players.any { it.id == message.playerId }) return@update state
          val remotePlayer = PlayerState(
            id = message.playerId,
            name = message.playerName,
            squad = message.squad,
            hp = message.hp.coerceIn(0, MAX_PLAYER_HP),
            isBot = false,
            isLocal = false,
            movePhase = Random.nextFloat() * 6f,
          )
          // Replace one bot slot if full
          val updated = if (state.players.size >= state.gameMode.playerCount) {
            val botIdx = state.players.indexOfLast { it.isBot }
            if (botIdx >= 0) {
              state.players.toMutableList().apply { set(botIdx, remotePlayer) }
            } else {
              state.players + remotePlayer
            }
          } else {
            state.players + remotePlayer
          }
          state.copy(players = updated)
        }
      }

      is LanMessage.Hit -> {
        applyIncomingDamageToPlayer(
          victimId = message.victimId,
          damage = message.damage,
          attackerName = message.attackerName,
          weaponShort = message.weaponShort,
        )
      }

      is LanMessage.StateSync -> {
        _uiState.update { state ->
          val updated = state.players.map {
            if (it.id == message.playerId) {
              it.copy(
                name = message.playerName,
                hp = message.hp.coerceIn(0, MAX_PLAYER_HP),
                kills = message.kills,
                deaths = message.deaths,
                isAlive = message.hp > 0,
              )
            } else it
          }
          state.copy(players = updated)
        }
      }
    }
  }

  private fun findTargetUnderCrosshair(state: ArenaUiState, shooter: PlayerState): PlayerState? {
    val crossX = 0.5f
    val crossY = 0.45f
    return state.players
      .filter { it.id != shooter.id && it.isAlive && isHostile(shooter, it, state.gameMode) }
      .map { target ->
        val sx = computeTargetScreenX(target, state.aimOffsetX)
        val sy = computeTargetScreenY(target, state.aimOffsetY)
        val dx = abs(sx - crossX)
        val dy = abs(sy - crossY)
        val hitBoxW = 0.11f * target.targetZ + 0.03f
        val hitBoxH = 0.17f * target.targetZ + 0.03f
        Triple(target, dx <= hitBoxW && dy <= hitBoxH, dx + dy)
      }
      .filter { it.second }
      .minByOrNull { it.third }
      ?.first
  }

  private fun isHostile(a: PlayerState, b: PlayerState, mode: GameMode): Boolean {
    return if (mode.isSquadMode) a.squad != b.squad else a.id != b.id
  }

  companion object {
    fun computeTargetScreenX(target: PlayerState, aimOffsetX: Float): Float {
      return (0.5f + target.targetX * 0.45f - aimOffsetX * 0.65f).coerceIn(0.06f, 0.94f)
    }

    fun computeTargetScreenY(target: PlayerState, aimOffsetY: Float): Float {
      return (0.45f + target.targetY * 0.55f - aimOffsetY * 0.55f).coerceIn(0.18f, 0.68f)
    }

    fun buildRoster(
      mode: GameMode,
      transportMode: NetworkTransportMode,
      localName: String,
    ): List<PlayerState> {
      val botLabel = transportMode == NetworkTransportMode.LOCAL_BOTS || transportMode == NetworkTransportMode.LAN_UDP_BRIDGE
      return when (mode) {
        GameMode.DUEL_1V1 -> listOf(
          PlayerState(
            id = "p_local",
            name = localName,
            squad = Squad.ALPHA,
            isLocal = true,
            isHost = true,
            selectedWeapon = WeaponId.PULSE_RIFLE,
          ),
          PlayerState(
            id = "p_enemy_1",
            name = if (transportMode == NetworkTransportMode.PASS_AND_TEST) "PLAYER 2" else "PHANTOM",
            squad = Squad.BRAVO,
            isBot = botLabel,
            targetX = 0.1f,
            targetY = -0.05f,
            targetZ = 0.85f,
            moveSpeedX = 0.25f,
            movePhase = 0.8f,
            selectedWeapon = WeaponId.RAPID_BLASTER,
          ),
        )

        GameMode.FFA_4P -> listOf(
          PlayerState(
            id = "p_local",
            name = localName,
            squad = Squad.ALPHA,
            isLocal = true,
            isHost = true,
            selectedWeapon = WeaponId.PULSE_RIFLE,
          ),
          PlayerState(
            id = "p_2",
            name = if (transportMode == NetworkTransportMode.PASS_AND_TEST) "PLAYER 2" else "NOVA",
            squad = Squad.BRAVO,
            isBot = botLabel,
            targetX = -0.35f,
            targetY = -0.08f,
            targetZ = 0.72f,
            moveSpeedX = 0.28f,
            movePhase = 0.3f,
          ),
          PlayerState(
            id = "p_3",
            name = if (transportMode == NetworkTransportMode.PASS_AND_TEST) "PLAYER 3" else "VIPER",
            squad = Squad.SOLO,
            isBot = botLabel,
            targetX = 0.05f,
            targetY = -0.02f,
            targetZ = 0.82f,
            moveSpeedX = 0.42f,
            movePhase = 2.1f,
          ),
          PlayerState(
            id = "p_4",
            name = if (transportMode == NetworkTransportMode.PASS_AND_TEST) "PLAYER 4" else "KESTREL",
            squad = Squad.BRAVO,
            isBot = botLabel,
            targetX = 0.4f,
            targetY = -0.10f,
            targetZ = 0.66f,
            moveSpeedX = 0.18f,
            movePhase = 4.2f,
          ),
        )

        GameMode.SQUADS_2V2 -> listOf(
          PlayerState(
            id = "p_local",
            name = localName,
            squad = Squad.ALPHA,
            isLocal = true,
            isHost = true,
            selectedWeapon = WeaponId.PULSE_RIFLE,
          ),
          PlayerState(
            id = "p_ally_1",
            name = if (transportMode == NetworkTransportMode.PASS_AND_TEST) "ALPHA-2" else "SPECTER",
            squad = Squad.ALPHA,
            isBot = botLabel,
            targetX = -0.32f,
            targetY = -0.08f,
            targetZ = 0.64f,
            moveSpeedX = 0.20f,
            movePhase = 1.4f,
          ),
          PlayerState(
            id = "p_enemy_1",
            name = if (transportMode == NetworkTransportMode.PASS_AND_TEST) "BRAVO-1" else "RONIN",
            squad = Squad.BRAVO,
            isBot = botLabel,
            targetX = 0.18f,
            targetY = -0.03f,
            targetZ = 0.84f,
            moveSpeedX = 0.36f,
            movePhase = 0.5f,
          ),
          PlayerState(
            id = "p_enemy_2",
            name = if (transportMode == NetworkTransportMode.PASS_AND_TEST) "BRAVO-2" else "COBALT",
            squad = Squad.BRAVO,
            isBot = botLabel,
            targetX = -0.05f,
            targetY = -0.12f,
            targetZ = 0.70f,
            moveSpeedX = 0.52f,
            movePhase = 3.6f,
          ),
        )
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    stopGameLoop()
    sensorController.stop()
    lanBridge.stop()
  }
}
