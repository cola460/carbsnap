package com.carbsnap.app

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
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
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File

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
    var appendPhoto by rememberSaveable { mutableStateOf(false) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!vm.hasApiKey()) showSettings = true
        val directory = File(context.cacheDir, "photos")
        directory.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(20)
            ?.forEach { it.delete() }
    }

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri?.let(Uri::parse)
        val append = appendPhoto
        pendingCameraUri = null
        appendPhoto = false
        if (success && uri != null) {
            vm.analyze(uri, append = append)
        }
    }

    fun openCamera(append: Boolean = false) {
        if (!vm.hasApiKey()) {
            showSettings = true
            return
        }
        appendPhoto = append
        val directory = File(context.cacheDir, "photos").apply { mkdirs() }
        val file = File(directory, "capture_${System.currentTimeMillis()}.jpg").apply {
            createNewFile()
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        pendingCameraUri = uri.toString()
        runCatching { takePicture.launch(uri) }
            .onFailure {
                pendingCameraUri = null
                appendPhoto = false
                Toast.makeText(context, "Камера недоступна", Toast.LENGTH_LONG).show()
            }
    }

    BackHandler(
        enabled = showSettings || state.loading || state.result != null || state.error != null
    ) {
        when {
            showSettings -> showSettings = false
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
