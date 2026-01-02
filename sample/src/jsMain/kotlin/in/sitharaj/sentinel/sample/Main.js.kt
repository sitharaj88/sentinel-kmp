package `in`.sitharaj.sentinel.sample

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*
import org.jetbrains.compose.web.renderComposable

fun main() {
    renderComposable(rootElementId = "root") {
        Style(AppStyleSheet)
        Div({ classes(AppStyleSheet.container) }) {
            H1 { Text("🛡️ Sentinel Permissions Demo") }
            P { Text("This is the web version of the Sentinel sample app.") }
            P { Text("Request permissions using the buttons below:") }
            
            PermissionButton("📷 Camera", "camera")
            PermissionButton("🎤 Microphone", "microphone")
            PermissionButton("📍 Location", "location")
            PermissionButton("🔔 Notifications", "notifications")
        }
    }
}

@Composable
fun PermissionButton(label: String, type: String) {
    Button({
        classes(AppStyleSheet.button)
        onClick {
            when (type) {
                "camera" -> requestCamera()
                "microphone" -> requestMicrophone()
                "location" -> requestLocation()
                "notifications" -> requestNotifications()
            }
        }
    }) {
        Text(label)
    }
}

fun requestCamera() {
    val constraints = js("({video: true})")
    kotlinx.browser.window.navigator.mediaDevices.getUserMedia(constraints)
        .then { stream -> 
            kotlinx.browser.window.alert("✅ Camera permission granted!")
            stream
        }
        .catch { error ->
            kotlinx.browser.window.alert("❌ Camera permission denied: ${error}")
            null
        }
}

fun requestMicrophone() {
    val constraints = js("({audio: true})")
    kotlinx.browser.window.navigator.mediaDevices.getUserMedia(constraints)
        .then { stream ->
            kotlinx.browser.window.alert("✅ Microphone permission granted!")
            stream
        }
        .catch { error ->
            kotlinx.browser.window.alert("❌ Microphone permission denied: ${error}")
            null
        }
}

fun requestLocation() {
    kotlinx.browser.window.navigator.asDynamic().geolocation.getCurrentPosition(
        { position: dynamic -> kotlinx.browser.window.alert("✅ Location: ${position.coords.latitude}, ${position.coords.longitude}") },
        { error: dynamic -> kotlinx.browser.window.alert("❌ Location denied: ${error.message}") }
    )
}

fun requestNotifications() {
    val notification = js("Notification")
    notification.requestPermission().then { result: String ->
        when (result) {
            "granted" -> kotlinx.browser.window.alert("✅ Notifications permission granted!")
            "denied" -> kotlinx.browser.window.alert("❌ Notifications permission denied!")
            else -> kotlinx.browser.window.alert("⚠️ Notifications permission: $result")
        }
    }
}

object AppStyleSheet : StyleSheet() {
    val container by style {
        padding(32.px)
        property("font-family", "Inter, system-ui, sans-serif")
        property("max-width", "600px")
        property("margin", "0 auto")
    }
    
    val button by style {
        display(DisplayStyle.Block)
        property("width", "100%")
        padding(16.px)
        property("margin-bottom", "12px")
        property("font-size", "18px")
        backgroundColor(Color("#6200EE"))
        color(Color.white)
        property("border", "none")
        borderRadius(8.px)
        property("cursor", "pointer")
    }
}
