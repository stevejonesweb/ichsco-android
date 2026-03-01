package org.ichoose.app.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.ichoose.app.core.design.IchscoThemeTokens

@Composable
fun IchscoStatusBanner(
    message: String,
    modifier: Modifier = Modifier,
    variant: BadgeVariant = BadgeVariant.Muted,
) {
    val semantic = IchscoThemeTokens.semantic
    val background = when (variant) {
        BadgeVariant.Success -> semantic.successContainer
        BadgeVariant.Warning -> semantic.warningContainer
        BadgeVariant.Danger -> semantic.dangerContainer
        BadgeVariant.Info -> semantic.infoContainer
        BadgeVariant.Primary -> MaterialTheme.colorScheme.primaryContainer
        BadgeVariant.Secondary -> MaterialTheme.colorScheme.secondaryContainer
        BadgeVariant.Muted -> semantic.mutedContainer
    }

    val foreground = when (variant) {
        BadgeVariant.Success -> semantic.success
        BadgeVariant.Warning -> semantic.warning
        BadgeVariant.Danger -> semantic.danger
        BadgeVariant.Info -> semantic.info
        BadgeVariant.Primary -> MaterialTheme.colorScheme.primary
        BadgeVariant.Secondary -> MaterialTheme.colorScheme.secondary
        BadgeVariant.Muted -> semantic.muted
    }

    Text(
        text = message,
        modifier = modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        color = foreground,
        style = MaterialTheme.typography.bodyMedium,
    )
}
