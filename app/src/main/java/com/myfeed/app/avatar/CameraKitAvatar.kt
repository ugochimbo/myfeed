package com.myfeed.app.avatar

import android.view.ViewStub
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.snap.camerakit.Session

/**
 * In-app Snap avatar preview: hosts a Camera Kit [Session] rendering the front-camera feed with
 * the hardcoded Lens. The session is closed when the composable leaves composition.
 */
@Composable
fun CameraKitAvatar(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sessionHolder = remember { arrayOfNulls<Session>(1) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val container = FrameLayout(ctx)
            val stub = ViewStub(ctx)
            container.addView(
                stub,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ),
            )
            sessionHolder[0] = CameraKit.startSession(ctx, lifecycleOwner, stub)
            container
        },
    )

    DisposableEffect(Unit) {
        onDispose { sessionHolder[0]?.close() }
    }
}
