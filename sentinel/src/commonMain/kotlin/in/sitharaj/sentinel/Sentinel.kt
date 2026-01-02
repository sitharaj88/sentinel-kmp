package `in`.sitharaj.sentinel

import kotlinx.coroutines.flow.Flow

/**
 * Sentinel: The guardian of your app's permissions.
 * 
 * Provides a unified API to check, request, and observe permissions across platforms.
 */
public interface Sentinel {

    /**
     * Checks the current status of a permission without requesting it.
     */
    public suspend fun check(permission: PermissionType): PermissionStatus

    /**
     * Requests a permission from the user.
     * If already granted, returns [PermissionStatus.Granted].
     * If denied, may return [PermissionStatus.Denied] or [PermissionStatus.PermanentlyDenied].
     */
    public suspend fun request(permission: PermissionType): PermissionStatus

    /**
     * Observes the status of a permission as a Flow.
     * Emits the current status immediately and updates whenever it changes.
     */
    public fun observe(permission: PermissionType): Flow<PermissionStatus>
    
    /**
     * Opens the application settings page in the system settings.
     * Useful for guiding users to enable [PermissionStatus.PermanentlyDenied] permissions.
     */
    public fun openSettings()
}

/**
 * Creates and remembers a Sentinel instance.
 * On Android, this hooks into the ActivityResultRegistry.
 * On other platforms, it returns a standard implementation.
 */
@androidx.compose.runtime.Composable
public expect fun rememberSentinel(): Sentinel
