package `in`.sitharaj.sentinel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class PermissionStatusTest {

    @Test
    fun grantedStatusIsCorrectType() {
        val status: PermissionStatus = PermissionStatus.Granted
        assertIs<PermissionStatus.Granted>(status)
    }

    @Test
    fun notDeterminedStatusIsCorrectType() {
        val status: PermissionStatus = PermissionStatus.NotDetermined
        assertIs<PermissionStatus.NotDetermined>(status)
    }

    @Test
    fun deniedStatusWithRationale() {
        val status = PermissionStatus.Denied(shouldShowRationale = true)
        assertIs<PermissionStatus.Denied>(status)
        assertTrue(status.shouldShowRationale)
    }

    @Test
    fun deniedStatusWithoutRationale() {
        val status = PermissionStatus.Denied(shouldShowRationale = false)
        assertIs<PermissionStatus.Denied>(status)
        assertFalse(status.shouldShowRationale)
    }

    @Test
    fun permanentlyDeniedStatusIsCorrectType() {
        val status: PermissionStatus = PermissionStatus.PermanentlyDenied
        assertIs<PermissionStatus.PermanentlyDenied>(status)
    }
}

class PermissionTypeTest {

    @Test
    fun allPermissionTypesExist() {
        val types = PermissionType.entries
        assertTrue(types.isNotEmpty())
        assertTrue(types.contains(PermissionType.CAMERA))
        assertTrue(types.contains(PermissionType.GALLERY))
        assertTrue(types.contains(PermissionType.NOTIFICATIONS))
        assertTrue(types.contains(PermissionType.LOCATION_WHEN_IN_USE))
        assertTrue(types.contains(PermissionType.LOCATION_ALWAYS))
        assertTrue(types.contains(PermissionType.MICROPHONE))
        assertTrue(types.contains(PermissionType.CONTACTS))
        assertTrue(types.contains(PermissionType.BLUETOOTH))
    }

    @Test
    fun permissionTypesCount() {
        assertEquals(8, PermissionType.entries.size)
    }
}

class PermissionControllerTest {

    @Test
    fun permissionControllerHoldsStatus() {
        val controller = PermissionController(
            status = PermissionStatus.Granted,
            request = {},
            openSettings = {}
        )
        assertEquals(PermissionStatus.Granted, controller.status)
    }

    @Test
    fun permissionControllerEquality() {
        val controller1 = PermissionController(
            status = PermissionStatus.NotDetermined,
            request = {},
            openSettings = {}
        )
        val controller2 = PermissionController(
            status = PermissionStatus.NotDetermined,
            request = {},
            openSettings = {}
        )
        // Data class equality is based on property values
        // Since lambdas are different instances, they won't be equal
        // But we can at least verify status equality
        assertEquals(controller1.status, controller2.status)
    }
}
