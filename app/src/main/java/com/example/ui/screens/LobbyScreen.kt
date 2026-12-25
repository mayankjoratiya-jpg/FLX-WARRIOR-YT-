package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ArenaUiState
import com.example.model.GameMode
import com.example.model.MAX_PLAYER_HP
import com.example.model.NetworkTransportMode
import com.example.model.PlayerState
import com.example.model.WeaponCatalog
import com.example.model.WeaponId
import com.example.ui.theme.AmberTactical
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.CrimsonLaser
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LobbyScreen(
  uiState: ArenaUiState,
  onSelectGameMode: (GameMode) -> Unit,
  onSelectTransportMode: (NetworkTransportMode) -> Unit,
  onSelectWeapon: (WeaponId) -> Unit,
  onUpdatePlayerName: (String) -> Unit,
  onUpdateRoomCode: (String) -> Unit,
  onRandomizeRoomCode: () -> Unit,
  onOpenSystemNotes: () -> Unit,
  onRequestCamera: () -> Unit,
  onDeploy: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  val previewPainter = if (LocalInspectionMode.current) {
    painterResource(R.drawable.img_arena_banner_1798197108434)
  } else {
    null
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          0f to Color(0xFF0A1220),
          0.35f to ArenaObsidian,
          1f to Color(0xFF05080D),
        )
      )
      .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .padding(horizontal = 16.dp),
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(scrollState)
          .padding(top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Hero Arena Banner
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, ArenaOutline, RoundedCornerShape(18.dp))
        ) {
          AsyncImage(
            model = R.drawable.img_arena_banner_1798197108434,
            contentDescription = stringResource(R.string.cd_arena_banner),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  0f to Color(0x55060A10),
                  0.5f to Color(0x33060A10),
                  1f to Color(0xEE060A10),
                )
              )
          )

          // Top status badges inside banner
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = Color(0xCC060A10),
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.55f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(EmeraldShield)
                )
                Text(
                  text = "200 HP ARENA",
                  style = MaterialTheme.typography.labelSmall,
                  color = CyanPulse,
                )
              }
            }

            IconButton(
              onClick = onOpenSystemNotes,
              modifier = Modifier
                .clip(CircleShape)
                .background(Color(0xCC060A10))
                .border(1.dp, ArenaOutline, CircleShape)
                .testTag("lobby_system_notes_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = stringResource(R.string.cd_system_notes),
                tint = TextPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          // Title bottom overlay
          Column(
            modifier = Modifier
              .align(Alignment.BottomStart)
              .padding(horizontal = 14.dp, vertical = 12.dp),
          ) {
            Text(
              text = "ARENA FIRE AR",
              style = MaterialTheme.typography.displayLarge,
              color = TextPrimary,
              fontSize = 30.sp,
            )
            Text(
              text = "Tactical laser combat • Live camera or Sim AR grid",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        }

        // Player Callsign & Room Code Card
        Surface(
          color = ArenaSurface,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, ArenaOutline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = uiState.localPlayerName,
              onValueChange = onUpdatePlayerName,
              label = { Text("CALLSIGN", style = MaterialTheme.typography.labelSmall) },
              singleLine = true,
              textStyle = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyanPulse,
                unfocusedBorderColor = ArenaOutline,
                focusedLabelColor = CyanPulse,
                unfocusedLabelColor = TextMuted,
              ),
              modifier = Modifier
                .weight(1.2f)
                .testTag("callsign_input"),
            )
            OutlinedTextField(
              value = uiState.roomCode,
              onValueChange = onUpdateRoomCode,
              label = { Text("ROOM", style = MaterialTheme.typography.labelSmall) },
              singleLine = true,
              textStyle = MaterialTheme.typography.labelLarge.copy(color = AmberTactical),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AmberTactical,
                unfocusedBorderColor = ArenaOutline,
                focusedLabelColor = AmberTactical,
                unfocusedLabelColor = TextMuted,
              ),
              modifier = Modifier
                .weight(0.9f)
                .testTag("room_code_input"),
            )
            IconButton(
              onClick = onRandomizeRoomCode,
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(ArenaSurfaceElevated)
                .border(1.dp, ArenaOutline, RoundedCornerShape(10.dp))
                .testTag("randomize_room_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "New room code",
                tint = AmberTactical,
              )
            }
          }
        }

        // Match Mode Selector (1v1 / 4P FFA / 2v2 Squads)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Rounded.Groups, contentDescription = null, tint = CyanPulse, modifier = Modifier.size(18.dp))
            Text("MATCH MODE", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            GameMode.entries.forEach { mode ->
              val selected = mode == uiState.gameMode
              Surface(
                onClick = { onSelectGameMode(mode) },
                color = if (selected) CyanPulse.copy(alpha = 0.18f) else ArenaSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (selected) CyanPulse else ArenaOutline),
                modifier = Modifier
                  .weight(1f)
                  .height(58.dp)
                  .testTag("mode_${mode.shortLabel.lowercase()}"),
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  Text(
                    text = mode.shortLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (selected) CyanPulse else TextPrimary,
                  )
                  Text(
                    text = "${mode.playerCount} Players",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) TextPrimary else TextMuted,
                  )
                }
              }
            }
          }
        }

        // Multiplayer Transport Hook Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Rounded.Wifi, contentDescription = null, tint = EmeraldShield, modifier = Modifier.size(18.dp))
              Text("LINK & MULTIPLAYER", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            if (uiState.transportMode == NetworkTransportMode.LAN_UDP_BRIDGE) {
              Text(
                text = uiState.lanStatus.localIp,
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldShield,
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            NetworkTransportMode.entries.forEach { mode ->
              val selected = mode == uiState.transportMode
              val icon = when (mode) {
                NetworkTransportMode.LOCAL_BOTS -> Icons.Rounded.SmartToy
                NetworkTransportMode.LAN_UDP_BRIDGE -> Icons.Rounded.Wifi
                NetworkTransportMode.PASS_AND_TEST -> Icons.Rounded.Smartphone
              }
              Surface(
                onClick = { onSelectTransportMode(mode) },
                color = if (selected) EmeraldShield.copy(alpha = 0.16f) else ArenaSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (selected) EmeraldShield else ArenaOutline),
                modifier = Modifier
                  .weight(1f)
                  .height(68.dp)
                  .testTag("transport_${mode.name.lowercase()}"),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 6.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) EmeraldShield else TextSecondary,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.height(3.dp))
                  Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) TextPrimary else TextSecondary,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  )
                }
              }
            }
          }
          if (uiState.transportMode == NetworkTransportMode.LAN_UDP_BRIDGE) {
            Surface(
              color = ArenaSurfaceElevated,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, EmeraldShield.copy(alpha = 0.35f)),
            ) {
              Text(
                text = "UDP :${uiState.lanStatus.port} • ${uiState.lanStatus.lastEvent} • Peers: ${uiState.lanStatus.peers.size}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }

        // Starting Weapon Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = AmberTactical, modifier = Modifier.size(18.dp))
            Text("PRIMARY BLASTER", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            WeaponCatalog.all.forEach { weapon ->
              val selected = weapon.id == uiState.selectedWeaponId
              Column(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (selected) weapon.accentColor.copy(alpha = 0.2f) else ArenaSurface)
                  .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) weapon.accentColor else ArenaOutline,
                    shape = RoundedCornerShape(10.dp),
                  )
                  .clickable { onSelectWeapon(weapon.id) }
                  .padding(vertical = 10.dp, horizontal = 4.dp)
                  .testTag("lobby_weapon_${weapon.shortName.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = weapon.shortName,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) weapon.accentColor else TextPrimary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${weapon.damage} DMG",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
              }
            }
          }
        }

        // Live Roster Preview (Exact 200 HP)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "SQUAD ROSTER (${uiState.players.size}/${uiState.gameMode.playerCount} • $MAX_PLAYER_HP HP EACH)",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
          )
          Surface(
            color = ArenaSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ArenaOutline),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              uiState.players.forEach { player ->
                RosterRow(player = player)
              }
            }
          }
        }

        // Camera Permission Quick Row
        Surface(
          onClick = onRequestCamera,
          color = if (uiState.cameraPermissionGranted) EmeraldShield.copy(alpha = 0.12f) else ArenaSurfaceElevated,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(
            1.dp,
            if (uiState.cameraPermissionGranted) EmeraldShield.copy(alpha = 0.5f) else ArenaOutline,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("camera_permission_row"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CameraAlt,
              contentDescription = null,
              tint = if (uiState.cameraPermissionGranted) EmeraldShield else CyanPulse,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (uiState.cameraPermissionGranted) "Rear Camera Ready" else "Enable Live AR Camera",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              Text(
                text = if (uiState.cameraPermissionGranted) {
                  "Live CameraX AR feed active (Sim Grid toggle inside arena)"
                } else {
                  "Optional — falls back to Simulated AR Grid automatically"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                fontSize = 12.sp,
              )
            }
          }
        }
      }

      // Sticky Bottom Deploy Button
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp, bottom = 14.dp),
      ) {
        Button(
          onClick = onDeploy,
          colors = ButtonDefaults.buttonColors(
            containerColor = CyanPulse,
            contentColor = ArenaObsidian,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("deploy_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "DEPLOY TO ARENA",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun RosterRow(player: PlayerState) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(ArenaSurfaceElevated.copy(alpha = 0.7f))
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(10.dp)
          .clip(CircleShape)
          .background(player.squad.color)
      )
      Column {
        Text(
          text = player.name,
          style = MaterialTheme.typography.labelLarge,
          color = TextPrimary,
        )
        Text(
          text = buildString {
            append(player.squad.label)
            if (player.isHost) append(" • HOST")
            if (player.isBot) append(" • AI TARGET")
          },
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted,
        )
      }
    }

    Surface(
      color = EmeraldShield.copy(alpha = 0.14f),
      shape = RoundedCornerShape(6.dp),
      border = BorderStroke(1.dp, EmeraldShield.copy(alpha = 0.45f)),
    ) {
      Text(
        text = "${player.maxHp} HP",
        style = MaterialTheme.typography.labelSmall,
        color = EmeraldShield,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
  }
}
