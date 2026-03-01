package org.ichoose.app.feature.messaging

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import org.ichoose.app.app.MobileRepository
import org.ichoose.app.core.design.components.BadgeVariant
import org.ichoose.app.core.design.components.IchscoBadge
import org.ichoose.app.core.design.components.IchscoStatusBanner
import org.ichoose.app.core.design.tokens.ColorTokens
import org.ichoose.app.core.design.tokens.ShapeTokens
import org.ichoose.app.core.design.tokens.SpacingTokens
import org.ichoose.app.core.model.MessagingConversation
import org.ichoose.app.core.model.MessagingMessage

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessagingThreadScreen(
    repository: MobileRepository,
    conversationId: Long,
    conversationTitle: String? = null,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val messages = remember { mutableStateListOf<MessagingMessage>() }
    var composeText by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    var resolvedTitle by remember { mutableStateOf(conversationTitle?.takeIf { it.isNotBlank() }) }
    var currentUserId by remember { mutableStateOf<Long?>(null) }
    var selectedMessage by remember { mutableStateOf<MessagingMessage?>(null) }
    var editMessageDraft by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDeleteThreadConfirm by remember { mutableStateOf(false) }
    val nowEpochSeconds = remember { mutableStateOf(Instant.now().epochSecond) }
    val listState = rememberLazyListState()
    var previousMessageCount by remember { mutableStateOf(0) }

    fun sendCurrentMessage() {
        val body = composeText.trim()
        if (body.isBlank()) return
        composeText = ""
        scope.launch {
            repository.sendMessage(conversationId, body)
                .onSuccess {
                    messages.add(it)
                    statusMessage = null
                    repository.markConversationRead(conversationId)
                }
                .onFailure {
                    statusMessage = it.message ?: "Failed to send message."
                    composeText = body
                }
        }
    }

    suspend fun refreshThread() {
        if (isRefreshing) return
        isRefreshing = true
        repository.conversationMessages(conversationId = conversationId)
            .onSuccess {
                val merged = mergeThreadMessages(messages, it)
                messages.clear()
                messages.addAll(merged)
                statusMessage = null
            }
            .onFailure {
                statusMessage = it.message ?: "Failed to load messages."
            }
        repository.markConversationRead(conversationId)
        isRefreshing = false
    }

    suspend fun resolveTitleIfNeeded() {
        val profile = repository.profileData().getOrNull() ?: return
        currentUserId = profile.identity.id
        if (!resolvedTitle.isNullOrBlank()) return
        val loaded = repository.conversations(limit = 100).getOrNull() ?: return
        val conversation = loaded.firstOrNull { it.id == conversationId } ?: return
        resolvedTitle = conversation.otherParticipantName(profile.identity.id)
            ?: conversation.name.takeIf { it.isNotBlank() && !it.startsWith("Conversation #") }
    }

    LaunchedEffect(conversationId) {
        resolveTitleIfNeeded()
        refreshThread()
    }

    LaunchedEffect(conversationId) {
        while (true) {
            delay(10_000)
            refreshThread()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            nowEpochSeconds.value = Instant.now().epochSecond
        }
    }

    LaunchedEffect(messages.size) {
        val currentCount = messages.size
        if (currentCount > previousMessageCount && currentCount > 0) {
            listState.animateScrollToItem(currentCount - 1)
        }
        previousMessageCount = currentCount
    }

    DisposableEffect(lifecycleOwner, conversationId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { refreshThread() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        containerColor = ColorTokens.Neutral100,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ColorTokens.Neutral100)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    .padding(horizontal = SpacingTokens.Md, vertical = SpacingTokens.Md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onBack) {
                        Text("Back", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { showDeleteThreadConfirm = true }) {
                        Text(
                            text = "Delete",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Text(
                    text = resolvedTitle?.takeIf { it.isNotBlank() } ?: "Conversation #$conversationId",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(androidx.compose.ui.Alignment.Center),
                )
            }
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ColorTokens.Neutral100)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    .imePadding()
                    .padding(horizontal = SpacingTokens.Md, vertical = SpacingTokens.Sm),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
            ) {
                OutlinedTextField(
                    value = composeText,
                    onValueChange = { composeText = it },
                    placeholder = { Text("Write a message") },
                    modifier = Modifier.weight(1f),
                    shape = ShapeTokens.Pill,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    ),
                )
                Button(
                    onClick = { sendCurrentMessage() },
                    enabled = composeText.isNotBlank(),
                    shape = ShapeTokens.Pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.widthIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = SpacingTokens.Md, vertical = SpacingTokens.Md),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
        ) {
            statusMessage?.let {
                IchscoStatusBanner(message = it, variant = BadgeVariant.Warning)
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
            ) {
                items(messages, key = { "${it.id}-${it.sentAt}" }) { message ->
                    MessageRow(
                        message = message,
                        currentUserId = currentUserId,
                        nowEpochSeconds = nowEpochSeconds.value,
                        onUndoDelete = {
                            scope.launch {
                                repository.restoreMessage(
                                    conversationId = conversationId,
                                    messageId = message.id,
                                ).onSuccess {
                                    refreshThread()
                                    statusMessage = null
                                }.onFailure {
                                    statusMessage = it.message ?: "Unable to undo deletion."
                                }
                            }
                        },
                        onOpenActions = {
                            selectedMessage = message
                        },
                    )
                }
            }
        }
    }

    selectedMessage?.let { target ->
        val canManage = (currentUserId != null && target.senderId == currentUserId) ||
            target.senderName.equals("You", ignoreCase = true)
        val isDeleted = target.isDeleted || target.content.trim().equals("Message deleted.", ignoreCase = true)
        if (!canManage || isDeleted) {
            selectedMessage = null
        } else if (!showEditDialog && !showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { selectedMessage = null },
                title = { Text("Message actions") },
                text = { Text("Choose an action for this message.") },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteConfirm = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            editMessageDraft = target.content
                            showEditDialog = true
                        },
                    ) { Text("Edit") }
                },
            )
        }
    }

    if (showEditDialog) {
        val target = selectedMessage
        AlertDialog(
            onDismissRequest = {
                showEditDialog = false
                selectedMessage = null
            },
            title = { Text("Edit message") },
            text = {
                OutlinedTextField(
                    value = editMessageDraft,
                    onValueChange = { editMessageDraft = it },
                    placeholder = { Text("Update your message") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val message = target ?: return@TextButton
                        val updatedText = editMessageDraft.trim()
                        if (updatedText.isBlank()) {
                            statusMessage = "Message cannot be empty."
                            return@TextButton
                        }
                        showEditDialog = false
                        selectedMessage = null
                        scope.launch {
                            repository.updateMessage(
                                conversationId = conversationId,
                                messageId = message.id,
                                content = updatedText,
                            ).onSuccess { updated ->
                                val idx = messages.indexOfFirst { it.id == message.id }
                                if (idx >= 0) {
                                    messages[idx] = updated
                                } else {
                                    messages.add(updated)
                                }
                                statusMessage = null
                            }.onFailure {
                                statusMessage = it.message ?: "Failed to edit message."
                            }
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showEditDialog = false
                        selectedMessage = null
                    },
                ) { Text("Cancel") }
            },
        )
    }

    if (showDeleteConfirm) {
        val target = selectedMessage
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirm = false
                selectedMessage = null
            },
            title = { Text("Delete message?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val message = target ?: return@TextButton
                        showDeleteConfirm = false
                        selectedMessage = null
                        scope.launch {
                            repository.deleteMessage(
                                conversationId = conversationId,
                                messageId = message.id,
                            ).onSuccess {
                                refreshThread()
                                statusMessage = null
                            }.onFailure {
                                statusMessage = it.message ?: "Failed to delete message."
                            }
                        }
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        selectedMessage = null
                    },
                ) { Text("Cancel") }
            },
        )
    }

    if (showDeleteThreadConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteThreadConfirm = false },
            title = { Text("Delete thread?") },
            text = { Text("This removes the thread for you only. Other participants will still have it.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteThreadConfirm = false
                        scope.launch {
                            repository.deleteConversation(conversationId)
                                .onSuccess {
                                    statusMessage = null
                                    onBack()
                                }
                                .onFailure {
                                    statusMessage = it.message ?: "Failed to delete thread."
                                }
                        }
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteThreadConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun MessageRow(
    message: MessagingMessage,
    currentUserId: Long?,
    nowEpochSeconds: Long,
    onUndoDelete: () -> Unit,
    onOpenActions: () -> Unit,
) {
    val isMine = (currentUserId != null && message.senderId == currentUserId) ||
        message.senderName.equals("You", ignoreCase = true)
    val isDeleted = message.isDeleted ||
        message.content.trim().equals("Message deleted.", ignoreCase = true) ||
        message.content.trim().equals("This message was deleted", ignoreCase = true)
    val deletedDisplayText = "Message deleted."
    val undoRemainingSeconds = message.deletedAt?.let { deletedAtRaw ->
        runCatching {
            val deletedEpoch = Instant.parse(deletedAtRaw).epochSecond
            (30L - (nowEpochSeconds - deletedEpoch)).coerceAtLeast(0L)
        }.getOrNull()
    } ?: 0L
    val canUndo = isMine && isDeleted && undoRemainingSeconds > 0
    val sender = message.senderName.ifBlank { "Unknown" }
    val bubbleColor = when {
        isDeleted -> Color(0xFFF1F5F9)
        isMine -> MaterialTheme.colorScheme.primary
        else -> Color(0xFFE2E8F0)
    }
    val textColor = when {
        isDeleted -> MaterialTheme.colorScheme.onSurfaceVariant
        isMine -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 300.dp),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.Xs),
            horizontalAlignment = if (isMine) androidx.compose.ui.Alignment.End else androidx.compose.ui.Alignment.Start,
        ) {
            Text(
                text = if (isMine) "You" else sender,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
            if (isDeleted) {
                Row(
                    modifier = Modifier.wrapContentWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(
                        text = deletedDisplayText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                        fontStyle = FontStyle.Italic,
                    )
                    if (canUndo) {
                        TextButton(
                            onClick = onUndoDelete,
                            modifier = Modifier.padding(0.dp),
                        ) {
                            Text("Undo (${undoRemainingSeconds}s)")
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = bubbleColor,
                            shape = if (isMine) {
                                androidx.compose.foundation.shape.RoundedCornerShape(
                                    topStart = 22.dp,
                                    topEnd = 22.dp,
                                    bottomStart = 22.dp,
                                    bottomEnd = 8.dp,
                                )
                            } else {
                                androidx.compose.foundation.shape.RoundedCornerShape(
                                    topStart = 22.dp,
                                    topEnd = 22.dp,
                                    bottomStart = 8.dp,
                                    bottomEnd = 22.dp,
                                )
                            },
                        )
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { if (isMine) onOpenActions() },
                        )
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                    )
                }
            }
            Text(
                text = formatThreadTimestamp(message.sentAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isMine && message.isReadByMe && !isDeleted) {
                IchscoBadge(text = "Read", variant = BadgeVariant.Success)
            }
        }
    }
}

private fun mergeThreadMessages(
    existing: List<MessagingMessage>,
    incoming: List<MessagingMessage>,
): List<MessagingMessage> {
    val messageOrder = compareBy<MessagingMessage>({ it.sortEpochSecond() }).thenBy { it.id }
    if (existing.isEmpty()) return incoming.sortedWith(messageOrder)
    if (incoming.isEmpty()) return existing.sortedWith(messageOrder)

    val byId = LinkedHashMap<Long, MessagingMessage>()
    val bySemantic = LinkedHashMap<String, MessagingMessage>()

    (existing + incoming).forEach { message ->
        val id = message.id
        if (id > 0) {
            val semanticKey = message.semanticKey()
            val optimistic = bySemantic[semanticKey]
            if (optimistic != null && optimistic.id <= 0) {
                bySemantic.remove(semanticKey)
            }
            byId[id] = message
        } else {
            val semanticKey = message.semanticKey()
            if (semanticKey !in bySemantic && byId.values.none { it.semanticKey() == semanticKey }) {
                bySemantic[semanticKey] = message
            }
        }
    }

    return (byId.values + bySemantic.values)
        .sortedWith(messageOrder)
}

private fun MessagingMessage.semanticKey(): String =
    "${senderId ?: -1}|${content.trim()}|${sortEpochSecond()}"

private fun MessagingMessage.sortEpochSecond(): Long =
    runCatching { Instant.parse(sentAt).epochSecond }.getOrElse { Long.MAX_VALUE }

private fun MessagingConversation.otherParticipantName(currentUserId: Long?): String? {
    if (!type.equals("direct", ignoreCase = true) || participants.isEmpty()) return null
    return if (currentUserId != null) {
        participants.firstOrNull { it.id != currentUserId }?.fullName ?: participants.firstOrNull()?.fullName
    } else {
        participants.firstOrNull()?.fullName
    }
}

private fun formatThreadTimestamp(raw: String?): String {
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
