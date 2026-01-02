package `in`.sitharaj.sentinel

/**
 * Represents the current status of a permission.
 */
public sealed class PermissionStatus {
    
    /**
     * Permission is granted.
     */
    public data object Granted : PermissionStatus()
    
    /**
     * Permission is not determined yet. The user hasn't been asked.
     */
    public data object NotDetermined : PermissionStatus()
    
    /**
     * Permission is denied.
     * @param shouldShowRationale true if the user denied it but checking "Don't ask again" was NOT selected. 
     * You should show a rationale dialog explaining why you need the permission.
     */
    public data class Denied(public val shouldShowRationale: Boolean) : PermissionStatus()
    
    /**
     * Permission is permanently denied. 
     * The user selected "Don't ask again" (Android) or denied it in system settings (iOS).
     * You should guide the user to the app settings.
     */
    public data object PermanentlyDenied : PermissionStatus()
}
