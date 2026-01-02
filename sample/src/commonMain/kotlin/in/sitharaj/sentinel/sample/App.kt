package `in`.sitharaj.sentinel.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import `in`.sitharaj.sentinel.PermissionStatus
import `in`.sitharaj.sentinel.PermissionType
import `in`.sitharaj.sentinel.rememberPermissionController

@Composable
fun App() {
    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Sentinel Permissions") },
                    backgroundColor = Color(0xFF6200EE),
                    contentColor = Color.White
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Enterprise Permissions Demo", style = MaterialTheme.typography.h6)
                
                PermissionRow("Camera", PermissionType.CAMERA)
                PermissionRow("Gallery", PermissionType.GALLERY)
                PermissionRow("Notifications", PermissionType.NOTIFICATIONS)
                PermissionRow("Location (In Use)", PermissionType.LOCATION_WHEN_IN_USE)
                PermissionRow("Contacts", PermissionType.CONTACTS)
                PermissionRow("Microphone", PermissionType.MICROPHONE)
            }
        }
    }
}

@Composable
fun PermissionRow(name: String, type: PermissionType) {
    val controller = rememberPermissionController(type)
    
    // Status visual
    val (statusColor, statusText) = when (val s = controller.status) {
        PermissionStatus.Granted -> Color(0xFF4CAF50) to "GRANTED"
        PermissionStatus.NotDetermined -> Color.Gray to "UNKNOWN"
        is PermissionStatus.Denied -> Color(0xFFFF9800) to "DENIED"
        PermissionStatus.PermanentlyDenied -> Color(0xFFF44336) to "PERMANENTLY DENIED"
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Indicator
        Box(modifier = Modifier.size(12.dp).background(statusColor, CircleShape))
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.subtitle1)
            Text(statusText, style = MaterialTheme.typography.caption, color = statusColor)
        }
        
        // Action Button
        val actionText = if (controller.status == PermissionStatus.PermanentlyDenied) "Settings" else "Request"
        val action = if (controller.status == PermissionStatus.PermanentlyDenied) controller.openSettings else controller.request
        
        Button(
            onClick = action,
            enabled = controller.status != PermissionStatus.Granted,
            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF6200EE), contentColor = Color.White)
        ) {
            Text(actionText)
        }
    }
}
