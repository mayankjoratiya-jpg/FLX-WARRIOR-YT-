package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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

@Composable
fun ScoreboardOverlay(
  uiState: ArenaUiState,
  onResume: () -> Unit,
  onRematch: () -> Unit,
  onReturnToLobby: () -> Unit,
) {
  val ranked = uiState.players.sortedWith(
    compareByDescending<com.example.model.PlayerState> { it.kills }
      .thenByDescending { it.damageDealt }
      .thenBy { it.deaths }
  )
  val mvp = ranked.firstOrNull()

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xD805080E)),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = ArenaSurface,
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.5.dp, CyanPulse.copy(alpha = 0.6f)),
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 500.dp)
        .padding(horizontal = 18.dp),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = if (uiState.isMatchOver) "MATCH COMPLETE" else "LIVE SCOREBOARD",
              style = MaterialTheme.typography.headlineMedium,
              color = if (uiState.isMatchOver) AmberTactical else CyanPulse,
            )
            Text(
              text = "${uiState.gameMode.label} • Room ${uiState.roomCode}",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = AmberTactical,
            modifier = Modifier.size(32.dp),
          )
        }

        // Squad score banner if 2v2
        if (uiState.gameMode.isSquadMode) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              color = CyanPulse.copy(alpha = 0.14f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.5f)),
              modifier = Modifier.weight(1f),
            ) {
              Column(
                modifier = Modifier.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text("ALPHA SQUAD", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                Text("${uiState.alphaScore} KO", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
              }
            }
            Surface(
              color = CrimsonLaser.copy(alpha = 0.14f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, CrimsonLaser.copy(alpha = 0.5f)),
              modifier = Modifier.weight(1f),
            ) {
              Column(
                modifier = Modifier.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text("BRAVO SQUAD", style = MaterialTheme.typography.labelSmall, color = CrimsonLaser)
                Text("${uiState.bravoScore} KO", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
              }
            }
          }
        }

        // Player table
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("PLAYER", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.weight(1.4f))
            Text("K / D", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.weight(0.6f))
            Text("DMG", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.weight(0.5f))
            Text("HP", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.weight(0.6f))
          }
          ranked.forEach { p ->
            val isMvp = p.id == mvp?.id && (p.kills > 0 || p.damageDealt > 0)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (p.id == uiState.controlledPlayerId) CyanPulse.copy(alpha = 0.14f) else ArenaSurfaceElevated)
                .padding(horizontal = 10.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1.4f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(p.squad.color))
                Text(
                  text = if (isMvp) "${p.name} ★" else p.name,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (isMvp) AmberTactical else TextPrimary,
                )
              }
              Text("${p.kills}/${p.deaths}", style = MaterialTheme.typography.labelLarge, color = TextPrimary, modifier = Modifier.weight(0.6f))
              Text("${p.damageDealt}", style = MaterialTheme.typography.labelLarge, color = TextSecondary, modifier = Modifier.weight(0.5f))
              Text(
                text = "${p.hp}",
                style = MaterialTheme.typography.labelLarge,
                color = if (p.hp > 60) EmeraldShield else CrimsonLaser,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(0.6f),
              )
            }
          }
        }

        // Shot stats summary
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${uiState.shotCount}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text("SHOTS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${uiState.hitCount}", style = MaterialTheme.typography.titleLarge, color = CyanPulse)
            Text("HITS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${uiState.accuracyPercent}%", style = MaterialTheme.typography.titleLarge, color = EmeraldShield)
            Text("ACCURACY", style = MaterialTheme.typography.labelSmall, color = TextMuted)
          }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Action buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onReturnToLobby,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ArenaOutline),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("scoreboard_lobby_button"),
          ) {
            Text("LOBBY", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
          }

          if (uiState.isMatchOver) {
            Button(
              onClick = onRematch,
              colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ArenaObsidian),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("scoreboard_rematch_button"),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("REMATCH", style = MaterialTheme.typography.labelLarge)
            }
          } else {
            Button(
              onClick = onResume,
              colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ArenaObsidian),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("scoreboard_resume_button"),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("RESUME", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}
