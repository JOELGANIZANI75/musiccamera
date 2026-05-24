package com.example.musiccamera.ui.pages

import android.util.Log
import android.util.Range
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier.fillMaxSize(),
    lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    flashEnabled: Boolean = false,
    videoQuality: Quality = Quality.FHD,
    cameraSwitchTrigger: Long = 0,
    onCameraReady: (VideoRecorder) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var cameraControlRef by remember { mutableStateOf<CameraControl?>(null) }

    // Apply flash changes
    LaunchedEffect(flashEnabled, cameraControlRef) {
        cameraControlRef?.let { control ->
            try {
                control.enableTorch(flashEnabled)
                Log.d("CameraPreview", "Flash enabled: $flashEnabled")
            } catch (e: Exception) {
                Log.e("CameraPreview", "Failed to toggle flash", e)
            }
        }
    }

    // Key includes cameraSwitchTrigger to force rebind on camera switch or quality change
    key(lensFacing, videoQuality, cameraSwitchTrigger) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                }

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        cameraProvider.unbindAll()

                        val cameraSelector = CameraSelector.Builder()
                            .requireLensFacing(lensFacing)
                            .build()

                        @Suppress("DEPRECATION")
                        val preview = Preview.Builder()
                            .setTargetAspectRatio(AspectRatio.RATIO_16_9)
                            .build()
                            .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                        // HIGH QUALITY VIDEO SETTINGS - Native quality
                        val qualitySelector = QualitySelector.fromOrderedList(
                            listOf(videoQuality),
                            FallbackStrategy.lowerQualityOrHigherThan(videoQuality)
                        )

                        // Reduced bitrate for smaller file sizes (8 Mbps instead of 20 Mbps)
                        val recorder = Recorder.Builder()
                            .setQualitySelector(qualitySelector)
                            .setTargetVideoEncodingBitRate(8_000_000)
                            .build()

                        val videoCapture = VideoCapture.Builder(recorder)
                            .setTargetFrameRate(Range(30, 30))
                            .build()

                        @Suppress("DEPRECATION")
                        val imageCapture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .setTargetAspectRatio(AspectRatio.RATIO_16_9)
                            .build()

                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner as LifecycleOwner,
                            cameraSelector,
                            preview,
                            videoCapture,
                            imageCapture
                        )

                        cameraControlRef = camera.cameraControl

                        // Apply initial flash state
                        if (flashEnabled) {
                            camera.cameraControl.enableTorch(true)
                        }

                        Log.d("CameraPreview", "Camera initialized with native quality for lens: $lensFacing")

                        // Provide the VideoRecorder instance to the caller
                        val videoRecorder = VideoRecorder(ctx, videoCapture)
                        onCameraReady(videoRecorder)

                    } catch (e: Exception) {
                        Log.e("CameraPreview", "Camera binding failed", e)
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            }
        )
    }
}