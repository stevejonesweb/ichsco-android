package org.ichoose.app.feature.messaging

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLifecycleOwner
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.ichoose.app.app.MobileRepository
import org.ichoose.app.core.design.components.BadgeVariant
import org.ichoose.app.core.design.components.ButtonVariant
import org.ichoose.app.core.design.components.IchscoBadge
import org.ichoose.app.core.design.components.IchscoButton
import org.ichoose.app.core.design.components.IchscoStatusBanner
import org.ichoose.app.core.design.components.IchscoTextField
import org.ichoose.app.core.design.tokens.ColorTokens
import org.ichoose.app.core.design.tokens.ShapeTokens
import org.ichoose.app.core.design.tokens.SpacingTokens
import org.ichoose.app.core.model.MessagingConversation
import org.ichoose.app.core.model.MessagingUserOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagingScreen(
    repository: MobileRepository,
    onOpenConversation: (Long, String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val conversations = remember { mutableStateListOf<MessagingConversation>() }
    val allConversations = remember { mutableStateListOf<MessagingConversation>() }
    val knownUsers = remember { mutableStateListOf<MessagingUserOption>() }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var isRefreshing by remember { mutableStateOf(false) }
    var showDirectDialog by remember { mutableStateOf(false) }
    var currentUserId by remember { mutableStateOf<Long?>(null) }
    var currentUserFullName by remember { mutableStateOf<String?>(null) }
    var hasHandledInitialResume by remember { mutableStateOf(false) }

    suspend fun refreshInbox(showPullIndicator: Boolean = true) {
        if (isRefreshing) return
        if (showPullIndicator) {
            isRefreshing = true
        }

        repository.conversations(limit = 50)
            .onSuccess { loaded ->
                val normalized = loaded.map { conversation ->
                    normalizeUnreadForOwnLatestMessage(
                        conversation = conversation,
                        currentUserFullName = currentUserFullName,
                    )
                }
                knownUsers.clear()
                knownUsers.addAll(
                    normalized
                        .flatMap { conversation -> conversation.participants }
                        .associateBy { participant -> participant.id }
                        .values
                        .map { participant -> MessagingUserOption(id = participant.id, fullName = participant.fullName) }
                        .sortedBy { user -> user.fullName.lowercase() },
                )
                val directConversations = normalized.filter { it.isDirectConversation() }
                allConversations.clear()
                allConversations.addAll(directConversations.sortedByDescending { it.lastMessageAt ?: it.latestSentAt ?: "" })
                applyConversationFilter(query, allConversations, conversations)
                statusMessage = null
            }
            .onFailure {
                statusMessage = it.message ?: "Failed to load inbox."
            }
        if (showPullIndicator) {
            isRefreshing = false
        }
    }

    fun markAllRead() {
        val unread = allConversations.filter { it.unreadCount > 0 }
        if (unread.isEmpty()) {
            statusMessage = "Inbox already caught up."
            return
        }
        scope.launch {
            unread.forEach { conversation ->
                repository.markConversationRead(conversation.id)
            }
            val updated = allConversations.map { conversation ->
                if (conversation.unreadCount > 0) conversation.copy(unreadCount = 0) else conversation
            }
            allConversations.clear()
            allConversations.addAll(updated)
            applyConversationFilter(query, allConversations, conversations)
            statusMessage = "Marked ${unread.size} conversation(s) as read."
        }
    }

    LaunchedEffect(Unit) {
        refreshInbox(showPullIndicator = false)
        repository.profileData()
            .onSuccess { profile ->
                currentUserId = profile.identity.id
                currentUserFullName = profile.identity.fullName
            }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000)
            refreshInbox()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (!hasHandledInitialResume) {
                    hasHandledInitialResume = true
                } else {
                    scope.launch { refreshInbox() }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
                    ),
                ),
            )
            .padding(SpacingTokens.Lg),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Messages",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { showDirectDialog = true },
                shape = ShapeTokens.Md,
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.size(SpacingTokens.Xs))
                Text("New")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    applyConversationFilter(query, allConversations, conversations)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = ShapeTokens.Md,
                singleLine = true,
                leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search people or messages") },
            )
        }

        statusMessage?.let {
            IchscoStatusBanner(message = it, variant = BadgeVariant.Warning)
        }

        PullToRefreshBox(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            isRefreshing = isRefreshing,
            onRefresh = { scope.launch { refreshInbox() } },
        ) {
            val unreadCount = allConversations.count { it.unreadCount > 0 }
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md),
            ) {
                if (unreadCount > 0) {
                    InboxSummaryCard(
                        unreadCount = unreadCount,
                        onMarkAllRead = { markAllRead() },
                    )
                }

                if (conversations.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.surface, ShapeTokens.Lg)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.26f), ShapeTokens.Lg)
                            .padding(SpacingTokens.Xl),
                        verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MailOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (query.isBlank()) {
                                "No direct messages yet. Start a direct chat."
                            } else {
                                "No conversations matched your search."
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        IchscoButton(
                            text = "New message",
                            onClick = { showDirectDialog = true },
                            variant = ButtonVariant.Secondary,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
                        contentPadding = PaddingValues(bottom = SpacingTokens.Xl),
                    ) {
                        items(conversations, key = { it.id }) { conversation ->
                            ConversationRow(
                                conversation = conversation,
                                currentUserId = currentUserId,
                                currentUserFullName = currentUserFullName,
                                onOpenConversation = onOpenConversation,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDirectDialog) {
        DirectConversationDialog(
            knownUsers = knownUsers,
            onSearchUsers = { query ->
                repository.searchMessagingUsers(query)
            },
            onDismiss = { showDirectDialog = false },
            onCreate = { user ->
                showDirectDialog = false
                statusMessage = null
                scope.launch {
                    repository.startDirectConversation(user.id)
                        .onSuccess { onOpenConversation(it, user.fullName) }
                        .onFailure { statusMessage = it.message ?: "Failed to start direct conversation." }
                }
            },
        )
    }
}

@Composable
private fun ConversationRow(
    conversation: MessagingConversation,
    currentUserId: Long?,
    currentUserFullName: String?,
    onOpenConversation: (Long, String?) -> Unit,
) {
    val title = conversation.otherParticipantName(currentUserId) ?: conversation.name
    val senderLabel = when {
        conversation.latestSenderName.equals("You", ignoreCase = true) -> "You"
        !currentUserFullName.isNullOrBlank() &&
            conversation.latestSenderName.equals(currentUserFullName, ignoreCase = true) -> "You"
        else -> conversation.latestSenderName ?: "No recent message"
    }
    val subtitle = buildString {
        append(senderLabel)
        conversation.latestMessagePreview?.let {
            append(": ")
            append(it)
        }
    }
    val tone = avatarTone(title)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, ShapeTokens.Lg)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), ShapeTokens.Lg)
            .clickable { onOpenConversation(conversation.id, title) }
            .padding(SpacingTokens.Md),
        horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(tone.first, ShapeTokens.Sm),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = tone.second,
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.Xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (conversation.unreadCount > 0) {
                    IchscoBadge(text = "${conversation.unreadCount} new", variant = BadgeVariant.Danger)
                    Spacer(modifier = Modifier.size(SpacingTokens.Xs))
                }
                Text(
                    text = formatConversationTimestamp(conversation.latestSentAt ?: conversation.lastMessageAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (conversation.unreadCount > 0) {
                    Spacer(modifier = Modifier.size(SpacingTokens.Sm))
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(ColorTokens.BrandPrimary, ShapeTokens.Pill),
                    )
                }
            }
        }
    }
}

@Composable
private fun InboxSummaryCard(
    unreadCount: Int,
    onMarkAllRead: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, ShapeTokens.Lg)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.26f), ShapeTokens.Lg)
            .padding(horizontal = SpacingTokens.Lg, vertical = SpacingTokens.Md),
        horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Inbox",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (unreadCount == 1) {
                    "1 conversation has unread messages"
                } else {
                    "$unreadCount conversations have unread messages"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(
            onClick = onMarkAllRead,
            shape = ShapeTokens.Md,
            enabled = unreadCount > 0,
        ) {
            Text("Mark all read")
        }
    }
}

@Composable
private fun DirectConversationDialog(
    knownUsers: List<MessagingUserOption>,
    onSearchUsers: suspend (String) -> Result<List<MessagingUserOption>>,
    onDismiss: () -> Unit,
    onCreate: (MessagingUserOption) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val results = remember { mutableStateListOf<MessagingUserOption>() }
    var selectedUserId by remember { mutableStateOf<Long?>(null) }
    var loading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(knownUsers) {
        if (query.isBlank()) {
            results.clear()
            results.addAll(knownUsers.take(20))
        }
    }

    LaunchedEffect(query) {
        val normalized = query.trim()
        errorText = null
        loading = true
        val localMatches = knownUsers.filter {
            it.fullName.contains(normalized, ignoreCase = true)
        }
        val remoteMatches = if (normalized.length >= 2) {
            onSearchUsers(normalized).getOrElse {
                errorText = it.message ?: "Unable to search members right now."
                emptyList()
            }
        } else {
            emptyList()
        }
        results.clear()
        results.addAll((localMatches + remoteMatches).distinctBy { it.id }.sortedBy { it.fullName.lowercase() })
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start Direct Message") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                IchscoTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        errorText = null
                    },
                    label = "Search by first or last name",
                )
                if (loading) {
                    Text("Searching...", style = MaterialTheme.typography.bodyMedium)
                }
                if (results.isEmpty() && query.length >= 2) {
                    Text("No members found.", style = MaterialTheme.typography.bodyMedium)
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = SpacingTokens.Xs),
                    verticalArrangement = Arrangement.spacedBy(SpacingTokens.Xs),
                ) {
                    items(results.take(10), key = { it.id }) { user ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedUserId = user.id }
                                .padding(vertical = SpacingTokens.Xs),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(user.fullName, style = MaterialTheme.typography.bodyMedium)
                            Checkbox(
                                checked = selectedUserId == user.id,
                                onCheckedChange = {
                                    selectedUserId = if (it) user.id else null
                                },
                            )
                        }
                    }
                }
                errorText?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val selected = results.firstOrNull { it.id == selectedUserId }
                if (selected == null) {
                    errorText = "Select a member to continue."
                } else {
                    onCreate(selected)
                }
            }) { Text("Start Chat") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun applyConversationFilter(
    query: String,
    source: List<MessagingConversation>,
    target: MutableList<MessagingConversation>,
) {
    val normalized = query.trim().lowercase()
    val filtered = if (normalized.isBlank()) {
        source
    } else {
        source.filter { conversation ->
            conversation.name.lowercase().contains(normalized) ||
                conversation.latestMessagePreview.orEmpty().lowercase().contains(normalized) ||
                conversation.latestSenderName.orEmpty().lowercase().contains(normalized)
        }
    }

    target.clear()
    target.addAll(filtered)
}

private fun MessagingConversation.isDirectConversation(): Boolean = type.equals("direct", ignoreCase = true)

private fun normalizeUnreadForOwnLatestMessage(
    conversation: MessagingConversation,
    currentUserFullName: String?,
): MessagingConversation {
    if (conversation.unreadCount <= 0) return conversation
    val sender = conversation.latestSenderName?.trim().orEmpty()
    val ownName = currentUserFullName?.trim().orEmpty()
    val fromMe = sender.equals("You", ignoreCase = true) ||
        (ownName.isNotBlank() && sender.equals(ownName, ignoreCase = true))
    return if (fromMe) conversation.copy(unreadCount = 0) else conversation
}

private fun MessagingConversation.otherParticipantName(currentUserId: Long?): String? {
    if (!isDirectConversation()) return null
    if (participants.isEmpty()) return null
    if (participants.size == 1) return participants.firstOrNull()?.fullName
    return if (currentUserId != null) {
        participants.firstOrNull { it.id != currentUserId }?.fullName ?: participants.firstOrNull()?.fullName
    } else {
        participants.firstOrNull()?.fullName
    }
}

private fun formatConversationTimestamp(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return runCatching {
        val instant = Instant.parse(raw)
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val messageDate = instant.atZone(zone).toLocalDate()
        val today = LocalDate.now(zone)

        if (messageDate == today) {
            val minutes = ChronoUnit.MINUTES.between(instant, now).coerceAtLeast(0)
            when {
                minutes < 1 -> "just now"
                minutes < 60 -> if (minutes == 1L) "1 minute ago" else "$minutes minutes ago"
                else -> {
                    val hours = ChronoUnit.HOURS.between(instant, now).coerceAtLeast(0)
                    if (hours == 1L) "1 hour ago" else "$hours hours ago"
                }
            }
        } else {
            DateTimeFormatter.ofPattern("MMM d, h:mm a")
                .withZone(zone)
                .format(instant)
        }
    }.getOrElse { raw }
}

private fun avatarTone(name: String): Pair<Color, Color> {
    val tones = listOf(
        Color(0xFFFFE7DA) to Color(0xFFB94713),
        Color(0xFFEAF2FF) to Color(0xFF2957A5),
        Color(0xFFE8F8EF) to Color(0xFF1F7A43),
        Color(0xFFF2ECFF) to Color(0xFF6443A7),
        Color(0xFFFFEEF2) to Color(0xFFAB2F54),
    )
    val rawHash = name.lowercase().hashCode()
    val index = (if (rawHash == Int.MIN_VALUE) 0 else kotlin.math.abs(rawHash)) % tones.size
    return tones[index]
}
