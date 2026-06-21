package tech.kissolutions.ricardo.focusmode

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import tech.kissolutions.ricardo.focusmode.ui.FocusScreen
import tech.kissolutions.ricardo.focusmode.ui.FocusTheme
import tech.kissolutions.ricardo.focusmode.ui.FocusViewModel
import tech.kissolutions.ricardo.focusmode.ui.FocusViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as FocusModeApplication).container

        setContent {
            FocusTheme {
                var microphonePermissionGranted by remember {
                    mutableStateOf(
                        checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                            PackageManager.PERMISSION_GRANTED,
                    )
                }
                var microphonePermissionRequested by remember { mutableStateOf(false) }
                val viewModel: FocusViewModel = viewModel(
                    factory = FocusViewModelFactory(
                        repository = container.repository,
                        microphoneMonitor = container.microphoneMonitor,
                        movementMonitor = container.movementMonitor,
                        notificationDispatcher = container.notificationDispatcher,
                    ),
                )

                val startSessionPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                    onResult = { permissions ->
                        microphonePermissionGranted =
                            permissions[Manifest.permission.RECORD_AUDIO] == true
                        viewModel.startSession()
                    },
                )
                val microphonePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                    onResult = {
                        microphonePermissionRequested = true
                        microphonePermissionGranted = it
                        if (it) viewModel.onMicrophonePermissionGranted()
                    },
                )

                val requestStartSession = {
                    val hasMicrophonePermission =
                        checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                            PackageManager.PERMISSION_GRANTED
                    microphonePermissionGranted = hasMicrophonePermission
                    val permissions = buildList {
                        if (!hasMicrophonePermission) {
                            microphonePermissionRequested = true
                            add(Manifest.permission.RECORD_AUDIO)
                        }
                        if (
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    if (permissions.isEmpty()) {
                        viewModel.startSession()
                    } else {
                        startSessionPermissionLauncher.launch(permissions.toTypedArray())
                    }
                }
                FocusScreen(
                    viewModel = viewModel,
                    microphonePermissionGranted = microphonePermissionGranted,
                    showMicrophonePermissionNotice =
                        microphonePermissionRequested && !microphonePermissionGranted,
                    onStartSession = requestStartSession,
                    onRequestMicrophonePermission = {
                        microphonePermissionRequested = true
                        microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                )
            }
        }
    }
}
