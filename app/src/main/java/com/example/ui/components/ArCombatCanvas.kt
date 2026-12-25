package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.model.ArenaUiState
import com.example.model.PlayerState
import com.example.ui.theme.AmberTactical
import com.example.ui.theme.CrimsonLaser
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.ArenaViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArCombatCanvas(
  uiState: ArenaUiState,
  onDragAim: (dxNorm: Float, dyNorm: Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()
  val nowMs = System.currentTimeMillis()
  val activeWeapon = uiState.currentWeapon
  val shooter = uiState.localPlayer

  Box(
    modifier = modifier
      .fillMaxSize()
      .pointerInput(Unit) {
        detectDragGestures { change, dragAmount ->
          change.consume()
          if (size.width > 0 && size.height > 0) {
            val dx = -(dragAmount.x / size.width.toFloat()) * 1.15f
            val dy = -(dragAmount.y / size.height.toFloat()) * 1.0f
            onDragAim(dx, dy)
          }
        }
      }
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val shakeX = uiState.recoilShakeX
      val shakeY = uiState.recoilShakeY

      // 1. Render remote/bot AR players as tactical holographic laser-tag silhouettes
      val sortedOpponents = uiState.players
        .filter { it.id != uiState.controlledPlayerId }
        .sortedBy { it.targetZ }

      sortedOpponents.forEach { target ->
        val sx = ArenaViewModel.computeTargetScreenX(target, uiState.aimOffsetX) * w + shakeX * 0.45f
        val sy = ArenaViewModel.computeTargetScreenY(target, uiState.aimOffsetY) * h + shakeY * 0.45f
        val isLocked = target.id == uiState.lockedTargetId
        val isAlly = shooter != null && uiState.gameMode.isSquadMode && target.squad == shooter.squad
        drawArTargetSilhouette(
          target = target,
          center = Offset(sx, sy),
          scale = target.targetZ * (w / 1080f).coerceIn(0.65f, 1.3f),
          isLocked = isLocked,
          isAlly = isAlly,
          textMeasurer = textMeasurer,
        )
      }

      // 2. Render laser tracer bolts
      uiState.tracers.forEach { tracer ->
        val age = ((nowMs - tracer.createdAtMs).toFloat() / tracer.durationMs).coerceIn(0f, 1f)
        val alpha = 1f - age
        val start = Offset(tracer.startX * w + shakeX * 0.3f, tracer.startY * h + shakeY * 0.4f)
        val end = Offset(tracer.endX * w + shakeX * 0.6f, tracer.endY * h + shakeY * 0.6f)
        // Outer glow
        drawLine(
          color = tracer.color.copy(alpha = alpha * 0.45f),
          start = start,
          end = end,
          strokeWidth = tracer.thicknessPx * 2.6f,
          cap = StrokeCap.Round,
        )
        // Core hot white beam
        drawLine(
          color = Color.White.copy(alpha = alpha * 0.95f),
          start = start,
          end = end,
          strokeWidth = tracer.thicknessPx * 0.7f,
          cap = StrokeCap.Round,
        )
        // Impact starburst
        drawCircle(
          color = tracer.color.copy(alpha = alpha * 0.65f),
          radius = (18f + age * 28f),
          center = end,
        )
      }

      // 3. Muzzle flash starburst near bottom-center gun emitter
      if (uiState.muzzleFlashAlpha > 0.02f) {
        val muzzleCenter = Offset(w * 0.5f + shakeX * 0.5f, h * 0.78f + shakeY * 0.5f)
        val flashR = 65f + (1f - uiState.muzzleFlashAlpha) * 35f
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              Color.White.copy(alpha = uiState.muzzleFlashAlpha * 0.95f),
              activeWeapon.accentColor.copy(alpha = uiState.muzzleFlashAlpha * 0.65f),
              Color.Transparent,
            ),
            center = muzzleCenter,
            radius = flashR,
          ),
          radius = flashR,
          center = muzzleCenter,
        )
        for (i in 0 until 6) {
          val angle = (i * 60.0 + 18.0) * PI / 180.0
          val tip = Offset(
            muzzleCenter.x + cos(angle).toFloat() * flashR * 1.15f,
            muzzleCenter.y + sin(angle).toFloat() * flashR * 1.15f,
          )
          drawLine(
            color = activeWeapon.accentColor.copy(alpha = uiState.muzzleFlashAlpha * 0.8f),
            start = muzzleCenter,
            end = tip,
            strokeWidth = 4f,
            cap = StrokeCap.Round,
          )
        }
      }

      // 4. First-person tactical blaster silhouette with recoil kick
      drawWeaponBarrelHud(
        weaponAccent = activeWeapon.accentColor,
        kick = uiState.gunKickProgress,
        shakeX = shakeX,
        shakeY = shakeY,
      )

      // 5. Center Crosshair & Lock-On Reticle
      val crossCenter = Offset(w * 0.5f, h * 0.45f)
      val hasLock = uiState.lockedTargetId != null
      drawCrosshairReticle(
        center = crossCenter,
        spreadPx = uiState.crosshairSpread,
        accentColor = if (hasLock) CrimsonLaser else activeWeapon.accentColor,
        isLocked = hasLock,
      )

      // 6. Hit confirmation X marker
      if (uiState.hitMarkerAlpha > 0.02f) {
        val hmColor = if (uiState.hitMarkerIsKo) CrimsonLaser else Color.White
        val a = uiState.hitMarkerAlpha
        val inner = 12f
        val outer = if (uiState.hitMarkerIsKo) 38f else 28f
        val sw = if (uiState.hitMarkerIsKo) 6f else 4f
        drawLine(hmColor.copy(alpha = a), crossCenter + Offset(-outer, -outer), crossCenter + Offset(-inner, -inner), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(hmColor.copy(alpha = a), crossCenter + Offset(outer, -outer), crossCenter + Offset(inner, -inner), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(hmColor.copy(alpha = a), crossCenter + Offset(-outer, outer), crossCenter + Offset(-inner, inner), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(hmColor.copy(alpha = a), crossCenter + Offset(outer, outer), crossCenter + Offset(inner, inner), strokeWidth = sw, cap = StrokeCap.Round)
      }

      // 7. Floating damage numbers
      uiState.damageNumbers.forEach { fx ->
        val progress = ((nowMs - fx.createdAtMs).toFloat() / fx.durationMs).coerceIn(0f, 1f)
        val alpha = 1f - progress * progress
        val textStyle = TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = if (fx.isCritOrKo) 18.sp else 14.sp,
          color = fx.color.copy(alpha = alpha),
        )
        val measured = textMeasurer.measure(fx.text, style = textStyle)
        val px = fx.x * w - measured.size.width / 2f
        val py = fx.y * h - progress * 64f
        drawText(
          textLayoutResult = measured,
          topLeft = Offset(px, py),
        )
      }

      // 8. Incoming damage shield flash vignette
      if (uiState.incomingDamageFlash > 0.02f) {
        val alpha = uiState.incomingDamageFlash * 0.58f
        drawRect(
          brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Transparent, CrimsonLaser.copy(alpha = alpha)),
            center = Offset(w * 0.5f, h * 0.45f),
            radius = maxOf(w, h) * 0.65f,
          )
        )
        drawRect(
          color = CrimsonLaser.copy(alpha = uiState.incomingDamageFlash * 0.65f),
          style = Stroke(width = 14f),
        )
      }
    }
  }
}

private fun DrawScope.drawArTargetSilhouette(
  target: PlayerState,
  center: Offset,
  scale: Float,
  isLocked: Boolean,
  isAlly: Boolean,
  textMeasurer: TextMeasurer,
) {
  val baseColor = when {
    !target.isAlive -> Color(0xFF475569)
    target.hitFlash > 0.25f -> Color.White
    isAlly -> EmeraldShield
    else -> target.squad.color
  }

  val bodyW = 112f * scale
  val bodyH = 195f * scale
  val alpha = if (target.isAlive) 0.92f else 0.34f

  // Outer AR target tracking brackets when locked on
  if (isLocked && target.isAlive) {
    val bx = center.x - bodyW * 0.72f
    val by = center.y - bodyH * 0.62f
    val bw = bodyW * 1.44f
    val bh = bodyH * 1.24f
    val corner = 24f * scale
    val lockColor = CrimsonLaser
    // Top-left
    drawLine(lockColor, Offset(bx, by), Offset(bx + corner, by), 4.5f)
    drawLine(lockColor, Offset(bx, by), Offset(bx, by + corner), 4.5f)
    // Top-right
    drawLine(lockColor, Offset(bx + bw, by), Offset(bx + bw - corner, by), 4.5f)
    drawLine(lockColor, Offset(bx + bw, by), Offset(bx + bw, by + corner), 4.5f)
    // Bottom-left
    drawLine(lockColor, Offset(bx, by + bh), Offset(bx + corner, by + bh), 4.5f)
    drawLine(lockColor, Offset(bx, by + bh), Offset(bx, by + bh - corner), 4.5f)
    // Bottom-right
    drawLine(lockColor, Offset(bx + bw, by + bh), Offset(bx + bw - corner, by + bh), 4.5f)
    drawLine(lockColor, Offset(bx + bw, by + bh), Offset(bx + bw, by + bh - corner), 4.5f)
  }

  // Ground shadow ring
  drawOval(
    color = baseColor.copy(alpha = alpha * 0.28f),
    topLeft = Offset(center.x - bodyW * 0.52f, center.y + bodyH * 0.44f),
    size = Size(bodyW * 1.04f, 18f * scale),
  )

  // Tactical Torso Armor
  val torsoTop = center.y - bodyH * 0.24f
  val torsoRect = Size(bodyW * 0.84f, bodyH * 0.52f)
  drawRoundRect(
    color = Color(0xFF0A1220).copy(alpha = alpha * 0.82f),
    topLeft = Offset(center.x - torsoRect.width / 2f, torsoTop),
    size = torsoRect,
    cornerRadius = CornerRadius(18f * scale, 18f * scale),
  )
  drawRoundRect(
    color = baseColor.copy(alpha = alpha),
    topLeft = Offset(center.x - torsoRect.width / 2f, torsoTop),
    size = torsoRect,
    cornerRadius = CornerRadius(18f * scale, 18f * scale),
    style = Stroke(width = if (isLocked) 4.2f else 2.8f),
  )

  // Head / Visor Helmet
  val headR = bodyW * 0.28f
  val headCenter = Offset(center.x, center.y - bodyH * 0.39f)
  drawCircle(
    color = Color(0xFF0A1220).copy(alpha = alpha * 0.86f),
    radius = headR,
    center = headCenter,
  )
  drawCircle(
    color = baseColor.copy(alpha = alpha),
    radius = headR,
    center = headCenter,
    style = Stroke(width = 2.8f),
  )
  // Glowing visor strip
  drawRoundRect(
    color = baseColor.copy(alpha = if (target.isAlive) 0.95f else 0.2f),
    topLeft = Offset(headCenter.x - headR * 0.62f, headCenter.y - headR * 0.16f),
    size = Size(headR * 1.24f, headR * 0.34f),
    cornerRadius = CornerRadius(6f * scale, 6f * scale),
  )

  // Chest laser-tag sensor core (critical hit zone!)
  if (target.isAlive) {
    val chestCenter = Offset(center.x, torsoTop + torsoRect.height * 0.42f)
    drawCircle(
      color = baseColor.copy(alpha = 0.28f),
      radius = bodyW * 0.22f,
      center = chestCenter,
    )
    drawCircle(
      color = if (isLocked) AmberTactical else baseColor,
      radius = bodyW * 0.11f,
      center = chestCenter,
    )
    drawCircle(
      color = Color.White.copy(alpha = 0.9f),
      radius = bodyW * 0.045f,
      center = chestCenter,
    )
  }

  // Name + Exact 200 HP Bar above helmet
  val barW = (138f * scale).coerceAtLeast(108f)
  val barH = 11f
  val barLeft = center.x - barW / 2f
  val barTop = headCenter.y - headR - 28f

  val labelText = if (target.isAlive) {
    "${target.name}  ${target.hp}/${target.maxHp}"
  } else {
    val sec = ((target.respawnRemainingMs + 999) / 1000).coerceAtLeast(1)
    "${target.name}  KO (${sec}s)"
  }

  val tagLayout = textMeasurer.measure(
    text = labelText,
    style = TextStyle(
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 10.sp,
      color = if (target.isAlive) TextPrimary else CrimsonLaser,
    ),
  )
  drawRoundRect(
    color = Color(0xCC060A10),
    topLeft = Offset(center.x - tagLayout.size.width / 2f - 8f, barTop - tagLayout.size.height - 8f),
    size = Size(tagLayout.size.width + 16f, tagLayout.size.height + 5f),
    cornerRadius = CornerRadius(6f, 6f),
  )
  drawText(
    textLayoutResult = tagLayout,
    topLeft = Offset(center.x - tagLayout.size.width / 2f, barTop - tagLayout.size.height - 6f),
  )

  // HP Bar track
  drawRoundRect(
    color = Color(0xCC081018),
    topLeft = Offset(barLeft, barTop),
    size = Size(barW, barH),
    cornerRadius = CornerRadius(4f, 4f),
  )
  val hpRatio = (target.hp.toFloat() / target.maxHp.toFloat()).coerceIn(0f, 1f)
  val hpFillColor = when {
    !target.isAlive -> Color.Transparent
    hpRatio > 0.55f -> EmeraldShield
    hpRatio > 0.25f -> AmberTactical
    else -> CrimsonLaser
  }
  if (hpRatio > 0f) {
    drawRoundRect(
      color = hpFillColor,
      topLeft = Offset(barLeft + 1.5f, barTop + 1.5f),
      size = Size((barW - 3f) * hpRatio, barH - 3f),
      cornerRadius = CornerRadius(3f, 3f),
    )
  }
}

private fun DrawScope.drawWeaponBarrelHud(
  weaponAccent: Color,
  kick: Float,
  shakeX: Float,
  shakeY: Float,
) {
  val w = size.width
  val h = size.height
  val kickOffset = kick * 26f
  val baseY = h * 0.85f + kickOffset + shakeY * 0.5f
  val centerX = w * 0.5f + shakeX * 0.4f

  val barrelPath = Path().apply {
    moveTo(centerX - 68f, baseY + 60f)
    lineTo(centerX - 30f, baseY - 62f)
    lineTo(centerX + 30f, baseY - 62f)
    lineTo(centerX + 68f, baseY + 60f)
    close()
  }

  drawPath(
    path = barrelPath,
    color = Color(0x880B1320),
  )
  drawPath(
    path = barrelPath,
    color = weaponAccent.copy(alpha = 0.55f + kick * 0.4f),
    style = Stroke(width = 2.6f),
  )

  // Glowing side rail lines
  drawLine(
    color = weaponAccent.copy(alpha = 0.85f),
    start = Offset(centerX - 18f, baseY - 54f),
    end = Offset(centerX - 28f, baseY + 12f),
    strokeWidth = 3.2f,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = weaponAccent.copy(alpha = 0.85f),
    start = Offset(centerX + 18f, baseY - 54f),
    end = Offset(centerX + 28f, baseY + 12f),
    strokeWidth = 3.2f,
    cap = StrokeCap.Round,
  )
}

private fun DrawScope.drawCrosshairReticle(
  center: Offset,
  spreadPx: Float,
  accentColor: Color,
  isLocked: Boolean,
) {
  val gap = 12f + spreadPx
  val lineLen = if (isLocked) 22f else 17f
  val stroke = if (isLocked) 4f else 2.8f

  // Soft outer optic ring
  drawCircle(
    color = accentColor.copy(alpha = if (isLocked) 0.55f else 0.24f),
    radius = 38f + spreadPx * 0.8f,
    center = center,
    style = Stroke(width = 1.8f),
  )

  // 4 cardinal ticks
  drawLine(accentColor, center + Offset(-gap - lineLen, 0f), center + Offset(-gap, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
  drawLine(accentColor, center + Offset(gap, 0f), center + Offset(gap + lineLen, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
  drawLine(accentColor, center + Offset(0f, -gap - lineLen), center + Offset(0f, -gap), strokeWidth = stroke, cap = StrokeCap.Round)
  drawLine(accentColor, center + Offset(0f, gap), center + Offset(0f, gap + lineLen), strokeWidth = stroke, cap = StrokeCap.Round)

  // Precision center dot
  drawCircle(
    color = Color.White,
    radius = if (isLocked) 4.5f else 3.2f,
    center = center,
  )

  if (isLocked) {
    drawCircle(
      color = CrimsonLaser.copy(alpha = 0.85f),
      radius = 8.5f,
      center = center,
      style = Stroke(width = 2.2f),
    )
  }
}
