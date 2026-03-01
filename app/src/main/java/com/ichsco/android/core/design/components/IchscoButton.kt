package org.ichoose.app.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.ichoose.app.core.design.IchscoThemeTokens
import org.ichoose.app.core.design.tokens.ShapeTokens

enum class ButtonVariant {
    Primary,
    Secondary,
    Danger,
    Warning,
    Muted,
    Ghost,
}

@Composable
fun IchscoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: ButtonVariant = ButtonVariant.Primary,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = IchscoThemeTokens.semantic
    val contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp)

    when (variant) {
        ButtonVariant.Secondary,
        ButtonVariant.Ghost,
        -> {
            OutlinedButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                contentPadding = contentPadding,
                border = BorderStroke(
                    1.dp,
                    if (variant == ButtonVariant.Ghost) colorScheme.outline.copy(alpha = 0.5f) else colorScheme.primary.copy(alpha = 0.65f),
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (variant == ButtonVariant.Ghost) colorScheme.surfaceVariant else colorScheme.surface,
                    contentColor = if (variant == ButtonVariant.Ghost) colorScheme.onSurfaceVariant else colorScheme.primary,
                ),
                shape = ShapeTokens.Pill,
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        else -> {
            val container = when (variant) {
                ButtonVariant.Primary -> colorScheme.primary
                ButtonVariant.Danger -> semantic.danger
                ButtonVariant.Warning -> semantic.warning
                ButtonVariant.Muted -> semantic.muted
                else -> colorScheme.primary
            }
            val content = if (variant == ButtonVariant.Muted) colorScheme.surface else colorScheme.onPrimary
            Button(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                contentPadding = contentPadding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = container,
                    contentColor = content,
                ),
                shape = ShapeTokens.Pill,
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
