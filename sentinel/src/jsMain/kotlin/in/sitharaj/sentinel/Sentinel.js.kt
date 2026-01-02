package `in`.sitharaj.sentinel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.browser.window
import kotlinx.coroutines.await
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import org.w3c.dom.mediacapture.MediaStreamConstraints
import kotlin.coroutines.resume
import kotlin.js.Promise

@Composable
public actual fun rememberSentinel(): Sentinel {
    return remember { SentinelBrowser() }
}

internal class SentinelBrowser : Sentinel {

    override suspend fun check(permission: PermissionType): PermissionStatus {
        return when (permission) {
            PermissionType.CAMERA -> checkMediaPermission("camera")
            PermissionType.MICROPHONE -> checkMediaPermission("microphone")
            PermissionType.LOCATION_WHEN_IN_USE, PermissionType.LOCATION_ALWAYS -> checkGeolocation()
            PermissionType.NOTIFICATIONS -> checkNotifications()
            else -> PermissionStatus.Granted // Gallery, Contacts, Bluetooth auto-granted in browser context
        }
    }

    private suspend fun checkMediaPermission(name: String): PermissionStatus {
        return try {
            val permissions = window.navigator.asDynamic().permissions
            if (permissions == null) {
                return PermissionStatus.NotDetermined
            }
            
            val queryObj = js("({})")
            queryObj.name = name
            val permissionStatus = permissions.query(queryObj).unsafeCast<Promise<dynamic>>().await()
            
            when (permissionStatus.state as? String) {
                "granted" -> PermissionStatus.Granted
                "denied" -> PermissionStatus.PermanentlyDenied
                else -> PermissionStatus.NotDetermined
            }
        } catch (e: Throwable) {
            PermissionStatus.NotDetermined
        }
    }

    private fun checkGeolocation(): PermissionStatus {
        val geo = window.navigator.asDynamic().geolocation
        return if (geo != null) {
            PermissionStatus.NotDetermined // Can't check without requesting in browsers
        } else {
            PermissionStatus.PermanentlyDenied
        }
    }

    private fun checkNotifications(): PermissionStatus {
        val notificationClass = js("Notification")
        if (notificationClass == undefined) {
            return PermissionStatus.PermanentlyDenied
        }
        
        return when (notificationClass.permission as? String) {
            "granted" -> PermissionStatus.Granted
            "denied" -> PermissionStatus.PermanentlyDenied
            else -> PermissionStatus.NotDetermined
        }
    }

    override suspend fun request(permission: PermissionType): PermissionStatus {
        return when (permission) {
            PermissionType.CAMERA -> requestCamera()
            PermissionType.MICROPHONE -> requestMicrophone()
            PermissionType.LOCATION_WHEN_IN_USE, PermissionType.LOCATION_ALWAYS -> requestGeolocation()
            PermissionType.NOTIFICATIONS -> requestNotifications()
            else -> PermissionStatus.Granted
        }
    }

    private suspend fun requestCamera(): PermissionStatus {
        return try {
            val constraints = js("({video: true})").unsafeCast<MediaStreamConstraints>()
            window.navigator.mediaDevices.getUserMedia(constraints).await()
            PermissionStatus.Granted
        } catch (e: Throwable) {
            PermissionStatus.PermanentlyDenied
        }
    }

    private suspend fun requestMicrophone(): PermissionStatus {
        return try {
            val constraints = js("({audio: true})").unsafeCast<MediaStreamConstraints>()
            window.navigator.mediaDevices.getUserMedia(constraints).await()
            PermissionStatus.Granted
        } catch (e: Throwable) {
            PermissionStatus.PermanentlyDenied
        }
    }

    private suspend fun requestGeolocation(): PermissionStatus {
        return suspendCancellableCoroutine { cont ->
            val geo = window.navigator.asDynamic().geolocation
            if (geo == null) {
                cont.resume(PermissionStatus.PermanentlyDenied)
                return@suspendCancellableCoroutine
            }
            
            geo.getCurrentPosition(
                { cont.resume(PermissionStatus.Granted) },
                { cont.resume(PermissionStatus.PermanentlyDenied) }
            )
        }
    }

    private suspend fun requestNotifications(): PermissionStatus {
        return try {
            val notificationClass = js("Notification")
            if (notificationClass == undefined) {
                return PermissionStatus.PermanentlyDenied
            }
            
            val result = notificationClass.requestPermission().unsafeCast<Promise<String>>().await()
            when (result) {
                "granted" -> PermissionStatus.Granted
                "denied" -> PermissionStatus.PermanentlyDenied
                else -> PermissionStatus.Denied(shouldShowRationale = false)
            }
        } catch (e: Throwable) {
            PermissionStatus.PermanentlyDenied
        }
    }

    override fun observe(permission: PermissionType): Flow<PermissionStatus> {
        return MutableStateFlow(PermissionStatus.NotDetermined)
    }

    override fun openSettings() {
        // Browser doesn't have app settings - show alert
        window.alert("Please manage permissions in your browser settings (click the lock icon in the address bar)")
    }
}
