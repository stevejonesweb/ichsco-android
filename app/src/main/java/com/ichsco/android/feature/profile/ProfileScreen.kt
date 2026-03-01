package org.ichoose.app.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import org.ichoose.app.app.MobileRepository
import org.ichoose.app.core.design.components.BadgeVariant
import org.ichoose.app.core.design.components.IchscoBadge
import org.ichoose.app.core.design.components.IchscoCard
import org.ichoose.app.core.design.components.IchscoStatusBanner
import org.ichoose.app.core.design.tokens.SpacingTokens
import org.ichoose.app.core.model.ProfileData

@Composable
fun ProfileScreen(
    repository: MobileRepository,
    onLoggedOut: suspend () -> Unit,
    onLoggedOutAll: suspend () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<ProfileData?>(null) }
    val preferenceState = remember { mutableStateMapOf<String, Boolean>() }
    var quietStart by remember { mutableStateOf("08:00") }
    var quietEnd by remember { mutableStateOf("20:00") }
    var quietTimezone by remember { mutableStateOf("UTC") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var showLogoutAllConfirm by remember { mutableStateOf(false) }

    suspend fun loadProfile() {
        loading = true
        repository.profileData()
            .onSuccess {
                profile = it
                preferenceState.clear()
                preferenceState.putAll(it.notifications.preferences)
                quietStart = it.notifications.quietHoursStart.ifBlank { "08:00" }
                quietEnd = it.notifications.quietHoursEnd.ifBlank { "20:00" }
                quietTimezone = it.notifications.quietHoursTimezone.ifBlank { "UTC" }
                statusMessage = null
            }
            .onFailure {
                statusMessage = it.message ?: "Failed to load profile."
            }
        loading = false
    }

    LaunchedEffect(Unit) {
        loadProfile()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(SpacingTokens.Lg),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md),
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineMedium)

        if (loading) {
            IchscoStatusBanner("Loading profile...", variant = BadgeVariant.Info)
        }

        statusMessage?.let {
            IchscoStatusBanner(it, variant = BadgeVariant.Warning)
        }

        profile?.let { data ->
            IchscoCard {
                Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                    Text("Account", style = MaterialTheme.typography.titleMedium)
                    Text(data.identity.fullName, style = MaterialTheme.typography.bodyLarge)
                    Text(data.identity.email, style = MaterialTheme.typography.bodyMedium)
                    Text("Family ID: ${data.identity.familyId ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Xs)) {
                        data.identity.roles.ifEmpty { listOf("member") }.forEach { role ->
                            IchscoBadge(role.replaceFirstChar { it.uppercase() }, variant = BadgeVariant.Info)
                        }
                    }
                }
            }

            IchscoCard {
                Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                    Text("Notification Preferences", style = MaterialTheme.typography.titleMedium)
                    listOf("message", "feed", "invoice", "payment", "announcement", "event").forEach { key ->
                        val enabled = preferenceState[key] ?: true
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(key.replaceFirstChar { it.uppercase() })
                            Switch(
                                checked = enabled,
                                onCheckedChange = { preferenceState[key] = it },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = quietStart,
                        onValueChange = { quietStart = it },
                        label = { Text("Quiet Hours Start (HH:mm)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = quietEnd,
                        onValueChange = { quietEnd = it },
                        label = { Text("Quiet Hours End (HH:mm)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = quietTimezone,
                        onValueChange = { quietTimezone = it },
                        label = { Text("Timezone") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                val start = quietStart.ifBlank { "08:00" }
                                val end = quietEnd.ifBlank { "20:00" }
                                if (!isValidTime(start) || !isValidTime(end)) {
                                    statusMessage = "Quiet hours must use HH:mm format."
                                    return@launch
                                }
                                saving = true
                                repository.updateProfileNotificationSettings(
                                    preferences = preferenceState.toMap(),
                                    quietHoursStart = start,
                                    quietHoursEnd = end,
                                    quietHoursTimezone = quietTimezone.ifBlank { "UTC" },
                                )
                                    .onSuccess {
                                        quietStart = it.quietHoursStart
                                        quietEnd = it.quietHoursEnd
                                        quietTimezone = it.quietHoursTimezone
                                        statusMessage = "Preferences updated."
                                    }
                                    .onFailure {
                                        statusMessage = it.message ?: "Failed to update preferences."
                                    }
                                saving = false
                            }
                        },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (saving) "Saving..." else "Save Preferences")
                    }
                }
            }
        }

        IchscoCard {
            Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                Text("Push & Device", style = MaterialTheme.typography.titleMedium)
                val tokenPresent = !repository.readStoredFcmToken().isNullOrBlank()
                Text("Device token registered: ${if (tokenPresent) "Yes" else "No"}")
                Row(horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                repository.registerCurrentDeviceToken()
                                statusMessage = "Device registration attempted."
                            }
                        },
                    ) { Text("Re-register Token") }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                repository.heartbeatStoredDevice()
                                statusMessage = "Heartbeat sync attempted."
                            }
                        },
                    ) { Text("Sync Heartbeat") }
                }
            }
        }

        IchscoCard {
            Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                Text("Security", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = {
                        scope.launch {
                            repository.logout()
                            onLoggedOut()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Logout") }
                OutlinedButton(
                    onClick = { showLogoutAllConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Logout All Devices") }
            }
        }
    }

    if (showLogoutAllConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutAllConfirm = false },
            title = { Text("Logout All Devices") },
            text = { Text("This will end all active sessions. Continue?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutAllConfirm = false
                        scope.launch {
                            repository.logoutAll()
                            onLoggedOutAll()
                        }
                    },
                ) { Text("Yes, Logout All") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutAllConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

private fun isValidTime(value: String): Boolean {
    return Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(value)
}
