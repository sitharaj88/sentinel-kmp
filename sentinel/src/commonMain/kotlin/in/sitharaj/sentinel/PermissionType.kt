package `in`.sitharaj.sentinel

/**
 * Represents the types of permissions that can be requested.
 */
public enum class PermissionType {
    CAMERA,
    GALLERY, // Read external storage / Photos
    LOCATION_WHEN_IN_USE,
    LOCATION_ALWAYS,
    NOTIFICATIONS,
    BLUETOOTH, // Scan/Connect/Advertise
    MICROPHONE,
    CONTACTS
}
