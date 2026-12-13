package com.example.cyberpunktcg.ui.scanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.sensors.LightSensorState
import kotlinx.coroutines.flow.StateFlow

// Show the camera only with permission, no camera error and no photo to review.
@Composable
internal fun ScannerScreen(
    viewModel: ScannerViewModel,
    light: StateFlow<LightSensorState>,
    onFindManually: () -> Unit,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun hasCameraPermission(): Boolean = ContextCompat.checkSelfPermission(
        context, Manifest.permission.CAMERA,
    ) == PackageManager.PERMISSION_GRANTED

    var permissionGranted by remember { mutableStateOf(hasCameraPermission()) }
    var initialRequestMade by rememberSaveable { mutableStateOf(false) }
    var needsSettings by rememberSaveable { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<CameraPreviewError?>(null) }
    val state = viewModel.uiState
    LaunchedEffect(viewModel) { viewModel.prepare() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionGranted = granted
        // After a denial, offer Settings if Android does not ask us to explain the request.
        needsSettings = !granted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
        cameraError = null
    }

    // Ask once when Scanner opens. Remember that we asked if the phone rotates.
    LaunchedEffect(Unit) {
        if (!initialRequestMade) {
            initialRequestMade = true
            if (!permissionGranted) permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
    // Check permission again on return from Settings. Remove the listener when this screen
    // closes.
    DisposableEffect(lifecycleOwner, context) {

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = hasCameraPermission()
                if (granted && !permissionGranted) cameraError = null
                if (granted) needsSettings = false
                permissionGranted = granted
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when {
        // A saved photo can still be shown even if the app no longer has camera permission.
        state.photoFile != null -> PhotoReview(
            photo = state.photoFile,
            ocr = state.ocr,
            matchState = state.matchState,
            onRetake = viewModel::reset,
            onRetry = viewModel::retryRecognition,
            onRetryMatching = viewModel::retryMatching,
            onSelectCard = viewModel::selectSuggestedCard,
            onFindManually = onFindManually,
        )
        !permissionGranted -> {
            ScannerMessage(
                messageResId = R.string.camera_permission_message,
                actionResId = if (needsSettings) R.string.camera_open_settings else R.string.camera_grant_access,
                onFindManually = onFindManually,
                onAction = {
                    if (needsSettings) {
                        context.startActivity(Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ))
                    } else {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
            )
        }
        cameraError != null -> ScannerMessage(
            messageResId = if (cameraError == CameraPreviewError.NO_REAR_CAMERA) {
                R.string.camera_no_rear_camera
            } else R.string.camera_unavailable,
            actionResId = R.string.camera_retry,
            onAction = { cameraError = null },
            onFindManually = onFindManually,
        )
        else -> CameraPreview(
            viewModel = viewModel,
            light = light,
            onError = { cameraError = it },
            onFindManually = onFindManually,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

// Keep manual search available if camera access is blocked or the camera fails.
@Composable
private fun ScannerMessage(
    @StringRes messageResId: Int,
    @StringRes actionResId: Int,
    onAction: () -> Unit,
    onFindManually: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
                    .padding(20.dp).widthIn(max = 320.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_scanner),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    stringResource(messageResId),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        ScannerActions(stringResource(actionResId), onAction, onFindManually)
    }
}
