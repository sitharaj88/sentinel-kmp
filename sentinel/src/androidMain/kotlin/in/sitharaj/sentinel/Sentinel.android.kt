package `in`.sitharaj.sentinel

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@Composable
public actual fun rememberSentinel(): Sentinel {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val resultHandler = remember { PermissionResultHandler() }
    val permissionStateFlow = remember { MutableStateFlow<Map<PermissionType, PermissionStatus>>(emptyMap()) }
    
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        resultHandler.onResult(result)
    }

    // Lifecycle observer to re-check permissions on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // Trigger re-check of all observed permissions
                val currentMap = permissionStateFlow.value.toMutableMap()
                currentMap.keys.forEach { permType ->
                    val androidPerm = permType.toAndroidPermission()
                    if (androidPerm != null) {
                        val granted = ContextCompat.checkSelfPermission(context, androidPerm) == PackageManager.PERMISSION_GRANTED
                        currentMap[permType] = if (granted) PermissionStatus.Granted else PermissionStatus.Denied(shouldShowRationale = false)
                    }
                }
                permissionStateFlow.value = currentMap
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    return remember(context, resultHandler) {
        SentinelAndroid(context, permissionLauncher, resultHandler, permissionStateFlow)
    }
}

internal class PermissionResultHandler {
    val channel = Channel<Map<String, Boolean>>(Channel.BUFFERED)
    
    fun onResult(result: Map<String, Boolean>) {
        channel.trySend(result)
    }
}

internal class SentinelAndroid(
    private val context: Context,
    private val launcher: androidx.activity.result.ActivityResultLauncher<Array<String>>,
    private val resultHandler: PermissionResultHandler,
    private val stateFlow: MutableStateFlow<Map<PermissionType, PermissionStatus>>
) : Sentinel {

    private fun findActivity(): Activity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    override suspend fun check(permission: PermissionType): PermissionStatus {
        val androidPerm = permission.toAndroidPermission() ?: return PermissionStatus.Granted
        val granted = ContextCompat.checkSelfPermission(context, androidPerm) == PackageManager.PERMISSION_GRANTED
        
        if (granted) return PermissionStatus.Granted
        
        // Check if we should show rationale
        val activity = findActivity()
        val shouldShowRationale = activity?.let {
            ActivityCompat.shouldShowRequestPermissionRationale(it, androidPerm)
        } ?: false
        
        return if (shouldShowRationale) {
            PermissionStatus.Denied(shouldShowRationale = true)
        } else {
            // Could be NotDetermined or PermanentlyDenied
            // We can't reliably distinguish these without requesting
            PermissionStatus.Denied(shouldShowRationale = false)
        }
    }

    override suspend fun request(permission: PermissionType): PermissionStatus {
        val androidPerm = permission.toAndroidPermission() ?: return PermissionStatus.Granted
        
        val currentStatus = check(permission)
        if (currentStatus is PermissionStatus.Granted) return PermissionStatus.Granted

        // Launch request
        launcher.launch(arrayOf(androidPerm))
        
        // Wait for result
        val result = resultHandler.channel.receive()
        val isGranted = result[androidPerm] == true
        
        val newStatus = if (isGranted) {
            PermissionStatus.Granted
        } else {
            // Check rationale after request
            val activity = findActivity()
            val shouldShowRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, androidPerm)
            } ?: false
            
            if (shouldShowRationale) {
                PermissionStatus.Denied(shouldShowRationale = true)
            } else {
                // User selected "Don't ask again"
                PermissionStatus.PermanentlyDenied
            }
        }
        
        // Update state flow
        val current = stateFlow.value.toMutableMap()
        current[permission] = newStatus
        stateFlow.value = current
        
        return newStatus
    }

    override fun observe(permission: PermissionType): Flow<PermissionStatus> {
        // Register this permission for lifecycle updates
        val current = stateFlow.value.toMutableMap()
        if (!current.containsKey(permission)) {
            val androidPerm = permission.toAndroidPermission()
            val status = if (androidPerm == null) {
                PermissionStatus.Granted
            } else {
                val granted = ContextCompat.checkSelfPermission(context, androidPerm) == PackageManager.PERMISSION_GRANTED
                if (granted) PermissionStatus.Granted else PermissionStatus.NotDetermined
            }
            current[permission] = status
            stateFlow.value = current
        }
        
        return kotlinx.coroutines.flow.flow {
            stateFlow.collect { map ->
                emit(map[permission] ?: PermissionStatus.NotDetermined)
            }
        }
    }

    override fun openSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

internal fun PermissionType.toAndroidPermission(): String? {
    return when (this) {
        PermissionType.CAMERA -> android.Manifest.permission.CAMERA
        PermissionType.GALLERY -> {
             if (android.os.Build.VERSION.SDK_INT >= 33) 
                 android.Manifest.permission.READ_MEDIA_IMAGES 
             else 
                 android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
        PermissionType.LOCATION_WHEN_IN_USE -> android.Manifest.permission.ACCESS_FINE_LOCATION
        PermissionType.LOCATION_ALWAYS -> android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
        PermissionType.NOTIFICATIONS -> {
            if (android.os.Build.VERSION.SDK_INT >= 33)
                android.Manifest.permission.POST_NOTIFICATIONS
            else
                null // Granted implicitly on older versions
        }
        PermissionType.BLUETOOTH -> {
            if (android.os.Build.VERSION.SDK_INT >= 31)
                android.Manifest.permission.BLUETOOTH_SCAN
            else
                android.Manifest.permission.BLUETOOTH
        }
        PermissionType.MICROPHONE -> android.Manifest.permission.RECORD_AUDIO
        PermissionType.CONTACTS -> android.Manifest.permission.READ_CONTACTS
    }
}
