package `in`.sitharaj.sentinel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
public actual fun rememberSentinel(): Sentinel {
    return remember { SentinelWasm() }
}

internal class SentinelWasm : Sentinel {

    override suspend fun check(permission: PermissionType): PermissionStatus {
        // WASM browser permissions work similarly to JS but with limited API access
        // For now, return NotDetermined and let request() handle it
        return PermissionStatus.NotDetermined
    }

    override suspend fun request(permission: PermissionType): PermissionStatus {
        // WASM has limited direct browser API access
        // Most permissions need to be handled through JS interop
        return PermissionStatus.Granted
    }

    override fun observe(permission: PermissionType): Flow<PermissionStatus> {
        return MutableStateFlow(PermissionStatus.NotDetermined)
    }

    override fun openSettings() {
        // Browser doesn't have app settings
        println("Please manage permissions in your browser settings")
    }
}
