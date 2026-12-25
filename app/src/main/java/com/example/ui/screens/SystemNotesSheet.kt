package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ArenaUiState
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemNotesSheet(
  uiState: ArenaUiState,
  onDismiss: () -> Unit,
  onRequestCameraPermission: () -> Unit,
  onOpenAppSettings: () -> Unit,
  onToggleAudio: () -> Unit,
  onToggleHaptics: () -> Unit,
  onToggleGyro: () -> Unit,
  onRefreshLan: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = ArenaSurface,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "SYSTEM, PERMISSIONS & ANDROID 10+ BRIDGE",
        style = MaterialTheme.typography.titleLarge,
        color = CyanPulse,
      )

      // Runtime Hardware Controls
      Surface(
        color = ArenaSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          ToggleRow("Synthesized Web/PCM SFX", "Zero external audio assets", uiState.audioEnabled, onToggleAudio)
          ToggleRow("Tactical Haptic Recoil", "VibrationEffect per weapon", uiState.hapticsEnabled, onToggleHaptics)
          ToggleRow(
            "Gyroscope AR Aim",
            if (uiState.gyroAvailable) "Sensor active (DisplayManager remapped)" else "No gyro detected — drag aim active",
            uiState.gyroEnabled && uiState.gyroAvailable,
            onToggleGyro,
          )
        }
      }

      // Camera Permission Status
      Surface(
        color = ArenaSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
          1.dp,
          if (uiState.cameraPermissionGranted) EmeraldShield.copy(alpha = 0.5f) else CrimsonLaser.copy(alpha = 0.5f),
        ),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("CAMERA PERMISSION", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(
              text = if (uiState.cameraPermissionGranted) "GRANTED" else "FALLBACK GRID",
              style = MaterialTheme.typography.labelSmall,
              color = if (uiState.cameraPermissionGranted) EmeraldShield else AmberTactical,
            )
          }
          Text(
            text = "Uses CameraX rear preview when allowed. Automatically falls back to the animated perspective AR room grid if denied or unavailable.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onRequestCameraPermission,
              border = BorderStroke(1.dp, CyanPulse),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.testTag("sheet_grant_camera"),
            ) {
              Text("Request Camera", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
            }
            OutlinedButton(
              onClick = onOpenAppSettings,
              border = BorderStroke(1.dp, ArenaOutline),
              shape = RoundedCornerShape(8.dp),
            ) {
              Text("App Settings", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            }
          }
        }
      }

      // LAN UDP Multiplayer Bridge Telemetry
      Surface(
        color = ArenaSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("LAN UDP BRIDGE", style = MaterialTheme.typography.labelLarge, color = EmeraldShield)
            Text("PORT ${uiState.lanStatus.port}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
          }
          Text("Local IP: ${uiState.lanStatus.localIp}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
          Text(
            text = "Packets TX ${uiState.lanStatus.packetsSent} • RX ${uiState.lanStatus.packetsReceived} • Peers ${uiState.lanStatus.peers.size}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
          Text(uiState.lanStatus.lastEvent, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
          OutlinedButton(
            onClick = onRefreshLan,
            border = BorderStroke(1.dp, EmeraldShield),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text("Start / Refresh LAN Broadcast", style = MaterialTheme.typography.labelSmall, color = EmeraldShield)
          }
        }
      }

      // Android 10+ (API 29+) Packaging Notes
      Surface(
        color = ArenaSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("ANDROID 10+ (API 29+) BUILD NOTES", style = MaterialTheme.typography.labelLarge, color = AmberTactical)
          Text("• Scoped storage compliant: zero legacy external storage permissions requested.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Text("• Native CameraX + DisplayManager sensor remapping for API 24–37+.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Text("• Lightweight zero-asset audio (AudioTrack PCM synth) and procedural Canvas HUD.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Text("• LAN sync JSON schema (JOIN / HIT / SYNC) on UDP :45454 ready for nearby phones on Wi-Fi or hotspot.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
      }

      Spacer(modifier = Modifier.height(18.dp))
    }
  }
}

@Composable
private fun ToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onToggle: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
      Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
    }
    Switch(
      checked = checked,
      onCheckedChange = { onToggle() },
      colors = SwitchDefaults.colors(
        checkedThumbColor = ArenaObsidian,
        checkedTrackColor = CyanPulse,
      ),
    )
  }
}
