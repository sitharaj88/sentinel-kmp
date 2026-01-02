package `in`.sitharaj.sentinel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
public actual fun rememberSentinel(): Sentinel {
    return remember { SentinelDesktop() }
}

internal class SentinelDesktop : Sentinel {
    override suspend fun check(permission: PermissionType): PermissionStatus {
        return PermissionStatus.Granted
    }

    override suspend fun request(permission: PermissionType): PermissionStatus {
        return PermissionStatus.Granted
    }

    override fun observe(permission: PermissionType): Flow<PermissionStatus> {
        return MutableStateFlow(PermissionStatus.Granted)
    }

    override fun openSettings() {
        println("Opening settings on Desktop (mock)")
    }
}
