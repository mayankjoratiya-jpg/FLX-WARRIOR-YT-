package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.model.ArenaUiState
import com.example.model.MAX_PLAYER_HP
import com.example.model.NetworkTransportMode
import com.example.model.WeaponId
import com.example.ui.components.ArCombatCanvas
import com.example.ui.components.CameraArLayer
import com.example.ui.components.WeaponDock
import com.example.ui.theme.AmberTactical
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurfaceGlass
import com.example.ui.theme.CrimsonLaser
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ArenaScreen(
  uiState: ArenaUiState,
  onBackToLobby: () -> Unit,
  onSelectWeapon: (WeaponId) -> Unit,
  onFire: () -> Unit,
  onReload: () -> Unit,
  onSimIncomingHit: () -> Unit,
  onInstantRespawn: () -> Unit,
  onDragAim: (Float, Float) -> Unit,
  onToggleCameraMode: () -> Unit,
  onRequestCameraPermission: () -> Unit,
  onOpenAppSettings: () -> Unit,
  onUseSimGrid: () -> Unit,
  onToggleAudio: () -> Unit,
  onToggleScoreboard: (Boolean) -> Unit,
  onOpenSystemNotes: () -> Unit,
  onSwitchControlledPlayer: (String) -> Unit,
  onCameraHardwareResult: (Boolean) -> Unit,
  onRematch: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler {
    if (uiState.showScoreboardInMatch) {
      onToggleScoreboard(false)
    } else {
      onBackToLobby()
    }
  }

  val localPlayer = uiState.localPlayer
  val hp = localPlayer?.hp ?: MAX_PLAYER_HP
  val maxHp = localPlayer?.maxHp ?: MAX_PLAYER_HP
  val hpRatio = (hp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f)
  val hpColor = when {
    hpRatio > 0.55f -> EmeraldShield
    hpRatio > 0.25f -> AmberTactical
    else -> CrimsonLaser
  }

  val isUsingLiveCamera = uiState.useLiveCamera && uiState.cameraPermissionGranted && uiState.cameraHardwareAvailable
  val minutes = uiState.matchTimeRemainingSec / 60
  val seconds = uiState.matchTimeRemainingSec % 60
  val timerText = String.format("%02d:%02d", minutes, seconds)

  Box(modifier = modifier.fillMaxSize().background(ArenaObsidian)) {
    // 1. Live Rear Camera OR Simulated Tactical AR Room Grid
    CameraArLayer(
      useLiveCamera = uiState.useLiveCamera,
      cameraPermissionGranted = uiState.cameraPermissionGranted,
      cameraHardwareAvailable = uiState.cameraHardwareAvailable,
      aimOffsetX = uiState.aimOffsetX,
      aimOffsetY = uiState.aimOffsetY,
      onCameraHardwareResult = onCameraHardwareResult,
      modifier = Modifier.fillMaxSize(),
    )

    // 2. AR Combat Layer (Targets, Tracers, Crosshair, Hit Markers, Recoil)
    ArCombatCanvas(
      uiState = uiState,
      onDragAim = onDragAim,
      modifier = Modifier.fillMaxSize(),
    )

    // 3. Top Tactical HUD & Bottom Weapon Dock inside safeDrawing insets
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // TOP HUD
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              0f to Color(0xDD060A10),
              0.78f to Color(0x88060A10),
              1f to Color.Transparent,
            )
          )
          .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        // Action Bar Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            IconButton(
              onClick = onBackToLobby,
              modifier = Modifier.testTag("arena_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back_lobby),
                tint = TextPrimary,
              )
            }

            // Camera / Sim Grid Toggle Pill
            Surface(
              onClick = {
                if (!uiState.cameraPermissionGranted && !uiState.useLiveCamera) {
                  onRequestCameraPermission()
                } else {
                  onToggleCameraMode()
                }
              },
              color = if (isUsingLiveCamera) EmeraldShield.copy(alpha = 0.2f) else ArenaSurfaceGlass,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (isUsingLiveCamera) EmeraldShield else CyanPulse.copy(alpha = 0.55f)),
              modifier = Modifier.testTag("camera_toggle_chip"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = if (isUsingLiveCamera) Icons.Rounded.CameraAlt else Icons.Rounded.GridOn,
                  contentDescription = stringResource(R.string.cd_camera_toggle),
                  tint = if (isUsingLiveCamera) EmeraldShield else CyanPulse,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = if (isUsingLiveCamera) "CAM AR" else "SIM GRID",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isUsingLiveCamera) EmeraldShield else CyanPulse,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }

          // Center Clock & Score Pill
          Surface(
            color = ArenaSurfaceGlass,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ArenaOutline),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (uiState.gameMode.isSquadMode) {
                Text(
                  text = "${uiState.alphaScore}",
                  style = MaterialTheme.typography.titleMedium,
                  color = CyanPulse,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = timerText,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (uiState.matchTimeRemainingSec <= 20) CrimsonLaser else TextPrimary,
                )
                Text(
                  text = "${uiState.bravoScore}",
                  style = MaterialTheme.typography.titleMedium,
                  color = CrimsonLaser,
                  fontWeight = FontWeight.Bold,
                )
              } else {
                Text(
                  text = "${localPlayer?.kills ?: 0} KO",
                  style = MaterialTheme.typography.labelLarge,
                  color = CyanPulse,
                )
                Text(
                  text = timerText,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (uiState.matchTimeRemainingSec <= 20) CrimsonLaser else TextPrimary,
                )
              }
            }
          }

          // Right icons: Audio, Scoreboard, System Notes
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onToggleAudio,
              modifier = Modifier.testTag("audio_toggle_button"),
            ) {
              Icon(
                imageVector = if (uiState.audioEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(R.string.cd_audio_toggle),
                tint = if (uiState.audioEnabled) TextPrimary else CrimsonLaser,
                modifier = Modifier.size(20.dp),
              )
            }
            IconButton(
              onClick = { onToggleScoreboard(true) },
              modifier = Modifier.testTag("scoreboard_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Leaderboard,
                contentDescription = stringResource(R.string.cd_scoreboard),
                tint = AmberTactical,
                modifier = Modifier.size(20.dp),
              )
            }
            IconButton(
              onClick = onOpenSystemNotes,
              modifier = Modifier.testTag("arena_system_notes_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = stringResource(R.string.cd_system_notes),
                tint = TextSecondary,
                modifier = Modifier.size(19.dp),
              )
            }
          }
        }

        // Exact 200 HP Health Bar & Shield Status
        Surface(
          color = ArenaSurfaceGlass,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, hpColor.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(localPlayer?.squad?.color ?: CyanPulse)
                )
                Text(
                  text = localPlayer?.name ?: uiState.localPlayerName,
                  style = MaterialTheme.typography.labelLarge,
                  color = TextPrimary,
                )
                if (uiState.hitStreak >= 2) {
                  Surface(
                    color = AmberTactical.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(4.dp),
                  ) {
                    Text(
                      text = "${uiState.hitStreak}x STREAK",
                      style = MaterialTheme.typography.labelSmall,
                      color = AmberTactical,
                      modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                  }
                }
              }

              Text(
                text = "$hp / $maxHp HP",
                style = MaterialTheme.typography.titleLarge,
                color = hpColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("local_hp_readout"),
              )
            }
            Spacer(modifier = Modifier.height(5.dp))
            LinearProgressIndicator(
              progress = { hpRatio },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
              color = hpColor,
              trackColor = Color(0xFF142030),
            )
          }
        }

        // Denied Camera Permission Recovery Banner
        AnimatedVisibility(
          visible = uiState.cameraPermissionDeniedOnce && !uiState.cameraPermissionGranted && uiState.useLiveCamera,
        ) {
          Surface(
            color = Color(0xE61A0E14),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CrimsonLaser.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Camera permission denied", style = MaterialTheme.typography.labelLarge, color = CrimsonLaser)
                Text("Playing safely in Simulated AR Grid.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary, fontSize = 11.sp)
              }
              OutlinedButton(
                onClick = onOpenAppSettings,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CyanPulse),
              ) {
                Text("Settings", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
              }
              OutlinedButton(
                onClick = onUseSimGrid,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, ArenaOutline),
              ) {
                Text("OK", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
              }
            }
          }
        }

        // Pass & Test Quick Player Switcher Strip
        if (uiState.transportMode == NetworkTransportMode.PASS_AND_TEST) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            uiState.players.forEach { p ->
              val active = p.id == uiState.controlledPlayerId
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (active) p.squad.color.copy(alpha = 0.25f) else ArenaSurfaceGlass)
                  .border(
                    width = if (active) 1.5.dp else 1.dp,
                    color = if (active) p.squad.color else ArenaOutline,
                    shape = RoundedCornerShape(8.dp),
                  )
                  .clickable { onSwitchControlledPlayer(p.id) }
                  .padding(vertical = 5.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "${p.name} (${p.hp})",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (active) TextPrimary else TextSecondary,
                )
              }
            }
          }
        }

        // Compact Kill Feed
        if (uiState.killFeed.isNotEmpty()) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            uiState.killFeed.take(2).forEach { entry ->
              Surface(
                color = Color(0xCC060A10),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, entry.accentColor.copy(alpha = 0.5f)),
              ) {
                Text(
                  text = "${entry.attackerName} [${entry.weaponShort}] ${entry.victimName}",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextPrimary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }
        }
      }

      // BOTTOM WEAPON DOCK
      WeaponDock(
        uiState = uiState,
        onSelectWeapon = onSelectWeapon,
        onFire = onFire,
        onReload = onReload,
        onSimIncomingHit = onSimIncomingHit,
      )
    }

    // 4. KO / Respawn Overlay
    AnimatedVisibility(
      visible = localPlayer != null && !localPlayer.isAlive && !uiState.showScoreboardInMatch,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      val remSec = (((localPlayer?.respawnRemainingMs ?: 0L) + 999L) / 1000L).coerceAtLeast(1L)
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0xB818040A)),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          color = Color(0xEE0D0A10),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(2.dp, CrimsonLaser),
          modifier = Modifier.padding(horizontal = 32.dp),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "ELIMINATED",
              style = MaterialTheme.typography.displayLarge,
              color = CrimsonLaser,
            )
            Text(
              text = "0 / $MAX_PLAYER_HP HP",
              style = MaterialTheme.typography.labelLarge,
              color = TextSecondary,
            )
            Text(
              text = "Respawning in ${remSec}s...",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
              onClick = onInstantRespawn,
              colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ArenaObsidian),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("instant_respawn_button"),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("RESPAWN ($MAX_PLAYER_HP HP)", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }

    // 5. Scoreboard / Match Over Overlay
    if (uiState.showScoreboardInMatch) {
      ScoreboardOverlay(
        uiState = uiState,
        onResume = { onToggleScoreboard(false) },
        onRematch = onRematch,
        onReturnToLobby = onBackToLobby,
      )
    }
  }
}
