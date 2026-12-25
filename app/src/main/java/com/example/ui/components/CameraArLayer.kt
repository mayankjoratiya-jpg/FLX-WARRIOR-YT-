package com.example.ui.components

import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.CyanPulse

@Composable
fun CameraArLayer(
  useLiveCamera: Boolean,
  cameraPermissionGranted: Boolean,
  cameraHardwareAvailable: Boolean,
  aimOffsetX: Float,
  aimOffsetY: Float,
  onCameraHardwareResult: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val showCamera = useLiveCamera && cameraPermissionGranted && cameraHardwareAvailable && !LocalInspectionMode.current

  Box(modifier = modifier.fillMaxSize().background(ArenaObsidian)) {
    if (showCamera) {
      LiveCameraPreview(
        onHardwareResult = onCameraHardwareResult,
        modifier = Modifier.fillMaxSize(),
      )
      // Subtle tactical vignette over live camera for HUD legibility
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0f to Color(0x88060A10),
              0.22f to Color.Transparent,
              0.72f to Color.Transparent,
              1f to Color(0xCC060A10),
            )
          )
      )
    } else {
      SimulatedArRoomGrid(
        aimOffsetX = aimOffsetX,
        aimOffsetY = aimOffsetY,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
private fun LiveCameraPreview(
  onHardwareResult: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val previewView = remember {
    PreviewView(context).apply {
      scaleType = PreviewView.ScaleType.FILL_CENTER
      implementationMode = PreviewView.ImplementationMode.COMPATIBLE
    }
  }

  DisposableEffect(lifecycleOwner) {
    val providerFuture = ProcessCameraProvider.getInstance(context)
    val executor = ContextCompat.getMainExecutor(context)
    providerFuture.addListener(
      {
        try {
          val cameraProvider = providerFuture.get()
          val hasBackCamera = cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
          if (!hasBackCamera) {
            onHardwareResult(false)
            return@addListener
          }
          val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
          }
          cameraProvider.unbindAll()
          cameraProvider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            preview,
          )
          onHardwareResult(true)
        } catch (_: Throwable) {
          onHardwareResult(false)
        }
      },
      executor,
    )

    onDispose {
      try {
        providerFuture.get().unbindAll()
      } catch (_: Throwable) {
      }
    }
  }

  AndroidView(
    factory = { previewView },
    modifier = modifier,
  )
}

@Composable
fun SimulatedArRoomGrid(
  aimOffsetX: Float,
  aimOffsetY: Float,
  modifier: Modifier = Modifier,
) {
  val infinite = rememberInfiniteTransition(label = "ar_grid_anim")
  val scanProgress by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 3600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "scan_line",
  )

  val previewPainter = if (LocalInspectionMode.current) {
    painterResource(R.drawable.img_ar_grid_bg_1798197110442)
  } else {
    null
  }

  Box(modifier = modifier.fillMaxSize().background(ArenaObsidian)) {
    AsyncImage(
      model = R.drawable.img_ar_grid_bg_1798197110442,
      contentDescription = stringResource(R.string.cd_ar_grid_bg),
      placeholder = previewPainter,
      error = previewPainter,
      contentScale = ContentScale.Crop,
      alpha = 0.72f,
      modifier = Modifier.fillMaxSize(),
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val horizonX = w * (0.5f - aimOffsetX * 0.25f)
      val horizonY = h * (0.44f - aimOffsetY * 0.20f)

      // Atmospheric dark gradient overlay
      drawRect(
        brush = Brush.verticalGradient(
          0f to Color(0xCC060A10),
          0.45f to Color(0x22060A10),
          1f to Color(0xDD060A10),
        )
      )

      // Tactical perspective radial lines (floor + ceiling)
      val lineCount = 12
      for (i in 0..lineCount) {
        val ratio = i.toFloat() / lineCount
        val targetX = w * (-0.3f + ratio * 1.6f)
        drawLine(
          color = CyanPulse.copy(alpha = 0.16f),
          start = Offset(horizonX, horizonY),
          end = Offset(targetX, h),
          strokeWidth = 1.5f,
        )
        drawLine(
          color = CyanPulse.copy(alpha = 0.08f),
          start = Offset(horizonX, horizonY),
          end = Offset(targetX, 0f),
          strokeWidth = 1f,
        )
      }

      // Exponential depth floor grid bars
      val rowCount = 8
      for (r in 1..rowCount) {
        val t = r.toFloat() / rowCount
        val depth = t * t
        val y = horizonY + (h - horizonY) * depth
        drawLine(
          color = CyanPulse.copy(alpha = 0.08f + depth * 0.2f),
          start = Offset(0f, y),
          end = Offset(w, y),
          strokeWidth = 1.2f + depth,
        )
      }

      // Spatial horizon tracking line
      drawLine(
        color = CyanPulse.copy(alpha = 0.26f),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = 1.6f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f),
      )

      // Animated AR radar sweep line
      val scanY = h * scanProgress
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(Color.Transparent, CyanPulse.copy(alpha = 0.14f), Color.Transparent),
          startY = scanY - 56f,
          endY = scanY + 12f,
        ),
        topLeft = Offset(0f, scanY - 56f),
        size = androidx.compose.ui.geometry.Size(w, 68f),
      )

      // Subtle spatial cube outline near center depth
      val boxW = w * 0.36f
      val boxH = h * 0.24f
      drawRect(
        color = CyanPulse.copy(alpha = 0.10f),
        topLeft = Offset(horizonX - boxW / 2f, horizonY - boxH * 0.55f),
        size = androidx.compose.ui.geometry.Size(boxW, boxH),
        style = Stroke(width = 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f))),
      )
    }
  }
}
