package com.carbsnap.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            CarbSnapTheme {
                CarbSnapApp()
            }
        }
    }
}

@Composable
private fun CarbSnapApp(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val state = vm.state

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showCamera by rememberSaveable { mutableStateOf(false) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var appendPhoto by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!vm.hasApiKey()) showSettings = true
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDenied = false
            showCamera = true
        } else {
            permissionDenied = true
        }
    }

    fun openCamera(append: Boolean = false) {
        if (!vm.hasApiKey()) {
            showSettings = true
            return
        }
        appendPhoto = append
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            permissionDenied = false
            showCamera = true
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun openAppSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        )
    }

    BackHandler(
        enabled = showSettings || showCamera || permissionDenied ||
            state.loading || state.result != null || state.error != null
    ) {
        when {
            showSettings -> showSettings = false
            showCamera -> showCamera = false
            permissionDenied -> permissionDenied = false
            state.loading -> vm.cancel()
            state.error != null -> vm.reset()
            state.result != null -> vm.reset()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AuroraBackground(Modifier.fillMaxSize())

        when {
            showSettings -> SettingsScreen(
                initialKey = vm.apiKey,
                onSave = { key ->
                    vm.saveApiKey(key)
                    showSettings = false
                },
                onClose = { showSettings = false }
            )

            showCamera -> CameraScreen(
                appendMode = appendPhoto,
                onClose = { showCamera = false },
                onCaptured = { uri ->
                    showCamera = false
                    vm.analyze(uri, append = appendPhoto)
                    appendPhoto = false
                }
            )

            permissionDenied -> PermissionScreen(
                onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = { openAppSettings() },
                onClose = { permissionDenied = false }
            )

            state.loading -> LoadingScreen(
                uri = state.lastPhotoUri,
                text = state.lastText,
                photoCount = state.photoCount,
                onCancel = { vm.cancel() }
            )

            state.error != null -> ErrorScreen(
                message = state.error,
                canRetry = state.lastPhotoUri != null || state.lastText != null,
                onRetry = { vm.retry() },
                onSettings = { showSettings = true },
                onHome = { vm.reset() }
            )

            state.result != null -> ResultScreen(
                result = state.result,
                photoCount = state.photoCount,
                historyView = state.historyView,
                onAddText = { text -> vm.analyzeText(text, append = true) },
                onAnother = { openCamera(append = true) },
                onHome = { vm.reset() }
            )

            else -> HomeScreen(
                onCamera = { openCamera() },
                onSubmitText = { text -> vm.analyzeText(text) },
                onSettings = { showSettings = true },
                history = vm.history,
                onHistoryClick = { vm.openHistory(it) },
                onClearHistory = { vm.clearHistory() }
            )
        }
    }
}
