package com.myfeed.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.drawable.Icon
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Parcelable
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.view.ViewStub
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import com.myfeed.app.avatar.CameraKit
import com.myfeed.app.recording.OutputNaming
import com.myfeed.app.recording.RecordingEvent
import com.myfeed.app.recording.RecordingReducer
import com.myfeed.app.recording.RecordingState
import com.snap.camerakit.Session
import java.time.Clock

/**
 * Foreground service that screen-records with mic audio to an MP4, with a live avatar bubble
 * composited in by the OS.
 *
 * Pipeline: a [MediaProjection] (from the consent token) drives a [VirtualDisplay] into a
 * [MediaRecorder] surface (H.264 + AAC mic, 30fps, device resolution). A fixed 160px circular
 * `TYPE_APPLICATION_OVERLAY` bubble in the bottom-right hosts the Snap avatar (Camera Kit) — or
 * a plain front-camera preview when Snap creds are absent. Because MediaProjection captures the
 * app's own overlay window, the bubble lands in the recording already composited at the fixed
 * size/position; no separate avatar encode. Tapping the bubble stops recording.
 *
 * A [LifecycleService] so Camera Kit / CameraX have a [androidx.lifecycle.LifecycleOwner].
 * All entry points run on the main thread, so state and toasts are handled synchronously.
 */
class RecordingService : LifecycleService() {

    private var state: RecordingState = RecordingState.Idle
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var recorder: MediaRecorder? = null
    private var overlayView: View? = null
    private var avatarSession: Session? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() = stopRecording()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> stopRecording()
            else -> handleStart(intent)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        // Safety net: release everything if the service dies unexpectedly.
        releaseResources()
        super.onDestroy()
    }

    private fun handleStart(intent: Intent?) {
        // Only start from Idle (a no-op Start would otherwise re-init an active recording).
        if (state != RecordingState.Idle) return

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: return
        val data = intent.parcelable<Intent>(EXTRA_DATA) ?: return

        startForeground(
            NOTIF_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA,
        )

        // getMediaProjection / MediaRecorder.prepare / start can throw on a bad token,
        // an unsupported size, or a busy mic. Clean up and bail rather than crash.
        try {
            val manager = getSystemService(MediaProjectionManager::class.java)
            val proj = manager.getMediaProjection(resultCode, data)
            proj.registerCallback(projectionCallback, mainHandler)
            projection = proj
            startRecorder(proj)
            showBubble()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            releaseResources()
            Toast.makeText(this, "Couldn’t start recording", Toast.LENGTH_SHORT).show()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        state = RecordingReducer.reduce(state, RecordingEvent.Start)
    }

    private fun startRecorder(proj: MediaProjection) {
        val metrics = screenMetrics()
        val dir = getExternalFilesDir(null) ?: filesDir
        val file = OutputNaming.outputFile(dir, Clock.systemDefaultZone())

        val rec = MediaRecorder(this).apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setVideoSource(MediaRecorder.VideoSource.SURFACE)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setOutputFile(file.absolutePath)
            setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setVideoSize(metrics.width, metrics.height)
            setVideoFrameRate(30)
            setVideoEncodingBitRate(metrics.width * metrics.height * 5)
            prepare()
        }
        recorder = rec

        virtualDisplay = proj.createVirtualDisplay(
            "MyFeedCapture",
            metrics.width,
            metrics.height,
            metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            rec.surface,
            null,
            null,
        )
        rec.start()
    }

    /** Adds the fixed circular avatar bubble as a system overlay window. */
    private fun showBubble() {
        val bubble = FrameLayout(this).apply {
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }
            clipToOutline = true
            setOnClickListener { stopRecording() } // tap the bubble to stop
        }

        val content: View = if (CameraKit.isConfigured) {
            ViewStub(this).also { bubble.addView(it, matchParent()) }
        } else {
            PreviewView(this).also { bubble.addView(it, matchParent()) }
        }

        val params = WindowManager.LayoutParams(
            BUBBLE_SIZE_PX,
            BUBBLE_SIZE_PX,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            x = BUBBLE_MARGIN_PX
            y = BUBBLE_MARGIN_PX
        }
        getSystemService(WindowManager::class.java).addView(bubble, params)
        overlayView = bubble

        // Start the avatar (or plain front camera) only after the view is attached to the window.
        when (content) {
            is ViewStub -> avatarSession = CameraKit.startSession(this, this, content)
            is PreviewView -> bindPlainFrontCamera(content)
        }
    }

    private fun bindPlainFrontCamera(previewView: PreviewView) {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            provider.unbindAll()
            provider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, preview)
        }, ContextCompat.getMainExecutor(this))
    }

    private fun stopRecording() {
        // Only stop an active recording (ignores duplicate stop taps / callbacks).
        if (state != RecordingState.Recording) return
        state = RecordingReducer.reduce(state, RecordingEvent.Stop)

        releaseResources()
        Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()

        state = RecordingReducer.reduce(state, RecordingEvent.Finalized)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** Idempotent release of the bubble, avatar, recorder, virtual display, and projection. */
    private fun releaseResources() {
        avatarSession?.close()
        avatarSession = null
        overlayView?.let { getSystemService(WindowManager::class.java).removeView(it) }
        overlayView = null

        recorder?.let { rec ->
            // stop() throws if no frames were captured yet (e.g. instant stop) — tolerate it.
            try {
                rec.stop()
            } catch (_: RuntimeException) {
            }
            rec.reset()
            rec.release()
        }
        recorder = null
        virtualDisplay?.release()
        virtualDisplay = null
        projection?.unregisterCallback(projectionCallback)
        projection?.stop()
        projection = null
    }

    private fun matchParent() = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT,
    )

    private data class ScreenMetrics(val width: Int, val height: Int, val densityDpi: Int)

    private fun screenMetrics(): ScreenMetrics {
        val bounds = getSystemService(WindowManager::class.java).currentWindowMetrics.bounds
        return ScreenMetrics(bounds.width(), bounds.height(), resources.configuration.densityDpi)
    }

    private fun buildNotification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Recording", NotificationManager.IMPORTANCE_LOW),
        )
        val stopIntent = Intent(this, RecordingService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("MyFeed")
            .setContentText("Recording…")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_media_pause),
                    "Stop",
                    stopPending,
                ).build(),
            )
            .build()
    }

    private inline fun <reified T : Parcelable> Intent.parcelable(key: String): T? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(key, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(key)
        }

    companion object {
        private const val TAG = "RecordingService"
        const val ACTION_STOP = "com.myfeed.app.action.STOP"
        private const val EXTRA_RESULT_CODE = "result_code"
        private const val EXTRA_DATA = "data"
        private const val NOTIF_ID = 1
        private const val CHANNEL_ID = "recording"

        // Fixed bubble geometry, in pixels, per the v1 spec.
        private const val BUBBLE_SIZE_PX = 160
        private const val BUBBLE_MARGIN_PX = 24

        /** Build the intent that starts recording from a MediaProjection consent result. */
        fun startIntent(context: Context, resultCode: Int, data: Intent): Intent =
            Intent(context, RecordingService::class.java)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_DATA, data)
    }
}
