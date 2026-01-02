package `in`.sitharaj.sentinel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import platform.AVFoundation.*
import platform.Contacts.*
import platform.CoreBluetooth.*
import platform.CoreLocation.*
import platform.Foundation.NSURL
import platform.Photos.*
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.*
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@Composable
public actual fun rememberSentinel(): Sentinel {
    return remember { SentinelIos() }
}

internal class SentinelIos : Sentinel {

    private val locationManager = CLLocationManager()

    override suspend fun check(permission: PermissionType): PermissionStatus {
        return when (permission) {
            PermissionType.CAMERA -> checkCamera()
            PermissionType.GALLERY -> checkGallery()
            PermissionType.NOTIFICATIONS -> checkNotifications()
            PermissionType.LOCATION_WHEN_IN_USE -> checkLocationWhenInUse()
            PermissionType.LOCATION_ALWAYS -> checkLocationAlways()
            PermissionType.MICROPHONE -> checkMicrophone()
            PermissionType.CONTACTS -> checkContacts()
            PermissionType.BLUETOOTH -> checkBluetooth()
        }
    }

    // ==================== Camera ====================
    private fun checkCamera(): PermissionStatus {
        val status = AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)
        return when (status) {
            AVAuthorizationStatusAuthorized -> PermissionStatus.Granted
            AVAuthorizationStatusDenied, AVAuthorizationStatusRestricted -> PermissionStatus.PermanentlyDenied
            else -> PermissionStatus.NotDetermined
        }
    }

    private suspend fun requestCamera(): PermissionStatus = suspendCoroutine { cont ->
        AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
            if (granted) cont.resume(PermissionStatus.Granted)
            else cont.resume(PermissionStatus.PermanentlyDenied)
        }
    }

    // ==================== Gallery ====================
    private fun checkGallery(): PermissionStatus {
        val status = PHPhotoLibrary.authorizationStatus()
        return when (status) {
            PHAuthorizationStatusAuthorized, PHAuthorizationStatusLimited -> PermissionStatus.Granted
            PHAuthorizationStatusDenied, PHAuthorizationStatusRestricted -> PermissionStatus.PermanentlyDenied
            else -> PermissionStatus.NotDetermined
        }
    }

    private suspend fun requestGallery(): PermissionStatus = suspendCoroutine { cont ->
        PHPhotoLibrary.requestAuthorization { status ->
            val result = when (status) {
                PHAuthorizationStatusAuthorized, PHAuthorizationStatusLimited -> PermissionStatus.Granted
                else -> PermissionStatus.PermanentlyDenied
            }
            cont.resume(result)
        }
    }

    // ==================== Notifications ====================
    private suspend fun checkNotifications(): PermissionStatus = suspendCoroutine { cont ->
        UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { settings ->
            val status = when (settings?.authorizationStatus) {
                UNAuthorizationStatusAuthorized, UNAuthorizationStatusProvisional, UNAuthorizationStatusEphemeral -> PermissionStatus.Granted
                UNAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
                else -> PermissionStatus.NotDetermined
            }
            cont.resume(status)
        }
    }

    private suspend fun requestNotifications(): PermissionStatus = suspendCoroutine { cont ->
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.requestAuthorizationWithOptions(
            options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        ) { granted, _ ->
            if (granted) cont.resume(PermissionStatus.Granted)
            else cont.resume(PermissionStatus.PermanentlyDenied)
        }
    }

    // ==================== Location When In Use ====================
    private fun checkLocationWhenInUse(): PermissionStatus {
        return when (CLLocationManager.authorizationStatus()) {
            kCLAuthorizationStatusAuthorizedWhenInUse, kCLAuthorizationStatusAuthorizedAlways -> PermissionStatus.Granted
            kCLAuthorizationStatusDenied, kCLAuthorizationStatusRestricted -> PermissionStatus.PermanentlyDenied
            else -> PermissionStatus.NotDetermined
        }
    }

    private fun requestLocationWhenInUse(): PermissionStatus {
        locationManager.requestWhenInUseAuthorization()
        // Note: iOS location requests are async via delegate
        // For simplicity, we return NotDetermined and let observe() handle updates
        return PermissionStatus.NotDetermined
    }

    // ==================== Location Always ====================
    private fun checkLocationAlways(): PermissionStatus {
        return when (CLLocationManager.authorizationStatus()) {
            kCLAuthorizationStatusAuthorizedAlways -> PermissionStatus.Granted
            kCLAuthorizationStatusAuthorizedWhenInUse -> PermissionStatus.Denied(shouldShowRationale = true) // Need to upgrade
            kCLAuthorizationStatusDenied, kCLAuthorizationStatusRestricted -> PermissionStatus.PermanentlyDenied
            else -> PermissionStatus.NotDetermined
        }
    }

    private fun requestLocationAlways(): PermissionStatus {
        locationManager.requestAlwaysAuthorization()
        return PermissionStatus.NotDetermined
    }

    // ==================== Microphone ====================
    private fun checkMicrophone(): PermissionStatus {
        val status = AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeAudio)
        return when (status) {
            AVAuthorizationStatusAuthorized -> PermissionStatus.Granted
            AVAuthorizationStatusDenied, AVAuthorizationStatusRestricted -> PermissionStatus.PermanentlyDenied
            else -> PermissionStatus.NotDetermined
        }
    }

    private suspend fun requestMicrophone(): PermissionStatus = suspendCoroutine { cont ->
        AVCaptureDevice.requestAccessForMediaType(AVMediaTypeAudio) { granted ->
            if (granted) cont.resume(PermissionStatus.Granted)
            else cont.resume(PermissionStatus.PermanentlyDenied)
        }
    }

    // ==================== Contacts ====================
    private fun checkContacts(): PermissionStatus {
        val status = CNContactStore.authorizationStatusForEntityType(CNEntityType.CNEntityTypeContacts)
        return when (status) {
            CNAuthorizationStatusAuthorized -> PermissionStatus.Granted
            CNAuthorizationStatusDenied, CNAuthorizationStatusRestricted -> PermissionStatus.PermanentlyDenied
            else -> PermissionStatus.NotDetermined
        }
    }

    private suspend fun requestContacts(): PermissionStatus = suspendCoroutine { cont ->
        CNContactStore().requestAccessForEntityType(CNEntityType.CNEntityTypeContacts) { granted, _ ->
            if (granted) cont.resume(PermissionStatus.Granted)
            else cont.resume(PermissionStatus.PermanentlyDenied)
        }
    }

    // ==================== Bluetooth ====================
    private fun checkBluetooth(): PermissionStatus {
        // Bluetooth permission check on iOS is complex (requires CBCentralManager delegate)
        // For simplicity, we check if Bluetooth is available
        return when (CBCentralManager().state) {
            CBManagerStatePoweredOn -> PermissionStatus.Granted
            CBManagerStateUnauthorized -> PermissionStatus.PermanentlyDenied
            else -> PermissionStatus.NotDetermined
        }
    }

    private fun requestBluetooth(): PermissionStatus {
        // Bluetooth authorization is triggered automatically when CBCentralManager is created
        // Just creating the manager will prompt the user if needed
        CBCentralManager()
        return PermissionStatus.NotDetermined
    }

    // ==================== Request Dispatcher ====================
    override suspend fun request(permission: PermissionType): PermissionStatus {
        return when (permission) {
            PermissionType.CAMERA -> requestCamera()
            PermissionType.GALLERY -> requestGallery()
            PermissionType.NOTIFICATIONS -> requestNotifications()
            PermissionType.LOCATION_WHEN_IN_USE -> requestLocationWhenInUse()
            PermissionType.LOCATION_ALWAYS -> requestLocationAlways()
            PermissionType.MICROPHONE -> requestMicrophone()
            PermissionType.CONTACTS -> requestContacts()
            PermissionType.BLUETOOTH -> requestBluetooth()
        }
    }

    override fun observe(permission: PermissionType): Flow<PermissionStatus> {
        return MutableStateFlow(PermissionStatus.NotDetermined).map { check(permission) }
    }

    override fun openSettings() {
        val urlString = UIApplicationOpenSettingsURLString
        val url = NSURL.URLWithString(urlString)
        if (url != null) {
            UIApplication.sharedApplication.openURL(url, emptyMap<Any?, Any?>()) { success ->
                // Callback after settings opened
            }
        }
    }
}
