package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberTactical
import com.example.ui.theme.CrimsonLaser
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.VioletBurst

const val MAX_PLAYER_HP = 200
const val MATCH_DURATION_SECONDS = 180
const val RESPAWN_DURATION_MS = 3500L

enum class ScreenRoute {
  LOBBY,
  ARENA,
  SCOREBOARD,
}

enum class WeaponId {
  PULSE_RIFLE,
  RAPID_BLASTER,
  HEAVY_CANNON,
  BURST_PISTOL,
}

enum class AudioPreset {
  PULSE,
  BLASTER,
  CANNON,
  BURST,
}

data class WeaponSpec(
  val id: WeaponId,
  val name: String,
  val shortName: String,
  val roleTag: String,
  val damage: Int,
  val fireRateMs: Long,
  val magSize: Int,
  val reloadMs: Long,
  val burstCount: Int,
  val isAuto: Boolean,
  val recoilKick: Float,
  val spreadDp: Float,
  val accentColor: Color,
  val audioPreset: AudioPreset,
  val description: String,
)

object WeaponCatalog {
  val PULSE_RIFLE = WeaponSpec(
    id = WeaponId.PULSE_RIFLE,
    name = "Pulse Rifle",
    shortName = "PULSE",
    roleTag = "BALANCED AUTO",
    damage = 28,
    fireRateMs = 210L,
    magSize = 24,
    reloadMs = 1350L,
    burstCount = 1,
    isAuto = true,
    recoilKick = 1.0f,
    spreadDp = 6f,
    accentColor = CyanPulse,
    audioPreset = AudioPreset.PULSE,
    description = "Precision harmonic rifle with steady recoil.",
  )

  val RAPID_BLASTER = WeaponSpec(
    id = WeaponId.RAPID_BLASTER,
    name = "Rapid Blaster",
    shortName = "RAPID",
    roleTag = "HIGH ROF SMG",
    damage = 16,
    fireRateMs = 110L,
    magSize = 36,
    reloadMs = 1200L,
    burstCount = 1,
    isAuto = true,
    recoilKick = 0.65f,
    spreadDp = 12f,
    accentColor = EmeraldShield,
    audioPreset = AudioPreset.BLASTER,
    description = "Blistering fire rate for close-quarter tags.",
  )

  val HEAVY_CANNON = WeaponSpec(
    id = WeaponId.HEAVY_CANNON,
    name = "Heavy Cannon",
    shortName = "CANNON",
    roleTag = "HIGH IMPACT",
    damage = 74,
    fireRateMs = 680L,
    magSize = 6,
    reloadMs = 1900L,
    burstCount = 1,
    isAuto = false,
    recoilKick = 2.2f,
    spreadDp = 3f,
    accentColor = AmberTactical,
    audioPreset = AudioPreset.CANNON,
    description = "Devastating plasma slug with heavy recoil.",
  )

  val BURST_PISTOL = WeaponSpec(
    id = WeaponId.BURST_PISTOL,
    name = "Burst Pistol",
    shortName = "BURST",
    roleTag = "3-ROUND BURST",
    damage = 20,
    fireRateMs = 420L,
    magSize = 18,
    reloadMs = 1050L,
    burstCount = 3,
    isAuto = false,
    recoilKick = 0.9f,
    spreadDp = 8f,
    accentColor = VioletBurst,
    audioPreset = AudioPreset.BURST,
    description = "Snappy 3-shot burst sidearm, fast reload.",
  )

  val all: List<WeaponSpec> = listOf(PULSE_RIFLE, RAPID_BLASTER, HEAVY_CANNON, BURST_PISTOL)

  fun byId(id: WeaponId): WeaponSpec = all.firstOrNull { it.id == id } ?: PULSE_RIFLE
}

enum class GameMode(val label: String, val shortLabel: String, val playerCount: Int, val isSquadMode: Boolean) {
  DUEL_1V1("1v1 Duel", "1v1", 2, false),
  FFA_4P("4P Free-For-All", "FFA", 4, false),
  SQUADS_2V2("2v2 Squads", "2v2", 4, true),
}

enum class Squad(val label: String, val color: Color) {
  ALPHA("ALPHA", CyanPulse),
  BRAVO("BRAVO", CrimsonLaser),
  SOLO("SOLO", AmberTactical),
}

enum class NetworkTransportMode(val label: String, val subtitle: String) {
  LOCAL_BOTS("Bot Arena", "AI AR targets + instant combat"),
  LAN_UDP_BRIDGE("LAN Wi-Fi", "Nearby phones via UDP :45454"),
  PASS_AND_TEST("Pass & Test", "Switch players on one device"),
}

data class PlayerState(
  val id: String,
  val name: String,
  val squad: Squad,
  val hp: Int = MAX_PLAYER_HP,
  val maxHp: Int = MAX_PLAYER_HP,
  val kills: Int = 0,
  val deaths: Int = 0,
  val damageDealt: Int = 0,
  val isLocal: Boolean = false,
  val isBot: Boolean = false,
  val isHost: Boolean = false,
  val isReady: Boolean = true,
  val isAlive: Boolean = true,
  val respawnRemainingMs: Long = 0L,
  val lastHitTimestamp: Long = 0L,
  val selectedWeapon: WeaponId = WeaponId.PULSE_RIFLE,
  // Normalized viewport coordinates for AR targets (-1f..1f X, -0.45f..0.35f Y)
  val targetX: Float = 0f,
  val targetY: Float = -0.05f,
  val targetZ: Float = 0.72f, // visual depth scale factor
  val moveSpeedX: Float = 0.22f,
  val movePhase: Float = 0f,
  val hitFlash: Float = 0f,
  val nextShotCooldownMs: Long = 1600L,
)

data class TracerFx(
  val id: Long,
  val startX: Float, // normalized 0..1
  val startY: Float,
  val endX: Float,
  val endY: Float,
  val color: Color,
  val createdAtMs: Long,
  val durationMs: Long = 150L,
  val thicknessPx: Float = 7f,
)

data class DamageNumberFx(
  val id: Long,
  val text: String,
  val x: Float, // normalized 0..1
  val y: Float,
  val color: Color,
  val isCritOrKo: Boolean,
  val createdAtMs: Long,
  val durationMs: Long = 700L,
)

data class KillFeedEntry(
  val id: Long,
  val attackerName: String,
  val victimName: String,
  val weaponShort: String,
  val accentColor: Color,
  val createdAtMs: Long,
)

data class LanPeerInfo(
  val playerId: String,
  val playerName: String,
  val ipAddress: String,
  val roomCode: String,
  val squad: Squad,
  val hp: Int,
  val lastSeenMs: Long,
)

data class LanBridgeStatus(
  val isListening: Boolean = false,
  val localIp: String = "Unavailable",
  val port: Int = 45454,
  val packetsSent: Int = 0,
  val packetsReceived: Int = 0,
  val lastEvent: String = "Idle — ready for local Wi-Fi broadcast",
  val peers: List<LanPeerInfo> = emptyList(),
)

data class ArenaUiState(
  val route: ScreenRoute = ScreenRoute.LOBBY,
  val roomCode: String = "AF-492",
  val localPlayerName: String = "VANGUARD",
  val gameMode: GameMode = GameMode.SQUADS_2V2,
  val transportMode: NetworkTransportMode = NetworkTransportMode.LOCAL_BOTS,
  val selectedWeaponId: WeaponId = WeaponId.PULSE_RIFLE,
  val weaponAmmo: Map<WeaponId, Int> = WeaponCatalog.all.associate { it.id to it.magSize },
  val isReloading: Boolean = false,
  val reloadProgress: Float = 0f,
  val players: List<PlayerState> = emptyList(),
  val controlledPlayerId: String = "p_local",
  val matchTimeRemainingSec: Int = MATCH_DURATION_SECONDS,
  val isMatchOver: Boolean = false,
  val isMatchRunning: Boolean = false,
  val useLiveCamera: Boolean = true,
  val cameraPermissionGranted: Boolean = false,
  val cameraPermissionDeniedOnce: Boolean = false,
  val cameraHardwareAvailable: Boolean = true,
  val audioEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val gyroAvailable: Boolean = false,
  val gyroEnabled: Boolean = true,
  val aimOffsetX: Float = 0f, // user drag/gyro aim pan offset (-0.6..0.6)
  val aimOffsetY: Float = 0f,
  val crosshairSpread: Float = 0f,
  val muzzleFlashAlpha: Float = 0f,
  val hitMarkerAlpha: Float = 0f,
  val hitMarkerIsKo: Boolean = false,
  val incomingDamageFlash: Float = 0f,
  val recoilShakeX: Float = 0f,
  val recoilShakeY: Float = 0f,
  val gunKickProgress: Float = 0f,
  val lockedTargetId: String? = null,
  val tracers: List<TracerFx> = emptyList(),
  val damageNumbers: List<DamageNumberFx> = emptyList(),
  val killFeed: List<KillFeedEntry> = emptyList(),
  val lanStatus: LanBridgeStatus = LanBridgeStatus(),
  val showSystemNotesSheet: Boolean = false,
  val showScoreboardInMatch: Boolean = false,
  val hitStreak: Int = 0,
  val shotCount: Int = 0,
  val hitCount: Int = 0,
) {
  val localPlayer: PlayerState?
    get() = players.firstOrNull { it.id == controlledPlayerId } ?: players.firstOrNull()

  val currentWeapon: WeaponSpec
    get() = WeaponCatalog.byId(selectedWeaponId)

  val currentAmmo: Int
    get() = weaponAmmo[selectedWeaponId] ?: currentWeapon.magSize

  val alphaScore: Int
    get() = players.filter { it.squad == Squad.ALPHA }.sumOf { it.kills }

  val bravoScore: Int
    get() = players.filter { it.squad == Squad.BRAVO }.sumOf { it.kills }

  val accuracyPercent: Int
    get() = if (shotCount == 0) 0 else ((hitCount.toFloat() / shotCount) * 100).toInt().coerceIn(0, 100)
}
