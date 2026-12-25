package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ScreenRoute
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.SystemNotesSheet
import com.example.ui.theme.ArenaFireTheme
import com.example.viewmodel.ArenaViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      ArenaFireTheme {
        val viewModel: ArenaViewModel = viewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val context = LocalContext.current

        val cameraPermissionLauncher = rememberLauncherForActivityResult(
          contract = ActivityResultContracts.RequestPermission(),
        ) { granted ->
          viewModel.setCameraPermissionResult(granted)
        }

        // Sync initial runtime camera permission state
        LaunchedEffect(Unit) {
          val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
          ) == PackageManager.PERMISSION_GRANTED
          viewModel.setCameraPermissionResult(granted)
        }

        val openAppSettings = {
          val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          context.startActivity(intent)
        }

        when (uiState.route) {
          ScreenRoute.LOBBY -> {
            LobbyScreen(
              uiState = uiState,
              onSelectGameMode = viewModel::selectGameMode,
              onSelectTransportMode = viewModel::selectTransportMode,
              onSelectWeapon = viewModel::selectWeapon,
              onUpdatePlayerName = viewModel::updateLocalPlayerName,
              onUpdateRoomCode = viewModel::updateRoomCode,
              onRandomizeRoomCode = viewModel::randomizeRoomCode,
              onOpenSystemNotes = { viewModel.showSystemNotes(true) },
              onRequestCamera = {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
              },
              onDeploy = viewModel::deployToArena,
              modifier = Modifier.fillMaxSize(),
            )
          }

          ScreenRoute.ARENA, ScreenRoute.SCOREBOARD -> {
            ArenaScreen(
              uiState = uiState,
              onBackToLobby = viewModel::returnToLobby,
              onSelectWeapon = viewModel::selectWeapon,
              onFire = viewModel::fireTrigger,
              onReload = viewModel::reloadCurrentWeapon,
              onSimIncomingHit = { viewModel.simulateIncomingHit() },
              onInstantRespawn = viewModel::instantRespawnLocalPlayer,
              onDragAim = viewModel::applyDragAim,
              onToggleCameraMode = viewModel::toggleCameraMode,
              onRequestCameraPermission = {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
              },
              onOpenAppSettings = openAppSettings,
              onUseSimGrid = viewModel::useSimulatedGridFallback,
              onToggleAudio = viewModel::toggleAudio,
              onToggleScoreboard = viewModel::openScoreboard,
              onOpenSystemNotes = { viewModel.showSystemNotes(true) },
              onSwitchControlledPlayer = viewModel::switchControlledPlayer,
              onCameraHardwareResult = viewModel::setCameraHardwareAvailable,
              onRematch = viewModel::deployToArena,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }

        if (uiState.showSystemNotesSheet) {
          SystemNotesSheet(
            uiState = uiState,
            onDismiss = { viewModel.showSystemNotes(false) },
            onRequestCameraPermission = {
              cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onOpenAppSettings = openAppSettings,
            onToggleAudio = viewModel::toggleAudio,
            onToggleHaptics = viewModel::toggleHaptics,
            onToggleGyro = viewModel::toggleGyro,
            onRefreshLan = viewModel::refreshLanBridge,
          )
        }
      }
    }
  }
}
