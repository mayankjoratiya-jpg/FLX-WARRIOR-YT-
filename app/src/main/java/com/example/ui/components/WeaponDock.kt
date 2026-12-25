package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ArenaUiState
import com.example.model.WeaponCatalog
import com.example.model.WeaponId
import com.example.ui.theme.AmberTactical
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurfaceGlass
import com.example.ui.theme.CrimsonLaser
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun WeaponDock(
  uiState: ArenaUiState,
  onSelectWeapon: (WeaponId) -> Unit,
  onFire: () -> Unit,
  onReload: () -> Unit,
  onSimIncomingHit: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val weapon = uiState.currentWeapon
  val ammo = uiState.currentAmmo
  val ammoRatio = (ammo.toFloat() / weapon.magSize.toFloat()).coerceIn(0f, 1f)
  var isTriggerHeld by remember { mutableStateOf(false) }

  // Hold-to-fire loop for auto weapons (Pulse Rifle / Rapid Blaster)
  LaunchedEffect(isTriggerHeld, weapon.id, uiState.isReloading, uiState.isMatchRunning) {
    if (isTriggerHeld && weapon.isAuto && uiState.isMatchRunning) {
      while (isTriggerHeld) {
        onFire()
        delay(weapon.fireRateMs.coerceAtLeast(80L))
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(
        Brush.verticalGradient(
          0f to Color.Transparent,
          0.25f to Color(0xBB060A10),
          1f to Color(0xF0060A10),
        )
      )
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Reload / Ammo status bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = weapon.name.uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = weapon.accentColor,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            color = weapon.accentColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, weapon.accentColor.copy(alpha = 0.45f)),
          ) {
            Text(
              text = "${weapon.damage} DMG",
              style = MaterialTheme.typography.labelSmall,
              color = weapon.accentColor,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
          progress = { if (uiState.isReloading) uiState.reloadProgress else ammoRatio },
          modifier = Modifier
            .fillMaxWidth(0.92f)
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp)),
          color = when {
            uiState.isReloading -> AmberTactical
            ammoRatio <= 0.25f -> CrimsonLaser
            else -> weapon.accentColor
          },
          trackColor = ArenaOutline,
        )
      }

      Text(
        text = if (uiState.isReloading) "RELOAD" else "$ammo/${weapon.magSize}",
        style = MaterialTheme.typography.headlineMedium,
        color = when {
          uiState.isReloading -> AmberTactical
          ammo <= 3 -> CrimsonLaser
          else -> TextPrimary
        },
        fontSize = 20.sp,
      )
    }

    // Primary Fire & Tactical Controls Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Reload Button (48dp+ min target)
      Surface(
        onClick = onReload,
        color = ArenaSurfaceGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (uiState.isReloading) AmberTactical else ArenaOutline),
        modifier = Modifier
          .height(60.dp)
          .width(72.dp)
          .testTag("reload_button"),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.cd_reload_weapon),
            tint = if (uiState.isReloading) AmberTactical else TextPrimary,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = "RELOAD",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
      }

      // Main FIRE Trigger Button
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .weight(1f)
          .height(64.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.horizontalGradient(
              listOf(
                weapon.accentColor.copy(alpha = if (isTriggerHeld) 1f else 0.9f),
                weapon.accentColor.copy(alpha = 0.72f),
              )
            )
          )
          .border(
            width = if (isTriggerHeld) 2.5.dp else 1.5.dp,
            color = if (isTriggerHeld) Color.White else weapon.accentColor,
            shape = RoundedCornerShape(16.dp),
          )
          .pointerInput(weapon.id) {
            detectTapGestures(
              onPress = {
                isTriggerHeld = true
                onFire()
                tryAwaitRelease()
                isTriggerHeld = false
              }
            )
          }
          .testTag("fire_button"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (uiState.lockedTargetId != null) Icons.Rounded.Adjust else Icons.Rounded.Bolt,
            contentDescription = stringResource(R.string.cd_fire_trigger),
            tint = ArenaObsidian,
            modifier = Modifier.size(26.dp),
          )
          Text(
            text = if (uiState.lockedTargetId != null) "FIRE • LOCKED" else "FIRE",
            style = MaterialTheme.typography.titleLarge,
            color = ArenaObsidian,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      // Sim Incoming Hit (lets solo preview users immediately test 200 HP damage flash, KO & respawn!)
      Surface(
        onClick = onSimIncomingHit,
        color = CrimsonLaser.copy(alpha = 0.16f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CrimsonLaser.copy(alpha = 0.55f)),
        modifier = Modifier
          .height(60.dp)
          .width(72.dp)
          .testTag("sim_hit_button"),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = "Simulate incoming hit",
            tint = CrimsonLaser,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "TEST HIT",
            style = MaterialTheme.typography.labelSmall,
            color = CrimsonLaser,
          )
        }
      }
    }

    // 4-Weapon Selector Strip
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      WeaponCatalog.all.forEach { spec ->
        val selected = spec.id == uiState.selectedWeaponId
        val magLeft = uiState.weaponAmmo[spec.id] ?: spec.magSize
        Box(
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
              if (selected) spec.accentColor.copy(alpha = 0.22f) else ArenaSurfaceGlass
            )
            .border(
              width = if (selected) 1.5.dp else 1.dp,
              color = if (selected) spec.accentColor else ArenaOutline,
              shape = RoundedCornerShape(10.dp),
            )
            .clickable { onSelectWeapon(spec.id) }
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .testTag("weapon_${spec.shortName.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(spec.accentColor)
              )
              Text(
                text = spec.shortName,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) TextPrimary else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              )
            }
            Text(
              text = "$magLeft • ${spec.damage}d",
              style = MaterialTheme.typography.labelSmall,
              color = if (selected) spec.accentColor else TextMuted,
            )
          }
        }
      }
    }
  }
}
