package org.ichoose.app.feature.billing

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent

enum class LaunchResult {
    Success,
    Failed,
}

interface PaymentLauncher {
    fun launchVenmo(url: String): LaunchResult
    fun launchHosted(url: String): LaunchResult
}

class AndroidPaymentLauncher(
    private val context: Context,
) : PaymentLauncher {
    override fun launchVenmo(url: String): LaunchResult {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchIntent(intent)
    }

    override fun launchHosted(url: String): LaunchResult {
        return try {
            val customTabsIntent = CustomTabsIntent.Builder().build()
            customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            customTabsIntent.launchUrl(context, Uri.parse(url))
            LaunchResult.Success
        } catch (_: Throwable) {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launchIntent(browserIntent)
        }
    }

    private fun launchIntent(intent: Intent): LaunchResult {
        return try {
            context.startActivity(intent)
            LaunchResult.Success
        } catch (_: ActivityNotFoundException) {
            LaunchResult.Failed
        } catch (_: SecurityException) {
            LaunchResult.Failed
        }
    }
}
