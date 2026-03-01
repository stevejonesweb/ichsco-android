package org.ichoose.app.core.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.ichoose.app.app.IchscoApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class IchscoFirebaseMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        val repository = (application as IchscoApp).container.mobileRepository
        serviceScope.launch {
            repository.registerDevice(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val repository = (application as IchscoApp).container.mobileRepository
        val payload = AlertPushPayloadParser.parse(
            data = message.data,
            fallbackTitle = message.notification?.title,
            fallbackBody = message.notification?.body,
        )

        if (payload != null) {
            Log.i(TAG, "Push payload parsed type=${payload.type} deepLink=${payload.deepLink}")
            SystemAlertNotifier(this).show(payload)
        } else {
            Log.w(TAG, "Push payload missing display content; skipping system notification")
        }

        serviceScope.launch {
            repository.refreshNotificationsFromPush()
                .onFailure { Log.w(TAG, "Failed to refresh notifications from push", it) }
        }
    }

    companion object {
        private const val TAG = "IchscoPush"
    }
}
