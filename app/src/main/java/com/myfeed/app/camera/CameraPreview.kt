package com.myfeed.app.camera

import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Plain live front-camera preview (no Lens). Used as the backdrop when Snap creds are absent.
 * Binds CameraX's [CameraSelector.DEFAULT_FRONT_CAMERA] via [ProcessCameraProvider.bindToLifecycle],
 * so the camera starts/stops with the host lifecycle (no leaked handle). Assumes CAMERA is
 * already granted — permission is owned by [CameraBackdrop].
 */
@Composable
fun FrontCameraPreview(modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val providerFuture = ProcessCameraProvider.getInstance(ctx)
            providerFuture.addListener({
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    preview,
                )
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
    )
}
