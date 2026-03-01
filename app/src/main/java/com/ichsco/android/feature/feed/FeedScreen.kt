package org.ichoose.app.feature.feed

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import org.ichoose.app.BuildConfig
import org.ichoose.app.app.MobileRepository
import org.ichoose.app.core.design.components.BadgeVariant
import org.ichoose.app.core.design.components.ButtonVariant
import org.ichoose.app.core.design.components.IchscoBadge
import org.ichoose.app.core.design.components.IchscoButton
import org.ichoose.app.core.design.components.IchscoEmptyState
import org.ichoose.app.core.design.components.IchscoStatusBanner
import org.ichoose.app.core.design.components.IchscoTextField
import org.ichoose.app.core.design.tokens.ShapeTokens
import org.ichoose.app.core.design.tokens.SpacingTokens
import org.ichoose.app.core.media.UploadAttachment
import org.ichoose.app.core.model.FeedMentionOption
import org.ichoose.app.core.model.FeedPost
import org.ichoose.app.core.util.ImageUploadPolicy
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    repository: MobileRepository,
    onOpenThread: (Long) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val posts = remember { mutableStateListOf<FeedPost>() }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var isPullRefreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var cursor by remember { mutableStateOf<Long?>(null) }
    var hasMore by remember { mutableStateOf(false) }
    var updatedAfter by remember { mutableStateOf<String?>(null) }
    var composerText by remember { mutableStateOf("") }
    val composerAttachments = remember { mutableStateListOf<UploadAttachment>() }
    val composerMentionSelections = remember { mutableStateListOf<FeedMentionSelection>() }
    var editingPostId by remember { mutableStateOf<Long?>(null) }
    var editingPostText by remember { mutableStateOf("") }
    val editingMentionSelections = remember { mutableStateListOf<FeedMentionSelection>() }
    val featureFlags by repository.observeFeatureFlags().collectAsState()
    val attachmentsEnabled = featureFlags["community_feed_image_uploads"] != false
    val postPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = ImageUploadPolicy.maxPostImages),
    ) { uris ->
        val selected = repository.toUploadAttachments(uris)
            .distinctBy { it.uriString }
            .take(ImageUploadPolicy.maxPostImages)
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
        repository.feedPosts(
            limit = 20,
            cursor = if (reset) null else cursor,
            updatedAfter = if (reset) null else updatedAfter,
        ).onSuccess { page ->
            if (reset) posts.clear()
            posts.addAll(page.items)
            cursor = page.meta.cursor
            hasMore = page.meta.hasMore
            updatedAfter = page.meta.updatedAfter ?: updatedAfter
        }.onFailure {
            error = it.message ?: "Unable to load feed."
        }
        loading = false
        loadingMore = false
    }

    LaunchedEffect(Unit) {
        repository.refreshBootstrapFeatures()
        load(reset = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    ),
                ),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = SpacingTokens.Lg, end = SpacingTokens.Lg, top = SpacingTokens.Md, bottom = SpacingTokens.Sm),
            horizontalArrangement = Arrangement.Start,
        )
        {
            Text(
                text = "Co-op Feed",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        PullToRefreshBox(
            modifier = Modifier.fillMaxWidth(),
            isRefreshing = isPullRefreshing,
            onRefresh = {
                scope.launch {
                    isPullRefreshing = true
                    load(reset = true)
                    isPullRefreshing = false
                }
            },
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = SpacingTokens.Xl),
            ) {
                item("composer") {
                    FeedComposer(
                        text = composerText,
                        mentionSelections = composerMentionSelections,
                        attachmentsEnabled = attachmentsEnabled,
                        selectedAttachments = composerAttachments,
                        submitting = submitting,
                        onTextChanged = {
                            composerText = it
                            reconcileMentionSelections(composerText, composerMentionSelections)
                        },
                        onMentionSelectionsChanged = { updated ->
                            composerMentionSelections.clear()
                            composerMentionSelections.addAll(updated)
                        },
                        onSearchMentions = { query ->
                            repository.searchFeedMentions(query).getOrElse { emptyList() }
                        },
                        onPickAttachments = {
                            postPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onRemoveAttachment = { uriString ->
                            composerAttachments.removeAll { it.uriString == uriString }
                        },
                        onSubmit = {
                            if (composerText.isBlank() && composerAttachments.isEmpty()) return@FeedComposer
                            scope.launch {
                                submitting = true
                                repository.createPost(
                                    content = composerText.trim(),
                                    attachments = composerAttachments.toList(),
                                    mentionUserIds = composerMentionSelections.mapNotNull { it.userId },
                                    mentionRoles = composerMentionSelections.mapNotNull { it.role },
                                )
                                    .onSuccess {
                                        composerText = ""
                                        composerAttachments.clear()
                                        composerMentionSelections.clear()
                                        load(reset = true)
                                    }
                                    .onFailure { error = it.message ?: "Unable to create post." }
                                submitting = false
                            }
                        },
                    )
                }
                if (error != null) {
                    item("error") {
                        IchscoStatusBanner(
                            message = error ?: "Unexpected error.",
                            variant = BadgeVariant.Danger,
                            modifier = Modifier.padding(horizontal = SpacingTokens.Lg, vertical = SpacingTokens.Xs),
                        )
                    }
                }
                if (loading && posts.isEmpty()) {
                    items(3, key = { index -> "loading-$index" }) {
                        FeedLoadingCard()
                    }
                } else if (posts.isEmpty()) {
                    item("empty") {
                        IchscoEmptyState(
                            title = "No posts yet",
                            message = "Be the first to share an update with the co-op.",
                            actionLabel = "Start a thread",
                            onAction = { },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SpacingTokens.Lg),
                        )
                    }
                } else {
                    items(posts, key = { it.id }) { post ->
                        FeedPostCard(
                            post = post,
                            isEditing = editingPostId == post.id,
                            editingText = editingPostText,
                            onEditingTextChange = { editingPostText = it },
                        onStartEdit = {
                            editingPostId = post.id
                            editingPostText = post.body
                            editingMentionSelections.clear()
                            val seeded = buildList {
                                addAll(
                                    post.audienceRoles.map {
                                        FeedMentionSelection(token = "@$it", role = it)
                                    },
                                )
                                addAll(
                                    parseMentionTokensFromText(post.body).map { token ->
                                        FeedMentionSelection(token = token)
                                    },
                                )
                            }.distinctBy { it.token.lowercase() }
                            editingMentionSelections.addAll(seeded)
                        },
                            onSaveEdit = {
                                scope.launch {
                                    repository.updatePost(
                                        postId = post.id,
                                        content = editingPostText.trim(),
                                        mentionUserIds = editingMentionSelections.mapNotNull { it.userId },
                                        mentionRoles = editingMentionSelections.mapNotNull { it.role },
                                    )
                                        .onSuccess {
                                            editingPostId = null
                                            editingPostText = ""
                                            editingMentionSelections.clear()
                                            load(reset = true)
                                        }
                                        .onFailure { error = it.message ?: "Unable to update post." }
                                }
                            },
                            onCancelEdit = {
                                editingPostId = null
                                editingPostText = ""
                                editingMentionSelections.clear()
                            },
                            editingMentionSelections = editingMentionSelections,
                            onEditingMentionSelectionsChanged = { updated ->
                                editingMentionSelections.clear()
                                editingMentionSelections.addAll(updated)
                            },
                            onSearchMentions = { query ->
                                repository.searchFeedMentions(query).getOrElse { emptyList() }
                            },
                            onLikeToggle = {
                                scope.launch {
                                    val result = if (post.likedByMe) repository.unlikePost(post.id) else repository.likePost(post.id)
                                    result.onFailure { error = it.message ?: "Unable to update like." }
                                    load(reset = true)
                                }
                            },
                            onDelete = {
                                scope.launch {
                                    repository.deletePost(post.id)
                                        .onSuccess { posts.removeAll { it.id == post.id } }
                                        .onFailure { error = it.message ?: "Unable to delete post." }
                                }
                            },
                            onOpenThread = { onOpenThread(post.id) },
                        )
                    }
                    item("feed-pagination") {
                        if (hasMore) {
                            IchscoButton(
                                text = if (loadingMore) "Loading..." else "Load More",
                                onClick = { scope.launch { load(reset = false) } },
                                enabled = !loadingMore,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = SpacingTokens.Lg, end = SpacingTokens.Lg, bottom = SpacingTokens.Lg),
                                variant = ButtonVariant.Secondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedComposer(
    text: String,
    mentionSelections: List<FeedMentionSelection>,
    attachmentsEnabled: Boolean,
    selectedAttachments: List<UploadAttachment>,
    submitting: Boolean,
    onTextChanged: (String) -> Unit,
    onMentionSelectionsChanged: (List<FeedMentionSelection>) -> Unit,
    onSearchMentions: suspend (String) -> List<FeedMentionOption>,
    onPickAttachments: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    var composerFocused by remember { mutableStateOf(false) }

    FeedSquareCard(modifier = Modifier.padding(bottom = SpacingTokens.Sm)) {
        Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
            MentionInputField(
                value = text,
                mentionSelections = mentionSelections,
                onMentionSelectionsChanged = onMentionSelectionsChanged,
                onSearchMentions = onSearchMentions,
                onValueChange = onTextChanged,
                label = "What's happening?",
                singleLine = !composerFocused,
                minLines = if (composerFocused) 3 else 1,
                maxLines = if (composerFocused) 8 else 1,
                onFocusChanged = { composerFocused = it },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                    if (attachmentsEnabled) {
                        ComposerActionChip(Icons.Filled.Image, "Photo", onClick = onPickAttachments)
                    }
                    ComposerActionChip(Icons.Filled.Add, "Add")
                    ComposerActionChip(Icons.Filled.SentimentSatisfiedAlt, "Feeling")
                }
                IchscoButton(
                    text = if (submitting) "Posting..." else "Post",
                    onClick = onSubmit,
                    enabled = !submitting && (text.isNotBlank() || selectedAttachments.isNotEmpty()),
                )
            }
            if (attachmentsEnabled && selectedAttachments.isNotEmpty()) {
                SelectedAttachmentStrip(
                    attachments = selectedAttachments,
                    onRemoveAttachment = onRemoveAttachment,
                )
            }
        }
    }
}

@Composable
private fun ComposerActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f), ShapeTokens.Pill)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), ShapeTokens.Pill)
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = SpacingTokens.Sm, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Xs),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SelectedAttachmentStrip(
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
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant, ShapeTokens.Md),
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
private fun FeedPostCard(
    post: FeedPost,
    isEditing: Boolean,
    editingText: String,
    onEditingTextChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    editingMentionSelections: List<FeedMentionSelection>,
    onEditingMentionSelectionsChanged: (List<FeedMentionSelection>) -> Unit,
    onSearchMentions: suspend (String) -> List<FeedMentionOption>,
    onLikeToggle: () -> Unit,
    onDelete: () -> Unit,
    onOpenThread: () -> Unit,
) {
    var expandedImageUrl by remember { mutableStateOf<String?>(null) }
    FeedSquareCard {
        Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
            ) {
                AuthorAvatar(name = post.authorName)
                Column(modifier = Modifier.weight(1f)) {
                    Text(post.authorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        formatFeedTimestamp(post.createdAt),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (post.isPinned) {
                        IchscoBadge(text = "PINNED", variant = BadgeVariant.Warning)
                    }
                    if (post.canEdit && !isEditing) {
                        IconButton(
                            onClick = onStartEdit,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Edit post",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        }
                    }
                    if (post.canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete post",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.65f),
                            )
                        }
                    }
                }
            }

            if (isEditing) {
                MentionInputField(
                    value = editingText,
                    onValueChange = onEditingTextChange,
                    mentionSelections = editingMentionSelections,
                    onMentionSelectionsChanged = onEditingMentionSelectionsChanged,
                    onSearchMentions = onSearchMentions,
                    label = "Edit post",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
                ) {
                    IchscoButton(
                        text = "Save",
                        onClick = onSaveEdit,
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
                TextButton(onClick = onCancelEdit) { Text("Discard changes") }
            } else {
                Text(
                    text = buildMentionAnnotatedText(
                        text = post.body,
                        mentionColor = MaterialTheme.colorScheme.primary,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (post.attachments.isNotEmpty()) {
                FeedAttachmentCarousel(
                    urls = post.attachments.mapNotNull { it.mediumUrl ?: it.thumbnailUrl ?: it.originalUrl },
                    onImageClick = { expandedImageUrl = it },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (post.likesCount == 1) "1 like" else "${post.likesCount} likes",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${post.commentsCount} comments",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
            ) {
                PostActionButton(
                    icon = Icons.Filled.ThumbUp,
                    label = if (post.likedByMe) "Unlike" else "Like",
                    onClick = onLikeToggle,
                    modifier = Modifier.weight(1f),
                )
                PostActionButton(
                    icon = Icons.Filled.ChatBubbleOutline,
                    label = "Comment",
                    onClick = onOpenThread,
                    modifier = Modifier.weight(1f),
                )
            }

        }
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

@Composable
private fun MentionInputField(
    value: String,
    onValueChange: (String) -> Unit,
    mentionSelections: List<FeedMentionSelection>,
    onMentionSelectionsChanged: (List<FeedMentionSelection>) -> Unit,
    onSearchMentions: suspend (String) -> List<FeedMentionOption>,
    label: String,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = 8,
    onFocusChanged: ((Boolean) -> Unit)? = null,
) {
    var suggestions by remember { mutableStateOf<List<FeedMentionOption>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var fieldValue by remember { mutableStateOf(TextFieldValue(value, selection = TextRange(value.length))) }
    val activeQuery = extractTrailingMentionQuery(value)

    LaunchedEffect(value) {
        if (value != fieldValue.text) {
            fieldValue = TextFieldValue(value, selection = TextRange(value.length))
        }
    }

    LaunchedEffect(activeQuery) {
        if (activeQuery.isNullOrBlank()) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(200)
        isSearching = true
        suggestions = onSearchMentions(activeQuery).take(8)
        isSearching = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Xs)) {
        IchscoTextField(
            value = fieldValue,
            onValueChange = { nextValue ->
                val adjusted = enforceAtomicMentionDeletion(
                    previousText = fieldValue.text,
                    nextText = nextValue.text,
                    selections = mentionSelections,
                )
                val autoCompleted = autoCompleteMentionOnDelimiter(
                    previousText = fieldValue.text,
                    nextText = adjusted,
                    suggestions = suggestions,
                )
                fieldValue = if (adjusted == nextValue.text) {
                    TextFieldValue(autoCompleted, selection = TextRange(autoCompleted.length))
                } else {
                    TextFieldValue(autoCompleted, selection = TextRange(autoCompleted.length))
                }
                onValueChange(autoCompleted)
                val updatedSelections = if (autoCompleted != adjusted && suggestions.isNotEmpty()) {
                    val selected = suggestions.first()
                    val appended = mentionSelections.toMutableList()
                    appended.add(
                        FeedMentionSelection(
                            token = selected.token,
                            userId = selected.userId,
                            role = selected.role,
                        ),
                    )
                    appended
                } else {
                    mentionSelections
                }
                onMentionSelectionsChanged(reconcileMentionSelections(autoCompleted, updatedSelections))
            },
            label = label,
            highlightMentions = mentionSelections.isNotEmpty(),
            highlightMentionTokens = mentionSelections.map { it.token },
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            onFocusChanged = onFocusChanged,
        )

        if (isSearching) {
            Text(
                text = "Searching mentions...",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (suggestions.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, ShapeTokens.Md)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), ShapeTokens.Md)
                    .padding(vertical = SpacingTokens.Xs),
            ) {
                suggestions.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val nextValue = applyTrailingMention(value, option.token)
                                val nextSelections = mentionSelections
                                    .filterNot { it.token.equals(option.token, ignoreCase = true) }
                                    .toMutableList()
                                    .apply {
                                        add(
                                            FeedMentionSelection(
                                                token = option.token,
                                                userId = option.userId,
                                                role = option.role,
                                            ),
                                        )
                                    }
                                onValueChange(nextValue)
                                fieldValue = TextFieldValue(nextValue, selection = TextRange(nextValue.length))
                                onMentionSelectionsChanged(reconcileMentionSelections(nextValue, nextSelections))
                                suggestions = emptyList()
                            }
                            .padding(horizontal = SpacingTokens.Md, vertical = SpacingTokens.Sm),
                    ) {
                        Text(
                            text = option.display,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

private data class FeedMentionSelection(
    val token: String,
    val userId: Long? = null,
    val role: String? = null,
)

private fun extractTrailingMentionQuery(text: String): String? {
    val trimmed = text.trimEnd()
    val match = Regex("@([A-Za-z_][A-Za-z_'-]{0,39})$").find(trimmed) ?: return null
    return match.groupValues[1].lowercase()
}

private fun applyTrailingMention(text: String, token: String): String {
    return text.replace(Regex("@([A-Za-z_][A-Za-z_'-]{0,39})$"), "$token ")
}

private fun reconcileMentionSelections(
    text: String,
    selections: List<FeedMentionSelection>,
): List<FeedMentionSelection> {
    val lowered = text.lowercase()
    return selections.filter { lowered.contains(it.token.lowercase()) }.distinctBy { it.token.lowercase() }
}

private fun parseMentionTokensFromText(text: String): List<String> =
    Regex("@[A-Za-z_][A-Za-z_'-]*(?:\\s+[A-Za-z_][A-Za-z_'-]*)?")
        .findAll(text)
        .map { it.value }
        .distinct()
        .toList()

private fun enforceAtomicMentionDeletion(
    previousText: String,
    nextText: String,
    selections: List<FeedMentionSelection>,
): String {
    if (previousText.length != nextText.length + 1) {
        return nextText
    }

    val removedIndex = firstRemovedIndex(previousText, nextText)
    if (removedIndex < 0) {
        return nextText
    }

    for (selection in selections) {
        val token = selection.token
        if (token.length < 2) continue

        for (range in tokenRanges(previousText, token)) {
            if (removedIndex != range.last) continue

            val partial = token.dropLast(1)
            val start = range.first
            if (start + partial.length > nextText.length) continue
            if (!nextText.regionMatches(start, partial, 0, partial.length, ignoreCase = true)) continue

            var deleteEnd = start + partial.length
            if (deleteEnd < nextText.length && nextText[deleteEnd] == ' ') {
                deleteEnd += 1
            }
            return nextText.removeRange(start, deleteEnd)
        }
    }

    return nextText
}

private fun firstRemovedIndex(previousText: String, nextText: String): Int {
    var i = 0
    while (i < nextText.length && previousText[i] == nextText[i]) {
        i += 1
    }
    return i.coerceAtMost(previousText.lastIndex)
}

private fun tokenRanges(source: String, token: String): Sequence<IntRange> = sequence {
    var searchStart = 0
    while (searchStart < source.length) {
        val index = source.indexOf(token, startIndex = searchStart, ignoreCase = true)
        if (index < 0) break
        yield(index..(index + token.length - 1))
        searchStart = index + token.length
    }
}

private fun autoCompleteMentionOnDelimiter(
    previousText: String,
    nextText: String,
    suggestions: List<FeedMentionOption>,
): String {
    if (suggestions.isEmpty()) return nextText
    if (nextText.length != previousText.length + 1) return nextText
    val typed = nextText.last()
    if (typed != ' ' && typed != '\n' && typed != ',' && typed != '.') return nextText

    val prevQueryMatch = Regex("@([A-Za-z_][A-Za-z_'-]{0,39})$").find(previousText) ?: return nextText
    val tokenStart = prevQueryMatch.range.first
    val selected = suggestions.first()

    return buildString {
        append(previousText.substring(0, tokenStart))
        append(selected.token)
        append(typed)
    }
}

private fun buildMentionAnnotatedText(
    text: String,
    mentionColor: androidx.compose.ui.graphics.Color,
) = buildAnnotatedString {
    val regex = Regex("@[A-Za-z_][A-Za-z_'-]*(?:\\s+[A-Za-z_][A-Za-z_'-]*)?")
    var cursor = 0
    regex.findAll(text).forEach { match ->
        if (match.range.first > cursor) {
            append(text.substring(cursor, match.range.first))
        }

        val mentionWithoutAt = match.value.removePrefix("@")
        val start = length
        append(mentionWithoutAt)
        addStyle(
            style = SpanStyle(
                color = mentionColor,
                fontWeight = FontWeight.SemiBold,
            ),
            start = start,
            end = start + mentionWithoutAt.length,
        )

        cursor = match.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

@Composable
private fun AuthorAvatar(name: String) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun PostActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FeedAttachmentCarousel(
    urls: List<String>,
    onImageClick: (String) -> Unit,
) {
    if (urls.isEmpty()) return
    val resolvedUrls = urls.map(::resolveAttachmentUrl)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val itemWidth = maxWidth
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
        ) {
            items(resolvedUrls.size, key = { index -> "$index-${resolvedUrls[index]}" }) { index ->
                val url = resolvedUrls[index]
                AsyncImage(
                    model = url,
                    contentDescription = "Feed attachment",
                    modifier = Modifier
                        .width(itemWidth)
                        .wrapContentHeight()
                        .clickable { onImageClick(url) }
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), ShapeTokens.Md),
                    contentScale = ContentScale.Fit,
                )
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
private fun FeedLoadingCard() {
    FeedSquareCard {
        Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), CircleShape),
                )
                Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Xs)) {
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .size(14.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), ShapeTokens.Pill),
                    )
                    Box(
                        modifier = Modifier
                            .width(80.dp)
                            .size(12.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), ShapeTokens.Pill),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .size(52.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), ShapeTokens.Md),
            )
        }
    }
}

@Composable
private fun FeedSquareCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpacingTokens.Lg),
        ) {
            content()
        }
    }
}

private fun formatFeedTimestamp(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return runCatching {
        val instant = Instant.parse(raw)
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val postDate = instant.atZone(zone).toLocalDate()
        val today = LocalDate.now(zone)

        if (postDate == today) {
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
