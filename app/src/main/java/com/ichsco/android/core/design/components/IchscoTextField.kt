package org.ichoose.app.core.design.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.ichoose.app.core.design.tokens.ShapeTokens

@Composable
fun IchscoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    isPassword: Boolean = false,
    highlightMentions: Boolean = false,
    highlightMentionTokens: List<String> = emptyList(),
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    onFocusChanged: ((Boolean) -> Unit)? = null,
) {
    val mentionTransformation = MentionHighlightVisualTransformation(
        mentionColor = MaterialTheme.colorScheme.primary,
        mentionTokens = highlightMentionTokens,
    )

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState -> onFocusChanged?.invoke(focusState.isFocused) },
            isError = isError,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            keyboardOptions = if (isPassword) {
                KeyboardOptions(keyboardType = KeyboardType.Password)
            } else {
                KeyboardOptions.Default
            },
            visualTransformation = when {
                isPassword -> PasswordVisualTransformation()
                highlightMentions -> mentionTransformation
                else -> VisualTransformation.None
            },
            leadingIcon = leadingIcon?.let {
                { androidx.compose.material3.Icon(it, contentDescription = null) }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
            ),
            shape = ShapeTokens.Lg,
        )

        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp),
            )
        }
    }
}

@Composable
fun IchscoTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    isPassword: Boolean = false,
    highlightMentions: Boolean = false,
    highlightMentionTokens: List<String> = emptyList(),
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    onFocusChanged: ((Boolean) -> Unit)? = null,
) {
    val mentionTransformation = MentionHighlightVisualTransformation(
        mentionColor = MaterialTheme.colorScheme.primary,
        mentionTokens = highlightMentionTokens,
    )

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState -> onFocusChanged?.invoke(focusState.isFocused) },
            isError = isError,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            keyboardOptions = if (isPassword) {
                KeyboardOptions(keyboardType = KeyboardType.Password)
            } else {
                KeyboardOptions.Default
            },
            visualTransformation = when {
                isPassword -> PasswordVisualTransformation()
                highlightMentions -> mentionTransformation
                else -> VisualTransformation.None
            },
            leadingIcon = leadingIcon?.let {
                { androidx.compose.material3.Icon(it, contentDescription = null) }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
            ),
            shape = ShapeTokens.Lg,
        )

        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp),
            )
        }
    }
}

private class MentionHighlightVisualTransformation(
    private val mentionColor: androidx.compose.ui.graphics.Color,
    mentionTokens: List<String> = emptyList(),
) : VisualTransformation {
    private val mentionRegex = Regex("@[A-Za-z_][A-Za-z_'-]*(?:\\s+[A-Za-z_][A-Za-z_'-]*)?")
    private val tokens = mentionTokens
        .map { it.trim() }
        .filter { it.startsWith("@") && it.length > 1 }
        .distinctBy { it.lowercase() }

    override fun filter(text: AnnotatedString): TransformedText {
        val styled = buildAnnotatedString {
            append(text)
            if (tokens.isEmpty()) {
                mentionRegex.findAll(text.text).forEach { match ->
                    addStyle(
                        style = SpanStyle(
                            color = mentionColor,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        start = match.range.first,
                        end = match.range.last + 1,
                    )
                }
            } else {
                tokens.forEach { token ->
                    var searchStart = 0
                    while (searchStart < text.text.length) {
                        val index = text.text.indexOf(token, searchStart, ignoreCase = true)
                        if (index < 0) break
                        addStyle(
                            style = SpanStyle(
                                color = mentionColor,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            start = index,
                            end = index + token.length,
                        )
                        searchStart = index + token.length
                    }
                }
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}
