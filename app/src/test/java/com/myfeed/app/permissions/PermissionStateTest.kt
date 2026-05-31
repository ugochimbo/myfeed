package com.myfeed.app.permissions

import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionStateTest {

    private fun grants(
        camera: Boolean = true,
        audio: Boolean = true,
        notifications: Boolean = true,
        overlay: Boolean = true,
        sdkInt: Int = 34,
    ) = PermissionGrants(
        cameraGranted = camera,
        recordAudioGranted = audio,
        postNotificationsGranted = notifications,
        canDrawOverlays = overlay,
        sdkInt = sdkInt,
    )

    @Test
    fun `all runtime permissions missing on API 33 are requested together`() {
        val action = PermissionState.nextAction(
            grants(camera = false, audio = false, notifications = false, sdkInt = 33),
        )
        assertEquals(
            PermissionAction.RequestRuntime(
                listOf(
                    PermissionState.CAMERA,
                    PermissionState.RECORD_AUDIO,
                    PermissionState.POST_NOTIFICATIONS,
                ),
            ),
            action,
        )
    }

    @Test
    fun `only the missing runtime permission is requested`() {
        val action = PermissionState.nextAction(grants(camera = false))
        assertEquals(
            PermissionAction.RequestRuntime(listOf(PermissionState.CAMERA)),
            action,
        )
    }

    @Test
    fun `POST_NOTIFICATIONS is never requested below API 33`() {
        val action = PermissionState.nextAction(
            grants(notifications = false, sdkInt = 32),
        )
        // Camera and audio are granted, overlay granted -> nothing left to do.
        assertEquals(PermissionAction.Proceed, action)
    }

    @Test
    fun `POST_NOTIFICATIONS denied on API 31 does not block proceeding`() {
        val action = PermissionState.nextAction(
            grants(notifications = false, sdkInt = 31),
        )
        assertEquals(PermissionAction.Proceed, action)
    }

    @Test
    fun `POST_NOTIFICATIONS is requested alone when it is the only one missing on API 33`() {
        val action = PermissionState.nextAction(
            grants(notifications = false, sdkInt = 33),
        )
        assertEquals(
            PermissionAction.RequestRuntime(listOf(PermissionState.POST_NOTIFICATIONS)),
            action,
        )
    }

    @Test
    fun `runtime permissions granted but overlay missing launches overlay settings`() {
        val action = PermissionState.nextAction(grants(overlay = false))
        assertEquals(PermissionAction.LaunchOverlaySettings, action)
    }

    @Test
    fun `everything granted proceeds`() {
        val action = PermissionState.nextAction(grants())
        assertEquals(PermissionAction.Proceed, action)
    }

    @Test
    fun `runtime permissions take priority over the overlay permission`() {
        val action = PermissionState.nextAction(grants(camera = false, overlay = false))
        assertEquals(
            PermissionAction.RequestRuntime(listOf(PermissionState.CAMERA)),
            action,
        )
    }
}
