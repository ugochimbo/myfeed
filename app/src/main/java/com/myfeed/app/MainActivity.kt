package com.myfeed.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.myfeed.app.camera.CameraBackdrop
import com.myfeed.app.permissions.PermissionAction
import com.myfeed.app.permissions.PermissionGrants
import com.myfeed.app.permissions.PermissionState

class MainActivity : ComponentActivity() {

    private val requestRuntimePermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            if (results.values.all { it }) {
                // Runtime permissions just granted — continue the flow (overlay / proceed).
                onRecordTapped()
            } else {
                toast("Permissions are required to record")
            }
        }

    private val mediaProjectionManager by lazy {
        getSystemService(MediaProjectionManager::class.java)
    }

    private val requestScreenCapture =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            if (result.resultCode == RESULT_OK && data != null) {
                startForegroundService(RecordingService.startIntent(this, result.resultCode, data))
                moveTaskToBack(true) // minimize so the recording captures what's behind us
            } else {
                toast("Screen capture was not allowed")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                RecordScreen(onRecord = ::onRecordTapped)
            }
        }
    }

    private fun onRecordTapped() {
        when (val action = PermissionState.nextAction(currentGrants())) {
            is PermissionAction.RequestRuntime ->
                requestRuntimePermissions.launch(action.permissions.toTypedArray())

            PermissionAction.LaunchOverlaySettings -> {
                // No auto-resume: the user re-taps record after granting in settings.
                toast("Allow drawing over other apps, then tap Record again")
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName"),
                    ),
                )
            }

            PermissionAction.Proceed ->
                requestScreenCapture.launch(mediaProjectionManager.createScreenCaptureIntent())
        }
    }

    private fun currentGrants() = PermissionGrants(
        cameraGranted = isGranted(Manifest.permission.CAMERA),
        recordAudioGranted = isGranted(Manifest.permission.RECORD_AUDIO),
        postNotificationsGranted = isGranted(Manifest.permission.POST_NOTIFICATIONS),
        canDrawOverlays = Settings.canDrawOverlays(this),
        sdkInt = Build.VERSION.SDK_INT,
    )

    private fun isGranted(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

@Composable
private fun RecordScreen(onRecord: () -> Unit) {
    Surface {
        Box(Modifier.fillMaxSize()) {
            // Live avatar (or plain front camera when Snap creds are absent) as the backdrop.
            CameraBackdrop(Modifier.fillMaxSize())
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(text = "MyFeed", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(32.dp))
                Button(onClick = onRecord) {
                    Text("Record")
                }
            }
        }
    }
}
