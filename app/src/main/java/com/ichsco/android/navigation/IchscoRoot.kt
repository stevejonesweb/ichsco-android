package org.ichoose.app.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavHostController
import org.ichoose.app.app.ServiceContainer
import org.ichoose.app.core.notifications.AlertNotificationContract
import org.ichoose.app.core.design.components.BrandedTopAppBar
import org.ichoose.app.core.design.tokens.ShapeTokens
import org.ichoose.app.feature.auth.AuthScreen
import org.ichoose.app.feature.billing.AndroidPaymentLauncher
import org.ichoose.app.feature.billing.BillingScreen
import org.ichoose.app.feature.billing.InvoiceDetailScreen
import org.ichoose.app.feature.feed.FeedScreen
import org.ichoose.app.feature.feed.FeedThreadScreen
import org.ichoose.app.feature.messaging.MessagingScreen
import org.ichoose.app.feature.messaging.MessagingThreadScreen
import org.ichoose.app.feature.notifications.NotificationsScreen
import org.ichoose.app.feature.profile.ProfileScreen
import kotlinx.coroutines.delay

@Composable
fun IchscoRoot(
    container: ServiceContainer,
    deepLinkIntent: Intent? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val paymentLauncher = AndroidPaymentLauncher(context)
    val isAuthed by container.mobileRepository.observeSession().collectAsState()
    val unreadAlertsState = remember { mutableIntStateOf(0) }
    val start = if (isAuthed) Routes.Feed else Routes.Auth
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val destination = navBackStackEntry?.destination
    val topLevelRoutes = setOf(Routes.Feed, Routes.Messaging, Routes.Billing, Routes.Notifications, Routes.Profile)
    val showTopLevelChrome = isAuthed && destination?.route in topLevelRoutes

    LaunchedEffect(isAuthed) {
        if (!isAuthed) {
            navController.navigate(Routes.Auth) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(deepLinkIntent, isAuthed) {
        val intent = deepLinkIntent ?: return@LaunchedEffect
        val handled = navController.handleDeepLink(intent)
        val tappedNotificationId = intent.getStringExtra(AlertNotificationContract.EXTRA_NOTIFICATION_ID)
        if (handled && isAuthed && !tappedNotificationId.isNullOrBlank()) {
            container.mobileRepository.postRead(tappedNotificationId)
            unreadAlertsState.intValue = container.mobileRepository.notificationCache().count { !it.isRead }
        }
        if (handled) {
            onDeepLinkConsumed()
        }
    }

    LaunchedEffect(isAuthed) {
        if (!isAuthed) {
            unreadAlertsState.intValue = 0
            return@LaunchedEffect
        }

        container.mobileRepository.registerCurrentDeviceToken()
        while (isAuthed) {
            container.mobileRepository.heartbeatStoredDevice()
            container.mobileRepository.refreshNotifications()
            unreadAlertsState.intValue = container.mobileRepository.notificationCache().count { !it.isRead }
            delay(20_000)
        }
    }

    Scaffold(
        topBar = {
            if (showTopLevelChrome) {
                BrandedTopAppBar(
                    unreadAlerts = unreadAlertsState.intValue,
                    onOpenNotifications = { navController.navigateTopLevel(Routes.Notifications) },
                    onOpenProfile = { navController.navigateTopLevel(Routes.Profile) },
                )
            }
        },
        bottomBar = {
            if (showTopLevelChrome) {
                NavigationBar(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    tonalElevation = 0.dp,
                ) {
                    listOf(
                        Triple(Routes.Feed, "Feed", Icons.AutoMirrored.Filled.Article),
                        Triple(Routes.Messaging, "Messages", Icons.Filled.QuestionAnswer),
                        Triple(Routes.Billing, "Billing", Icons.Filled.CreditCard),
                    ).forEach { (route, label, icon) ->
                        val isSelected = destination?.hierarchy?.any { it.route == route } == true
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { navController.navigateTopLevel(route) },
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (isSelected) androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                                            ShapeTokens.Pill,
                                        )
                                        .padding(horizontal = 14.dp, vertical = 5.dp),
                                ) {
                                    Icon(imageVector = icon, contentDescription = label)
                                }
                            },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = start,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.Auth) {
                AuthScreen(
                    repository = container.mobileRepository,
                    onLoginSuccess = {
                        navController.navigate(Routes.Feed) {
                            popUpTo(Routes.Auth) { inclusive = true }
                        }
                    },
                    onForgotPassword = { },
                    onJoinWaitlist = { },
                )
            }
            composable(
                route = Routes.Feed,
                deepLinks = listOf(
                    navDeepLink { uriPattern = "app://feed" },
                ),
            ) {
                FeedScreen(
                    repository = container.mobileRepository,
                    onOpenThread = { postId -> navController.navigate(Routes.feedThread(postId)) },
                )
            }
            composable(
                route = Routes.FeedThreadRoute,
                arguments = listOf(navArgument("postId") { type = NavType.LongType }),
                deepLinks = listOf(
                    navDeepLink { uriPattern = "app://feed/post/{postId}" },
                ),
            ) { backStackEntry ->
                val postId = backStackEntry.arguments?.getLong("postId") ?: return@composable
                FeedThreadScreen(
                    repository = container.mobileRepository,
                    postId = postId,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.Messaging,
                deepLinks = listOf(
                    navDeepLink { uriPattern = "app://messages" },
                ),
            ) {
                MessagingScreen(
                    repository = container.mobileRepository,
                    onOpenConversation = { conversationId, title ->
                        navController.navigate(Routes.messagingThread(conversationId, title))
                    },
                )
            }
            composable(
                route = Routes.MessagingThreadRoute,
                arguments = listOf(
                    navArgument("conversationId") { type = NavType.LongType },
                    navArgument("title") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = ""
                    },
                ),
                deepLinks = listOf(
                    navDeepLink { uriPattern = "app://messages/conversation/{conversationId}" },
                ),
            ) { backStackEntry ->
                val conversationId = backStackEntry.arguments?.getLong("conversationId") ?: return@composable
                val title = backStackEntry.arguments?.getString("title")
                MessagingThreadScreen(
                    repository = container.mobileRepository,
                    conversationId = conversationId,
                    conversationTitle = title,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.Billing,
                deepLinks = listOf(
                    navDeepLink { uriPattern = "app://billing" },
                ),
            ) {
                BillingScreen(
                    repository = container.mobileRepository,
                    onPayInvoice = { invoiceId ->
                        navController.navigate(
                            Routes.billingInvoice(
                                invoiceId = invoiceId,
                                autopay = true,
                            ),
                        )
                    },
                    onOpenInvoice = { invoiceId ->
                        navController.navigate(Routes.billingInvoice(invoiceId = invoiceId))
                    },
                )
            }
            composable(
                route = Routes.BillingInvoiceRoute,
                arguments = listOf(
                    navArgument("invoiceId") { type = NavType.LongType },
                    navArgument("paymentReturn") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                    navArgument("autopay") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                ),
                deepLinks = listOf(
                    navDeepLink { uriPattern = "app://billing/invoice/{invoiceId}" },
                    navDeepLink { uriPattern = "app://billing/invoice/{invoiceId}?payment_return={paymentReturn}" },
                ),
            ) { backStackEntry ->
                val invoiceId = backStackEntry.arguments?.getLong("invoiceId") ?: return@composable
                val paymentReturn = backStackEntry.arguments?.getBoolean("paymentReturn") ?: false
                val autopay = backStackEntry.arguments?.getBoolean("autopay") ?: false
                InvoiceDetailScreen(
                    repository = container.mobileRepository,
                    invoiceId = invoiceId,
                    paymentReturn = paymentReturn,
                    autopay = autopay,
                    onBack = { navController.popBackStack() },
                    paymentLauncher = paymentLauncher,
                )
            }
            composable(
                route = Routes.Notifications,
                deepLinks = listOf(
                    navDeepLink { uriPattern = "app://notifications" },
                    navDeepLink { uriPattern = "app://notifications/{any}" },
                ),
            ) {
                NotificationsScreen(
                    repository = container.mobileRepository,
                    onOpenDeepLink = { raw ->
                        val parsed = runCatching { Uri.parse(raw) }.getOrNull()
                        if (parsed == null || !isAllowedAppDeepLink(parsed)) {
                            navController.navigate(Routes.Notifications)
                        } else {
                            runCatching { navController.navigate(parsed) }
                                .onFailure { navController.navigate(Routes.Notifications) }
                        }
                    },
                    onUnreadCountChanged = { unreadAlertsState.intValue = it },
                )
            }
            composable(Routes.Profile) {
                ProfileScreen(
                    repository = container.mobileRepository,
                    onLoggedOut = {
                        navController.navigate(Routes.Auth) {
                            popUpTo(Routes.Feed) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onLoggedOutAll = {
                        navController.navigate(Routes.Auth) {
                            popUpTo(Routes.Feed) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
        }
    }
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        launchSingleTop = true
        restoreState = true
        popUpTo(Routes.Feed) {
            saveState = true
        }
    }
}

private fun isAllowedAppDeepLink(uri: Uri): Boolean {
    if (uri.scheme != "app") return false
    return uri.host in setOf("feed", "messages", "billing", "notifications")
}
