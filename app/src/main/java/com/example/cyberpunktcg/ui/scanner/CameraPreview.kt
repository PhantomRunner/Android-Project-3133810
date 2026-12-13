package com.example.cyberpunktcg.ui.scanner

import android.util.Log
import android.view.Surface
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.sensors.LightSensorState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Show one error when there is no rear camera and another when it cannot be used.
internal enum class CameraPreviewError { NO_REAR_CAMERA, UNAVAILABLE }

// Show the CameraX preview in Compose and send the photo result to the ViewModel.
@Composable
internal fun CameraPreview(
    viewModel: ScannerViewModel,
    light: StateFlow<LightSensorState>,
    onError: (CameraPreviewError) -> Unit,
    onFindManually: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewBackground = MaterialTheme.colorScheme.surfaceContainerLow
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // Use the latest error handler without setting up CameraX again.
    val reportError by rememberUpdatedState(onError)
    val state = viewModel.uiState
    val lightState by light.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    val scope = rememberCoroutineScope()
    val previewDescription = stringResource(R.string.camera_preview)
    // Keep the same PreviewView when Compose redraws. AndroidView lets us show it here.
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
            contentDescription = previewDescription
        }
    }
    val imageCapture = remember(previewView) {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    }
    var isStreaming by remember(previewView) { mutableStateOf(false) }
    var isBound by remember(previewView) { mutableStateOf(false) }

    // Set up CameraX once for this view and lifecycle.
    // onDispose removes the listeners and stops the preview and capture.
    DisposableEffect(previewView, lifecycleOwner, viewModel) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val preview = Preview.Builder().build()
        var provider: ProcessCameraProvider? = null
        var cameraInfo: CameraInfo? = null
        var disposed = false
        val streamObserver = Observer<PreviewView.StreamState> { state ->
            isStreaming = state == PreviewView.StreamState.STREAMING
        }
        val errorObserver = Observer<CameraState> { state ->
            if (!disposed && state.error != null) {
                viewModel.cancelPendingCapture()
                reportError(CameraPreviewError.UNAVAILABLE)
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.cancelPendingCapture()
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        previewView.previewStreamState.observe(lifecycleOwner, streamObserver)
        providerFuture.addListener({

            // CameraX may finish opening after the user leaves. Check that the view is still
            // here before binding.
            if (!disposed) {
                try {
                    val cameraProvider = providerFuture.get()
                    provider = cameraProvider
                    val selector = CameraSelector.DEFAULT_BACK_CAMERA
                    if (cameraProvider.hasCamera(selector)) {
                        preview.setSurfaceProvider(previewView.surfaceProvider)
                        // Use the Activity's lifecycle so CameraX starts and stops the preview
                        // and capture.
                        val camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                        isBound = true
                        cameraInfo = camera.cameraInfo
                        camera.cameraInfo.cameraState.observe(lifecycleOwner, errorObserver)
                    } else {
                        reportError(CameraPreviewError.NO_REAR_CAMERA)
                    }
                } catch (error: Exception) {
                    Log.w("CameraPreview", "Unable to open the rear camera", error)
                    reportError(CameraPreviewError.UNAVAILABLE)
                }
            }
        }, ContextCompat.getMainExecutor(context))
        // Opening the photo or catalog removes the preview. Unbind preview and capture and
        // remove the listeners.
        onDispose {
            disposed = true
            isBound = false
            viewModel.cancelPendingCapture()
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            previewView.previewStreamState.removeObserver(streamObserver)
            cameraInfo?.cameraState?.removeObserver(errorObserver)
            provider?.unbind(preview, imageCapture)
        }
    }

    Column(modifier = modifier) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth()
                .padding(start = 20.dp, top = 8.dp, end = 20.dp)
                .clip(MaterialTheme.shapes.large)
                .background(previewBackground),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
                update = { it.setBackgroundColor(previewBackground.toArgb()) },
            )
            // Wait for the camera feed before showing the guide or turning on the capture
            // button.
            if (isStreaming) {
                CardScanGuide(Modifier.fillMaxSize())
            } else {
                CircularProgressIndicator()
            }
        }
        ScannerActions(
            primaryLabel = stringResource(if (state.isCapturing) R.string.camera_taking_photo else R.string.camera_take_photo),
            onFindManually = onFindManually,
            enabled = isBound && isStreaming && !state.isPreparing && !state.isCapturing,
            inProgress = state.isCapturing,
            status = {
                Column(
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (state.hasCaptureError) {
                        Text(
                            stringResource(R.string.camera_capture_failed),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    // Warn when it is dark, but still let the user take the photo.
                    if (lightState.isLowLight || isStreaming && !state.hasCaptureError) {
                        Text(
                            stringResource(if (lightState.isLowLight) R.string.camera_low_light else R.string.camera_align_card),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            onPrimaryAction = {
                scope.launch {
                    val request = viewModel.beginCapture() ?: return@launch
                    // The camera can stop while the ViewModel makes a file for the photo.
                    if (!isBound || !isStreaming ||
                        !lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                    ) {
                        viewModel.cancelPendingCapture()
                        return@launch
                    }
                    // Read the display rotation before taking the photo. The phone may have
                    // turned since opening the camera.
                    imageCapture.targetRotation = previewView.display?.rotation ?: Surface.ROTATION_0
                    try {
                        imageCapture.takePicture(
                            ImageCapture.OutputFileOptions.Builder(request.file).build(),
                            ContextCompat.getMainExecutor(context),
                            // Send the same request back on success or error so the ViewModel
                            // knows which file it belongs to.
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                    viewModel.photoCaptured(request)
                                }
                                override fun onError(error: ImageCaptureException) {
                                    Log.w("CameraPreview", "Unable to capture photograph", error)
                                    viewModel.captureFailed(request)
                                }
                            },
                        )
                    } catch (error: Exception) {
                        Log.w("CameraPreview", "Unable to start image capture", error)
                        viewModel.captureFailed(request)
                    }
                }
            },
        )
    }
}

// The guide helps line up the card. The photo still uses the whole frame.
@Composable
private fun CardScanGuide(modifier: Modifier) {
    Canvas(modifier) {
        val ratio = 0.716f
        val width = minOf(size.width * 0.76f, size.height * 0.8f * ratio)
        val height = width / ratio
        val left = (size.width - width) / 2
        val right = left + width
        val top = (size.height - height) / 2
        val bottom = top + height
        val corner = minOf(20.dp.toPx(), width / 4)
        val brackets = Path().apply {
            moveTo(left, top + corner)
            lineTo(left, top)
            lineTo(left + corner, top)
            moveTo(right - corner, top)
            lineTo(right, top)
            lineTo(right, top + corner)
            moveTo(right, bottom - corner)
            lineTo(right, bottom)
            lineTo(right - corner, bottom)
            moveTo(left + corner, bottom)
            lineTo(left, bottom)
            lineTo(left, bottom - corner)
        }
        drawPath(brackets, Color.Black.copy(alpha = 0.7f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(brackets, Color.White, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
