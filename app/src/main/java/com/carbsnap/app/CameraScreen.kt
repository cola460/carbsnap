package com.carbsnap.app

import android.content.Context
import android.net.Uri
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File

@Composable
fun CameraScreen(
    onClose: () -> Unit,
    onCaptured: (Uri) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val strings = LocalStrings.current
    val prefs = remember(context) {
        context.getSharedPreferences("carbsnap_ui", Context.MODE_PRIVATE)
    }
    var showTip by remember {
        mutableStateOf(!prefs.getBoolean("camera_tip_seen", false))
    }

    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            imageCaptureFlashMode = ImageCapture.FLASH_MODE_AUTO
        }
    }

    var cameraError by remember { mutableStateOf<CameraError?>(null) }
    var capturing by remember { mutableStateOf(false) }
    var disposed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(attempt) {
        cameraError = null
        try {
            runCatching { controller.unbind() }
            controller.bindToLifecycle(lifecycleOwner)
        } catch (e: Exception) {
            cameraError = CameraError.UNAVAILABLE
        }
    }

    LaunchedEffect(Unit) {
        val directory = File(context.cacheDir, "photos")
        directory.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(20)
            ?.forEach { it.delete() }
    }

    DisposableEffect(Unit) {
        onDispose {
            disposed = true
            runCatching { controller.unbind() }
        }
    }

    fun capture() {
        if (disposed || capturing || cameraError != null) return
        capturing = true
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)

        val directory = File(context.cacheDir, "photos").apply { mkdirs() }
        val file = File(directory, "capture_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()

        try {
            controller.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(
                        outputFileResults: ImageCapture.OutputFileResults
                    ) {
                        if (disposed) return
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                        capturing = false
                        onCaptured(uri)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        if (disposed) return
                        capturing = false
                        cameraError = CameraError.CAPTURE
                    }
                }
            )
        } catch (e: Exception) {
            capturing = false
            cameraError = CameraError.CAPTURE
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (cameraError == null) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        this.controller = controller
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.weight(1f))
                Text(
                    text = when (cameraError) {
                        CameraError.CAPTURE -> strings.captureFailed
                        else -> strings.cameraUnavailable
                    },
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.size(16.dp))
                Button(
                    onClick = {
                        cameraError = null
                        attempt++
                    }
                ) {
                    Text(strings.retry)
                }
                Spacer(Modifier.weight(1f))
            }
        }

        if (showTip && cameraError == null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 126.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.76f)
            ) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)) {
                    Text(
                        text = strings.cameraTipTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(
                        text = strings.cameraTipText,
                        color = Color.White.copy(alpha = 0.84f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(
                        onClick = {
                            prefs.edit().putBoolean("camera_tip_seen", true).apply()
                            showTip = false
                        },
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                    ) {
                        Text(strings.gotIt, color = Color.White)
                    }
                }
            }
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .statusBarsPadding()
                .padding(12.dp)
                .size(44.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = strings.close,
                tint = Color.White
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .size(84.dp)
                .background(Color.White.copy(alpha = 0.25f), CircleShape)
                .padding(7.dp)
                .background(Color.White, CircleShape)
                .semantics {
                    role = Role.Button
                    contentDescription = strings.takePhoto
                }
                .clickable(enabled = !capturing && cameraError == null) {
                    capture()
                }
        )
    }
}

private enum class CameraError {
    UNAVAILABLE,
    CAPTURE
}
