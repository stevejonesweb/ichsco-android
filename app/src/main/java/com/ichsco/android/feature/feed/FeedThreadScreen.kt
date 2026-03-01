package org.ichoose.app.feature.feed

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import org.ichoose.app.BuildConfig
import org.ichoose.app.app.MobileRepository
import org.ichoose.app.core.design.components.BadgeVariant
import org.ichoose.app.core.design.components.ButtonVariant
import org.ichoose.app.core.design.components.IchscoButton
import org.ichoose.app.core.design.components.IchscoCard
import org.ichoose.app.core.design.components.IchscoStatusBanner
import org.ichoose.app.core.design.components.IchscoTextField
import org.ichoose.app.core.design.tokens.SpacingTokens
import org.ichoose.app.core.design.tokens.ShapeTokens
import org.ichoose.app.core.media.UploadAttachment
import org.ichoose.app.core.model.FeedComment
import org.ichoose.app.core.util.ImageUploadPolicy
import kotlinx.coroutines.launch

@Composable
fun FeedThreadScreen(
    repository: MobileRepository,
    postId: Long,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val comments = remember { mutableStateListOf<FeedComment>() }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var cursor by remember { mutableStateOf<Long?>(null) }
    var hasMore by remember { mutableStateOf(false) }
    var updatedAfter by remember { mutableStateOf<String?>(null) }
    var composerText by remember { mutableStateOf("") }
    val composerAttachments = remember { mutableStateListOf<UploadAttachment>() }
    var replyToId by remember { mutableStateOf<Long?>(null) }
    var editingCommentId by remember { mutableStateOf<Long?>(null) }
    var editingCommentText by remember { mutableStateOf("") }
    val featureFlags by repository.observeFeatureFlags().collectAsState()
    val attachmentsEnabled = featureFlags["community_feed_image_uploads"] != false
    val commentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = ImageUploadPolicy.maxCommentImages),
    ) { uris ->
        val selected = repository.toUploadAttachments(uris)
            .distinctBy { it.uriString }
            .take(ImageUploadPolicy.maxCommentImages)
        composerAttachments.clear()
        composerAttachments.addAll(selected)
    }

    suspend fun load(reset: Boolean) {
        if (reset) {
            loading = true
            error = null
        } else {
            loadingMore = true
        }
        repository.comments(
            postId = postId,
            limit = 25,
            cursor = if (reset) null else cursor,
            updatedAfter = if (reset) null else updatedAfter,
        ).onSuccess { page ->
            if (reset) comments.clear()
            comments.addAll(page.items)
            cursor = page.meta.cursor
            hasMore = page.meta.hasMore
            updatedAfter = page.meta.updatedAfter ?: updatedAfter
        }.onFailure {
            error = it.message ?: "Unable to load comments."
        }
        loading = false
        loadingMore = false
    }

    LaunchedEffect(postId) {
        repository.refreshBootstrapFeatures()
        load(reset = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = SpacingTokens.Lg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = SpacingTokens.Lg, bottom = SpacingTokens.Sm),
            horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Thread", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = SpacingTokens.Sm))
        }

        if (error != null) {
            IchscoStatusBanner(
                message = error ?: "Unexpected error.",
                variant = BadgeVariant.Danger,
                modifier = Modifier.padding(bottom = SpacingTokens.Sm),
            )
        }

        IchscoCard(modifier = Modifier.padding(bottom = SpacingTokens.Sm)) {
            Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                Text(
                    text = if (replyToId == null) "Add a comment" else "Replying to #$replyToId",
                    style = MaterialTheme.typography.titleMedium,
                )
                IchscoTextField(
                    value = composerText,
                    onValueChange = { composerText = it },
                    label = "Write your message",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
                ) {
                    if (attachmentsEnabled) {
                        IchscoButton(
                            text = "Add Photos",
                            onClick = {
                                commentPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier.weight(1f),
                            variant = ButtonVariant.Secondary,
                        )
                    }
                    IchscoButton(
                        text = if (submitting) "Sending..." else "Send",
                        onClick = {
                            if (composerText.isBlank() && composerAttachments.isEmpty()) return@IchscoButton
                            scope.launch {
                                submitting = true
                                repository.createComment(
                                    postId = postId,
                                    content = composerText.trim(),
                                    replyToId = replyToId,
                                    attachments = composerAttachments.toList(),
                                )
                                    .onSuccess {
                                        composerText = ""
                                        composerAttachments.clear()
                                        replyToId = null
                                        load(reset = true)
                                    }
                                    .onFailure { error = it.message ?: "Unable to send comment." }
                                submitting = false
                            }
                        },
                        enabled = (composerText.isNotBlank() || composerAttachments.isNotEmpty()) && !submitting,
                        modifier = Modifier.weight(1f),
                    )
                    if (replyToId != null) {
                        IchscoButton(
                            text = "Cancel Reply",
                            onClick = { replyToId = null },
                            modifier = Modifier.weight(1f),
                            variant = ButtonVariant.Secondary,
                        )
                    }
                }
                if (attachmentsEnabled && composerAttachments.isNotEmpty()) {
                    SelectedCommentAttachmentStrip(
                        attachments = composerAttachments,
                        onRemoveAttachment = { uriString ->
                            composerAttachments.removeAll { it.uriString == uriString }
                        },
                    )
                }
            }
        }

        if (loading && comments.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                repeat(3) {
                    IchscoCard { Text("Loading comment...", style = MaterialTheme.typography.bodyMedium) }
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
        ) {
            items(comments, key = { it.id }) { comment ->
                CommentCard(
                    comment = comment,
                    indentLevel = 0,
                    editingCommentId = editingCommentId,
                    editingText = editingCommentText,
                    onEditingTextChange = { editingCommentText = it },
                    onStartEdit = { id, text ->
                        editingCommentId = id
                        editingCommentText = text
                    },
                    onSaveEdit = { id ->
                        scope.launch {
                            repository.updateComment(id, editingCommentText.trim())
                                .onSuccess {
                                    editingCommentId = null
                                    editingCommentText = ""
                                    load(reset = true)
                                }
                                .onFailure { error = it.message ?: "Unable to update comment." }
                        }
                    },
                    onCancelEdit = {
                        editingCommentId = null
                        editingCommentText = ""
                    },
                    onReply = { id -> replyToId = id },
                    onLike = { id, likedByMe ->
                        scope.launch {
                            val result = if (likedByMe) repository.unlikeComment(id) else repository.likeComment(id)
                            result.onFailure { error = it.message ?: "Unable to update like." }
                            load(reset = true)
                        }
                    },
                    onDelete = { id ->
                        scope.launch {
                            repository.deleteComment(id)
                                .onSuccess { load(reset = true) }
                                .onFailure { error = it.message ?: "Unable to delete comment." }
                        }
                    },
                )
            }
            item {
                if (hasMore) {
                    IchscoButton(
                        text = if (loadingMore) "Loading..." else "Load More",
                        onClick = { scope.launch { load(reset = false) } },
                        enabled = !loadingMore,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = SpacingTokens.Lg),
                        variant = ButtonVariant.Secondary,
                    )
                }
            }
        }
    }
}

private fun resolveAttachmentUrl(raw: String): String {
    val value = raw.trim()
    if (value.isBlank()) return value

    val base = Uri.parse(BuildConfig.API_BASE_URL)
    val baseScheme = base.scheme ?: "http"
    val baseHost = base.host
    val basePort = base.port

    if (value.startsWith("//")) {
        return "$baseScheme:$value"
    }

    if (value.startsWith("http://") || value.startsWith("https://")) {
        val parsed = Uri.parse(value)
        val host = parsed.host?.lowercase()
        val shouldRewriteHost = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
        if (!shouldRewriteHost || baseHost.isNullOrBlank()) return parsed.toString()

        val authority = if (basePort > 0) "$baseHost:$basePort" else baseHost
        return parsed.buildUpon()
            .scheme(baseScheme)
            .encodedAuthority(authority)
            .build()
            .toString()
    }

    return "${BuildConfig.API_BASE_URL.trimEnd('/')}/${value.trimStart('/')}"
}

@Composable
private fun SelectedCommentAttachmentStrip(
    attachments: List<UploadAttachment>,
    onRemoveAttachment: (String) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
        items(attachments, key = { it.uriString }) { attachment ->
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), ShapeTokens.Md),
            ) {
                AsyncImage(
                    model = attachment.uriString,
                    contentDescription = attachment.displayName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                IconButton(
                    onClick = { onRemoveAttachment(attachment.uriString) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove image",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentCard(
    comment: FeedComment,
    indentLevel: Int,
    editingCommentId: Long?,
    editingText: String,
    onEditingTextChange: (String) -> Unit,
    onStartEdit: (Long, String) -> Unit,
    onSaveEdit: (Long) -> Unit,
    onCancelEdit: () -> Unit,
    onReply: (Long) -> Unit,
    onLike: (Long, Boolean) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val isEditing = editingCommentId == comment.id
    val startPadding = SpacingTokens.Sm * indentLevel
    var expandedImageUrl by remember { mutableStateOf<String?>(null) }
    IchscoCard(modifier = Modifier.padding(start = startPadding)) {
        Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Xs)) {
            Text(comment.authorName, style = MaterialTheme.typography.titleSmall)
            if (isEditing) {
                IchscoTextField(
                    value = editingText,
                    onValueChange = onEditingTextChange,
                    label = "Edit comment",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
                ) {
                    IchscoButton(
                        text = "Save",
                        onClick = { onSaveEdit(comment.id) },
                        enabled = editingText.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    )
                    IchscoButton(
                        text = "Cancel",
                        onClick = onCancelEdit,
                        modifier = Modifier.weight(1f),
                        variant = ButtonVariant.Secondary,
                    )
                }
            } else {
                Text(comment.content, style = MaterialTheme.typography.bodyMedium)
            }
            if (comment.attachments.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Xs)) {
                    items(comment.attachments, key = { it.id }) { attachment ->
                        val url = (attachment.thumbnailUrl ?: attachment.mediumUrl ?: attachment.originalUrl)
                            ?.let(::resolveAttachmentUrl)
                        if (url != null) {
                            AsyncImage(
                                model = url,
                                contentDescription = "Comment attachment",
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant, ShapeTokens.Md)
                                    .clickable { expandedImageUrl = (attachment.originalUrl ?: url).let(::resolveAttachmentUrl) },
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
            ) {
                IchscoButton(
                    text = if (comment.likedByMe) "Unlike (${comment.likesCount})" else "Like (${comment.likesCount})",
                    onClick = { onLike(comment.id, comment.likedByMe) },
                    modifier = Modifier.weight(1f),
                    variant = ButtonVariant.Secondary,
                )
                IchscoButton(
                    text = "Reply",
                    onClick = { onReply(comment.id) },
                    modifier = Modifier.weight(1f),
                    variant = ButtonVariant.Ghost,
                )
            }
            if (comment.canDelete) {
                IchscoButton(
                    text = "Delete",
                    onClick = { onDelete(comment.id) },
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Danger,
                )
            }
            if (comment.canEdit && !isEditing) {
                IchscoButton(
                    text = "Edit",
                    onClick = { onStartEdit(comment.id, comment.content) },
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Secondary,
                )
            }
        }
    }
    comment.replies.forEach { reply ->
        CommentCard(
            comment = reply,
            indentLevel = indentLevel + 1,
            editingCommentId = editingCommentId,
            editingText = editingText,
            onEditingTextChange = onEditingTextChange,
            onStartEdit = onStartEdit,
            onSaveEdit = onSaveEdit,
            onCancelEdit = onCancelEdit,
            onReply = onReply,
            onLike = onLike,
            onDelete = onDelete,
        )
    }
    if (expandedImageUrl != null) {
        ZoomableImageDialog(
            imageUrl = expandedImageUrl!!,
            onDismiss = { expandedImageUrl = null },
        )
    }
}

@Composable
private fun ZoomableImageDialog(
    imageUrl: String,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2f
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "Expanded attachment",
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                    )
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            offset = if (nextScale <= 1f) {
                                Offset.Zero
                            } else {
                                offset + pan
                            }
                        }
                    },
                contentScale = ContentScale.Fit,
            )
        }
    }
}
