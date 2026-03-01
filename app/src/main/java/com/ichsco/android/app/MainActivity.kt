package org.ichoose.app.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.ichoose.app.core.design.IchscoTheme
import org.ichoose.app.navigation.IchscoRoot

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkIntent: Intent? by mutableStateOf(null)
    private val pushPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val repository = (application as IchscoApp).container.mobileRepository
        repository.markNotificationPermissionPrompted()
        if (granted) {
            lifecycleScope.launch {
                repository.registerCurrentDeviceToken()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingDeepLinkIntent = intent
        ensureNotificationPermissionAndRegistration()
        enableEdgeToEdge()
        setContent {
            IchscoTheme {
                IchscoRoot(
                    container = (application as IchscoApp).container,
                    deepLinkIntent = pendingDeepLinkIntent,
                    onDeepLinkConsumed = { pendingDeepLinkIntent = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkIntent = intent
    }

    private fun ensureNotificationPermissionAndRegistration() {
        val repository = (application as IchscoApp).container.mobileRepository
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            lifecycleScope.launch { repository.registerCurrentDeviceToken() }
            return
        }

        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            lifecycleScope.launch { repository.registerCurrentDeviceToken() }
            return
        }

        if (!repository.wasNotificationPermissionPrompted()) {
            pushPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
