package org.ichoose.app.core.auth

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionStore(context: Context) : SessionManager {
    private val prefs = EncryptedSharedPreferences.create(
        context,
        PREFS_NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    private val sessionState = MutableStateFlow(readToken() != null)

    fun writeToken(token: String) {
        prefs.edit().putString(KEY_TOKEN, token).apply()
        sessionState.value = true
    }

    fun writeFcmToken(token: String) {
        prefs.edit().putString(KEY_FCM_TOKEN, token).apply()
    }

    fun readFcmToken(): String? = prefs.getString(KEY_FCM_TOKEN, null)

    fun markNotificationPermissionPrompted() {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_PROMPTED, true).apply()
    }

    fun wasNotificationPermissionPrompted(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS_PROMPTED, false)

    override fun readToken(): String? = prefs.getString(KEY_TOKEN, null)

    override fun clear() {
        prefs.edit().clear().apply()
        sessionState.value = false
    }

    fun observeSession(): StateFlow<Boolean> = sessionState.asStateFlow()

    companion object {
        private const val PREFS_NAME = "secure_session"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_FCM_TOKEN = "fcm_token"
        private const val KEY_NOTIFICATIONS_PROMPTED = "notifications_prompted"
    }
}
