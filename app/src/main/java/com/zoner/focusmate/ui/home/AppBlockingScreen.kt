package com.zoner.focusmate.ui.home

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoner.focusmate.AppBlockingService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

@Composable
fun AppBlockingScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedApps by remember { mutableStateOf<Set<String>>(emptySet()) }
    var blockDuration by remember { mutableFloatStateOf(30f) }
    var searchQuery by remember { mutableStateOf("") }
    var isAccessibilityEnabled by remember { mutableStateOf(false) }
    var isBlockingActive by remember { mutableStateOf(false) }

    // Load blocked apps and check accessibility service status
    LaunchedEffect(Unit) {
        // Load previously blocked apps
        AppBlocker.loadBlockedApps(context)
        selectedApps = AppBlocker.blockedApps.toSet()

        // Check if accessibility service is enabled
        isAccessibilityEnabled = isAccessibilityServiceEnabled(context, AppBlockingService::class.java)
        isBlockingActive = AppBlocker.isEnabled.value

        // Load installed apps
        isLoading = true
        apps = loadInstalledApps(context)
        isLoading = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "App Blocker",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Status indicator
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isBlockingActive) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isBlockingActive) Icons.Default.Check else Icons.Default.Warning,
                    contentDescription = "Status",
                    tint = if (isBlockingActive) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBlockingActive) "Blocking ${AppBlocker.blockedApps.size} apps"
                    else "Blocking disabled",
                    color = if (isBlockingActive) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Permission warning
        if (!isAccessibilityEnabled) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Permission needed",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Accessibility permission required",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Please enable FocusMate in Accessibility settings to block apps",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }

            Button(
                onClick = {
                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Text("Enable Accessibility Service")
            }
        }

        // Duration selection
        BlockDurationSelector(
            duration = blockDuration,
            onDurationChange = { blockDuration = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Search field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search apps") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            // Filter apps based on search query
            val filteredApps = if (searchQuery.isBlank()) {
                apps
            } else {
                apps.filter { it.name.contains(searchQuery, ignoreCase = true) }
            }

            // Control buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isAccessibilityEnabled) {
                    Button(
                        onClick = {
                            // Add selected apps to block list
                            selectedApps.forEach { packageName ->
                                AppBlocker.blockApp(packageName, context)
                            }
                            AppBlocker.isEnabled.value = true
                            isBlockingActive = true

                            Toast.makeText(
                                context,
                                "Started blocking ${selectedApps.size} apps",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        enabled = selectedApps.isNotEmpty() && isAccessibilityEnabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Start blocking",
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start Blocking")
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    OutlinedButton(
                        onClick = {
                            AppBlocker.clearAllApps(context)
                            selectedApps = emptySet()
                            AppBlocker.isEnabled.value = false
                            isBlockingActive = false

                            Toast.makeText(context, "Blocking stopped", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Stop blocking",
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Stop")
                    }
                }
            }

            // Apps list
            AppList(
                apps = filteredApps,
                selectedApps = selectedApps,
                onSelectionChange = { packageName ->
                    selectedApps = if (selectedApps.contains(packageName)) {
                        selectedApps - packageName
                    } else {
                        selectedApps + packageName
                    }
                }
            )
        }
    }
}

@Composable
fun BlockDurationSelector(
    duration: Float,
    onDurationChange: (Float) -> Unit
) {
    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Duration",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Block Duration",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = "${duration.toInt()} minutes",
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Slider(
                value = duration,
                onValueChange = onDurationChange,
                valueRange = 5f..120f,
                steps = 23, // 5-minute increments from 5 to 120
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("5 min")
                Text("2 hours")
            }
        }
    }
}

@Composable
fun AppList(
    apps: List<AppInfo>,
    selectedApps: Set<String>,
    onSelectionChange: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        items(apps) { app ->
            AppListItem(
                app = app,
                isSelected = selectedApps.contains(app.packageName),
                onSelectionChange = onSelectionChange
            )
        }
    }
}

@Composable
fun AppListItem(
    app: AppInfo,
    isSelected: Boolean,
    onSelectionChange: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onSelectionChange(app.packageName) }
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = app.name,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (app.usageTime > 0) {
                    Text(
                        text = "Usage: ${formatUsageTime(app.usageTime)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                if (app.isSystemApp) {
                    Text(
                        text = "System app",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

// Helper function to format usage time
private fun formatUsageTime(millis: Long): String {
    val hours = TimeUnit.MILLISECONDS.toHours(millis)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60
    return if (hours > 0) {
        "${hours}h ${minutes}m"
    } else {
        "${minutes}m"
    }
}

// Function to load installed apps
private suspend fun loadInstalledApps(context: Context): List<AppInfo> = withContext(Dispatchers.IO) {
    val packageManager = context.packageManager

    // Get list of installed applications
    val installedApps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)

    // Convert to our AppInfo model
    installedApps
        .filter {
            // Filter out system apps if desired, or keep them all
            // (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0
            true
        }
        .map { app ->
            AppInfo(
                packageName = app.packageName,
                name = app.loadLabel(packageManager).toString(),
                isSystemApp = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                usageTime = 0 // This would come from UsageStatsManager in a real implementation
            )
        }
        .sortedBy { it.name } // Sort alphabetically
}

// Check if accessibility service is enabled
private fun isAccessibilityServiceEnabled(context: Context, service: Class<*>): Boolean {
    val prefString = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    )
    return prefString?.contains(context.packageName + "/" + service.name) ?: false
}

// Start the blocking service safely
// Remove this function entirely and replace it with:
private fun startBlockingService(context: Context) {
    // Accessibility services are started automatically by the system
    // when enabled in settings. We just need to update our app state.
    AppBlocker.isEnabled.value = true

    // Show confirmation to user
    Toast.makeText(context, "App blocking activated for ${AppBlocker.blockedApps.size} apps!", Toast.LENGTH_SHORT).show()
}



// Data classes for our app model
data class AppInfo(
    val packageName: String,
    val name: String,
    val isSystemApp: Boolean,
    val usageTime: Long = 0
)

data class BlockConfig(
    val packageName: String,
    val blockDuration: Int // in minutes
)

// Global object to store blocked apps
// Global object to store blocked apps with SharedPreferences persistence
object AppBlocker {
    val blockedApps = mutableSetOf<String>()
    var isEnabled = mutableStateOf(false)
    private const val PREFS_NAME = "AppBlockerPrefs"
    private const val BLOCKED_APPS_KEY = "blocked_apps"

    fun blockApp(packageName: String, context: Context) {
        blockedApps.add(packageName)
        saveBlockedApps(context)
    }

    fun unblockApp(packageName: String, context: Context) {
        blockedApps.remove(packageName)
        saveBlockedApps(context)
    }

    fun isAppBlocked(packageName: String): Boolean {
        return isEnabled.value && blockedApps.contains(packageName)
    }

    fun loadBlockedApps(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedApps = prefs.getStringSet(BLOCKED_APPS_KEY, emptySet()) ?: emptySet()
        blockedApps.clear()
        blockedApps.addAll(savedApps)
    }

    private fun saveBlockedApps(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(BLOCKED_APPS_KEY, blockedApps).apply()
    }

    fun clearAllApps(context: Context) {
        blockedApps.clear()
        saveBlockedApps(context)
    }
}