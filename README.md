# Sentinel

🛡️ **Enterprise-grade Kotlin Multiplatform Permissions Library**

A unified, reactive permissions API for Android, iOS, Desktop, and Web.

[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-blue.svg?logo=kotlin)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-Apache%202.0-green.svg)](LICENSE)
[![Maven Central](https://img.shields.io/maven-central/v/in.sitharaj.sentinel/sentinel)](https://central.sonatype.com/artifact/in.sitharaj.sentinel/sentinel)

## 🎯 Platform Support

| Platform | Status | Notes |
|----------|--------|-------|
| **Android** | ✅ Full Support | Runtime permissions with `ActivityResultContracts` |
| **iOS** | ✅ Full Support | Native frameworks (AVFoundation, Photos, CoreLocation, etc.) |
| **Desktop (JVM)** | ✅ Supported | Permissions auto-granted (OS-level access) |
| **Browser (JS)** | ✅ Full Support | Web Permissions API (`navigator.permissions`) |
| **Browser (WASM)** | ✅ Supported | WebAssembly with JS interop |

> **Note:** Desktop applications typically don't require runtime permission requests like mobile apps. Access to camera, microphone, etc. is handled at the OS level through system preferences.

## ✨ Features

- ✅ **Unified API** - Single interface across all platforms
- ✅ **Reactive** - Flow-based observation for real-time UI updates
- ✅ **Compose-First** - `rememberPermissionController()` for seamless integration
- ✅ **Type-Safe** - Sealed classes for exhaustive status handling
- ✅ **Lifecycle-Aware** - Automatically re-checks permissions on app resume
- ✅ **Enterprise-Ready** - Proper `shouldShowRationale` and `PermanentlyDenied` detection

## 📦 Installation

Add the dependency to your `build.gradle.kts`:

```kotlin
// For shared/common module
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("in.sitharaj.sentinel:sentinel:1.0.0")
        }
    }
}
```

### Platform-Specific Artifacts

If you only need specific platforms:

```kotlin
// Android only
implementation("in.sitharaj.sentinel:sentinel-android:1.0.0")

// iOS only
implementation("in.sitharaj.sentinel:sentinel-iosarm64:1.0.0")
implementation("in.sitharaj.sentinel:sentinel-iossimulatorarm64:1.0.0")
implementation("in.sitharaj.sentinel:sentinel-iosx64:1.0.0")

// Desktop/JVM only
implementation("in.sitharaj.sentinel:sentinel-desktop:1.0.0")

// Browser (JavaScript)
implementation("in.sitharaj.sentinel:sentinel-js:1.0.0")

// Browser (WebAssembly)
implementation("in.sitharaj.sentinel:sentinel-wasm-js:1.0.0")
```

## 🚀 Quick Start

### Basic Usage with Compose

```kotlin
@Composable
fun CameraScreen() {
    val controller = rememberPermissionController(PermissionType.CAMERA)
    
    when (val status = controller.status) {
        PermissionStatus.Granted -> {
            Text("✅ Camera is ready!")
        }
        PermissionStatus.NotDetermined -> {
            Button(onClick = controller.request) {
                Text("Enable Camera")
            }
        }
        is PermissionStatus.Denied -> {
            Column {
                Text("Camera access needed for this feature")
                if (status.shouldShowRationale) {
                    Text("We need camera to take photos", style = MaterialTheme.typography.caption)
                }
                Button(onClick = controller.request) {
                    Text("Try Again")
                }
            }
        }
        PermissionStatus.PermanentlyDenied -> {
            Column {
                Text("⚠️ Please enable camera in Settings")
                Button(onClick = controller.openSettings) {
                    Text("Open Settings")
                }
            }
        }
    }
}
```

### Direct API Usage

```kotlin
val sentinel = rememberSentinel()

// Check without requesting
val status = sentinel.check(PermissionType.CAMERA)

// Request permission
val result = sentinel.request(PermissionType.CAMERA)

// Observe changes (lifecycle-aware on Android)
sentinel.observe(PermissionType.CAMERA).collect { status ->
    println("Camera permission: $status")
}

// Open app settings
sentinel.openSettings()
```

## 📋 Supported Permissions

| Permission | Android | iOS | Desktop | Browser |
|------------|:-------:|:---:|:-------:|:-------:|
| `CAMERA` | ✅ | ✅ | ✅ Auto | ✅ |
| `GALLERY` | ✅ | ✅ | ✅ Auto | N/A |
| `NOTIFICATIONS` | ✅ | ✅ | ✅ Auto | ✅ |
| `LOCATION_WHEN_IN_USE` | ✅ | ✅ | ✅ Auto | ✅ |
| `LOCATION_ALWAYS` | ✅ | ✅ | ✅ Auto | ✅ |
| `MICROPHONE` | ✅ | ✅ | ✅ Auto | ✅ |
| `CONTACTS` | ✅ | ✅ | ✅ Auto | N/A |
| `BLUETOOTH` | ✅ | ✅ | ✅ Auto | N/A |

**Legend:** 
- ✅ = Runtime permission handled
- ✅ Auto = Permission auto-granted (OS handles access at system level)
- N/A = Not applicable for this platform

## ⚙️ Platform Setup

### Android

Add required permissions to your `AndroidManifest.xml`:

```xml
<manifest>
    <!-- Permissions -->
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <!-- Add other permissions as needed -->

    <!-- Hardware features (optional, for ChromeOS compatibility) -->
    <uses-feature android:name="android.hardware.camera" android:required="false" />
    <uses-feature android:name="android.hardware.location.gps" android:required="false" />
</manifest>
```

### iOS

Add usage descriptions to your `Info.plist`:

```xml
<dict>
    <key>NSCameraUsageDescription</key>
    <string>We need camera access to take photos</string>
    
    <key>NSPhotoLibraryUsageDescription</key>
    <string>We need photo library access to save images</string>
    
    <key>NSLocationWhenInUseUsageDescription</key>
    <string>We need your location to show nearby places</string>
    
    <key>NSMicrophoneUsageDescription</key>
    <string>We need microphone access to record audio</string>
    
    <key>NSContactsUsageDescription</key>
    <string>We need access to your contacts</string>
    
    <key>NSBluetoothAlwaysUsageDescription</key>
    <string>We need Bluetooth to connect to devices</string>
</dict>
```

### Desktop

No setup required. Desktop applications have different permission models:
- **macOS/Windows/Linux**: Access to hardware (camera, microphone) is typically granted at the OS level through System Preferences/Settings
- Sentinel returns `Granted` for desktop, allowing your shared code to work seamlessly

### Browser (JS/WASM)

No setup required. Browser permissions are handled through:
- **Camera/Microphone**: `navigator.mediaDevices.getUserMedia()`
- **Location**: `navigator.geolocation.getCurrentPosition()`
- **Notifications**: `Notification.requestPermission()`

> **Note:** Browsers require HTTPS for permission requests (except localhost).

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────────────────┐
│                            Sentinel API                                  │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐              │
│  │   check()   │  │  request()  │  │      observe()      │              │
│  │  suspend    │  │   suspend   │  │  Flow<Status>       │              │
│  └─────────────┘  └─────────────┘  └─────────────────────┘              │
├─────────────────────────────────────────────────────────────────────────┤
│  Android       │  iOS           │  Desktop      │  Browser              │
│  ───────────   │  ────────────  │  ─────────    │  ────────             │
│  ActivityResult│  AVFoundation  │  OS-Level     │  Web Permissions      │
│  Contracts +   │  CoreLocation  │  (Auto)       │  API                  │
│  Lifecycle     │  Contacts      │               │  getUserMedia()       │
└─────────────────────────────────────────────────────────────────────────┘
```

## 📊 Permission Status States

```kotlin
sealed class PermissionStatus {
    object Granted           // ✅ Permission granted
    object NotDetermined     // ❓ Not yet asked
    data class Denied(       // ❌ Denied, can ask again
        val shouldShowRationale: Boolean
    )
    object PermanentlyDenied // 🚫 Must go to Settings
}
```

## 🤝 Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

## 📄 License

```
Copyright 2024 Sitharaj Seenivasan

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0
```

## 🔗 Links

- [GitHub Repository](https://github.com/sitharaj88/sentinel-kmp)
- [Maven Central](https://central.sonatype.com/artifact/in.sitharaj.sentinel/sentinel)
