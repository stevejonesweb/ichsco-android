package org.ichoose.app.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.ichoose.app.app.MobileRepository
import org.ichoose.app.core.design.components.BadgeVariant
import org.ichoose.app.core.design.components.IchscoBadge
import org.ichoose.app.core.design.components.IchscoCard
import org.ichoose.app.core.design.components.IchscoEmptyState
import org.ichoose.app.core.design.components.IchscoStatusBanner
import org.ichoose.app.core.design.tokens.SpacingTokens
import org.ichoose.app.core.model.MobileNotification

@Composable
fun NotificationsScreen(
    repository: MobileRepository,
    onOpenDeepLink: (String) -> Unit,
    onUnreadCountChanged: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val notifications = remember { mutableStateListOf<MobileNotification>() }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var showUnreadOnly by remember { mutableStateOf(true) }
    var hasMore by remember { mutableStateOf(false) }
    var nextCursor by remember { mutableStateOf<Long?>(null) }
    val pageSize = 20

    suspend fun refreshAlerts() {
        if (isRefreshing) return
        isRefreshing = true
        repository.notificationsPage(cursor = null, limit = pageSize)
            .onSuccess { page ->
                notifications.clear()
                notifications.addAll(page.items)
                hasMore = page.meta.hasMore
                nextCursor = page.meta.cursor
                statusMessage = null
            }
            .onFailure {
                statusMessage = it.message ?: "Failed to refresh alerts."
                val cached = repository.notificationCache()
                notifications.clear()
                notifications.addAll(cached)
                hasMore = false
                nextCursor = null
            }
        onUnreadCountChanged(notifications.count { !it.isRead })
        isRefreshing = false
    }

    suspend fun loadMoreAlerts() {
        val cursor = nextCursor ?: return
        if (isLoadingMore || !hasMore) return
        isLoadingMore = true
        repository.notificationsPage(cursor = cursor, limit = pageSize)
            .onSuccess { page ->
                val existingIds = notifications.map { it.id }.toSet()
                val newItems = page.items.filterNot { existingIds.contains(it.id) }
                notifications.addAll(newItems)
                hasMore = page.meta.hasMore
                nextCursor = page.meta.cursor
            }
            .onFailure {
                statusMessage = it.message ?: "Failed to load more alerts."
            }
        onUnreadCountChanged(notifications.count { !it.isRead })
        isLoadingMore = false
    }

    LaunchedEffect(Unit) {
        refreshAlerts()
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000)
            refreshAlerts()
        }
    }

    val displayed = if (showUnreadOnly) notifications.filter { !it.isRead } else notifications
    val unreadCount = notifications.count { !it.isRead }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = SpacingTokens.Lg),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
    ) {
        Text(
            text = "Alerts",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = SpacingTokens.Lg),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
            OutlinedButton(
                onClick = { showUnreadOnly = !showUnreadOnly },
            ) {
                Text(if (showUnreadOnly) "Showing Unread" else "Showing All")
            }
            OutlinedButton(
                onClick = { scope.launch { refreshAlerts() } },
                enabled = !isRefreshing,
            ) {
                Text(if (isRefreshing) "Refreshing..." else "Refresh")
            }
            Button(
                onClick = {
                    scope.launch {
                        repository.markAllNotificationsRead()
                            .onFailure { statusMessage = it.message ?: "Failed to mark all read." }
                        refreshAlerts()
                    }
                },
                enabled = unreadCount > 0,
            ) {
                Text("Mark All Read")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (showUnreadOnly) "Unread alerts" else "All alerts",
                style = MaterialTheme.typography.titleMedium,
            )
            if (unreadCount > 0) {
                IchscoBadge(text = "$unreadCount unread", variant = BadgeVariant.Warning)
            }
        }

        statusMessage?.let {
            IchscoStatusBanner(message = it, variant = BadgeVariant.Warning)
        }

        if (displayed.isEmpty()) {
            IchscoEmptyState(
                title = "No notifications",
                message = if (showUnreadOnly) "You're all caught up." else "No alerts available.",
                modifier = Modifier.weight(1f),
            )
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = SpacingTokens.Sm),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
        ) {
            items(displayed, key = { it.id }) { item ->
                NotificationRow(
                    item = item,
                    onMarkRead = {
                        scope.launch {
                            repository.postRead(item.id)
                                .onFailure { statusMessage = it.message ?: "Failed to mark alert as read." }
                            refreshAlerts()
                        }
                    },
                    onOpen = {
                        scope.launch {
                            if (!item.isRead) {
                                repository.postRead(item.id)
                            }
                            refreshAlerts()
                            if (item.deepLink.isNotBlank()) {
                                onOpenDeepLink(item.deepLink)
                            }
                        }
                    },
                )
            }
            if (hasMore) {
                item {
                    OutlinedButton(
                        onClick = { scope.launch { loadMoreAlerts() } },
                        enabled = !isLoadingMore,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (isLoadingMore) "Loading..." else "Load More")
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    item: MobileNotification,
    onMarkRead: () -> Unit,
    onOpen: () -> Unit,
) {
    IchscoCard(
        modifier = Modifier.clickable { onOpen() },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.Xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (!item.isRead) {
                    IchscoBadge(text = "New", variant = BadgeVariant.Danger)
                }
            }
            Text(item.body, style = MaterialTheme.typography.bodyMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    item.createdAt,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!item.isRead) {
                    Text(
                        text = "Mark Read",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onMarkRead() },
                    )
                }
            }
        }
    }
}
