package com.carbsnap.app

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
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
    val language = vm.appLanguage.resolve()
    CompositionLocalProvider(
        LocalStrings provides stringsFor(language),
        LocalLanguage provides language
    ) {
        CarbSnapContent(vm)
    }
}

@Composable
private fun CarbSnapContent(vm: MainViewModel) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()
    val state = vm.state

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showCamera by rememberSaveable { mutableStateOf(false) }
    var appendPhoto by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(showCamera, darkTheme) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = if (showCamera) false else !darkTheme
            isAppearanceLightNavigationBars = if (showCamera) false else !darkTheme
        }
    }

    LaunchedEffect(Unit) {
        if (!vm.hasApiKey()) showSettings = true
        val directory = File(context.cacheDir, "photos")
        directory.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(20)
            ?.forEach { it.delete() }
        vm.translateHistoryIfNeeded()
    }

    val requestCamera = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showCamera = true
        } else {
            appendPhoto = false
            Toast.makeText(context, strings.cameraPermissionDenied, Toast.LENGTH_LONG).show()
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
            showCamera = true
        } else {
            requestCamera.launch(Manifest.permission.CAMERA)
        }
    }

    BackHandler(
        enabled = showCamera || showSettings || state.loading ||
            state.result != null || state.error != null
    ) {
        when {
            showCamera -> {
                showCamera = false
                appendPhoto = false
            }
            showSettings -> showSettings = false
            state.loading -> vm.cancel()
            state.error != null -> vm.reset()
            state.result != null -> vm.reset()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AuroraBackground(Modifier.fillMaxSize())

        when {
            showCamera -> CameraScreen(
                onClose = {
                    showCamera = false
                    appendPhoto = false
                },
                onCaptured = { uri ->
                    val append = appendPhoto
                    appendPhoto = false
                    showCamera = false
                    vm.analyze(uri, append = append)
                }
            )

            showSettings -> SettingsScreen(
                initialKey = vm.apiKey,
                language = vm.appLanguage,
                onLanguageChange = { vm.setLanguage(it) },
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
                onHome = { vm.reset() },
                onRepeat = { vm.repeatHistory() },
                onUpdateItem = { index, name, grams -> vm.updateItem(index, name, grams) },
                onDeleteItem = { index -> vm.deleteItem(index) },
                onAddItem = { name, grams, per100 -> vm.addItem(name, grams, per100) }
            )

            else -> HomeScreen(
                onCamera = { openCamera() },
                onSubmitText = { text -> vm.analyzeText(text) },
                onSettings = { showSettings = true },
                history = vm.history,
                onHistoryClick = { vm.openHistory(it) },
                onClearHistory = { vm.clearHistory() },
                onDeleteHistory = { id -> vm.deleteHistory(id) },
                onRepeatHistory = { entry -> vm.repeatHistory(entry) },
                historyTranslating = vm.historyTranslating,
                historyTranslationFailed = vm.historyTranslationFailed,
                onRetryHistoryTranslation = {
                    if (vm.hasApiKey()) {
                        vm.translateHistoryIfNeeded()
                    } else {
                        showSettings = true
                    }
                }
            )
        }
    }
}
