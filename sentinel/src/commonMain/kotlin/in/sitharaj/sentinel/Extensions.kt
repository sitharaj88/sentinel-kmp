package `in`.sitharaj.sentinel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch

/**
 * A wrapper class that holds the permission status and a function to request it.
 */
public data class PermissionController(
    public val status: PermissionStatus,
    public val request: () -> Unit,
    public val openSettings: () -> Unit
)

/**
 * Remembers the state of a specific permission.
 * Returns a [PermissionController] containing the current status and a request callback.
 */
@Composable
public fun rememberPermissionController(permission: PermissionType): PermissionController {
    val sentinel = rememberSentinel()
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<PermissionStatus>(PermissionStatus.NotDetermined) }

    // Check status on first composition
    LaunchedEffect(permission) {
        status = sentinel.check(permission)
    }

    return PermissionController(
        status = status,
        request = {
            scope.launch {
                val result = sentinel.request(permission)
                status = result // Immediately update the status
            }
        },
        openSettings = {
            sentinel.openSettings()
        }
    )
}

/**
 * Simple state accessor if you just want to observe status.
 */
@Composable
public fun rememberPermissionStatus(permission: PermissionType): State<PermissionStatus> {
    val sentinel = rememberSentinel()
    val state = remember { mutableStateOf<PermissionStatus>(PermissionStatus.NotDetermined) }
    
    LaunchedEffect(permission) {
        state.value = sentinel.check(permission)
    }
    
    return state
}
