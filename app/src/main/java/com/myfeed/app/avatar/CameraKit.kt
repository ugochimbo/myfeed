package com.myfeed.app.avatar

import android.content.Context
import android.view.ViewStub
import androidx.lifecycle.LifecycleOwner
import com.myfeed.app.BuildConfig
import com.snap.camerakit.Session
import com.snap.camerakit.lenses.LensesComponent
import com.snap.camerakit.lenses.apply
import com.snap.camerakit.lenses.observe
import com.snap.camerakit.lenses.whenHasFirst
import com.snap.camerakit.support.camerax.CameraXImageProcessorSource

/**
 * Snap Camera Kit wiring. Renders the front-camera feed with a single hardcoded Lens applied,
 * lip-syncing to the live microphone. The Lens is identified by [BuildConfig.SNAP_LENS_ID] +
 * [BuildConfig.SNAP_LENS_GROUP_ID]; the API token is supplied via the manifest meta-data
 * placeholder (see AndroidManifest + build.gradle).
 */
object CameraKit {

    /** True only when all three Snap credentials are present; otherwise the avatar is skipped. */
    val isConfigured: Boolean
        get() = BuildConfig.SNAP_API_TOKEN.isNotEmpty() &&
            BuildConfig.SNAP_LENS_ID.isNotEmpty() &&
            BuildConfig.SNAP_LENS_GROUP_ID.isNotEmpty()

    /**
     * Starts a Camera Kit [Session] that renders the front-camera avatar into [viewStub] with
     * the hardcoded Lens applied. The caller owns the returned session and MUST close() it.
     */
    fun startSession(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        viewStub: ViewStub,
    ): Session {
        val imageProcessorSource = CameraXImageProcessorSource(
            context = context,
            lifecycleOwner = lifecycleOwner,
        )
        val session = Session(context = context) {
            imageProcessorSource(imageProcessorSource)
            attachTo(viewStub)
        }
        imageProcessorSource.startPreview(true) // front-facing camera for the avatar
        session.lenses.repository.observe(
            LensesComponent.Repository.QueryCriteria.ById(
                BuildConfig.SNAP_LENS_ID,
                BuildConfig.SNAP_LENS_GROUP_ID,
            ),
        ) { result ->
            result.whenHasFirst { lens -> session.lenses.processor.apply(lens) }
        }
        return session
    }
}
