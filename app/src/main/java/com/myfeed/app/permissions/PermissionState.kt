package com.myfeed.app.permissions

/**
 * The grant states needed to decide the next permission step. Pure data — no Android
 * dependencies — so the decision logic is unit-testable on the JVM, including the
 * API-33 [POST_NOTIFICATIONS] branch, without an emulator.
 */
data class PermissionGrants(
    val cameraGranted: Boolean,
    val recordAudioGranted: Boolean,
    val postNotificationsGranted: Boolean,
    val canDrawOverlays: Boolean,
    val sdkInt: Int,
)

/** The next action the caller should take to advance the permission flow. */
sealed interface PermissionAction {
    /** Runtime permissions still need granting. [permissions] are the strings to request. */
    data class RequestRuntime(val permissions: List<String>) : PermissionAction

    /** All runtime permissions are granted but the overlay one is not; open system settings. */
    data object LaunchOverlaySettings : PermissionAction

    /** Everything required is granted; the caller may proceed. */
    data object Proceed : PermissionAction
}

/**
 * Pure decision function for the record-button permission flow:
 * request missing runtime permissions first, then the overlay permission, then proceed.
 */
object PermissionState {
    const val CAMERA = "android.permission.CAMERA"
    const val RECORD_AUDIO = "android.permission.RECORD_AUDIO"
    const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

    /** POST_NOTIFICATIONS is a runtime permission only from Android 13 (API 33). */
    const val SDK_POST_NOTIFICATIONS = 33

    fun nextAction(grants: PermissionGrants): PermissionAction {
        val missing = buildList {
            if (!grants.cameraGranted) add(CAMERA)
            if (!grants.recordAudioGranted) add(RECORD_AUDIO)
            if (grants.sdkInt >= SDK_POST_NOTIFICATIONS && !grants.postNotificationsGranted) {
                add(POST_NOTIFICATIONS)
            }
        }
        return when {
            missing.isNotEmpty() -> PermissionAction.RequestRuntime(missing)
            !grants.canDrawOverlays -> PermissionAction.LaunchOverlaySettings
            else -> PermissionAction.Proceed
        }
    }
}
