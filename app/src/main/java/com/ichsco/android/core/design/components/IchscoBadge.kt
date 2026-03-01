package org.ichoose.app.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.ichoose.app.core.design.IchscoThemeTokens

enum class BadgeVariant {
    Primary,
    Secondary,
    Success,
    Warning,
    Danger,
    Info,
    Muted,
}

@Composable
fun IchscoBadge(
    text: String,
    modifier: Modifier = Modifier,
    variant: BadgeVariant = BadgeVariant.Muted,
) {
    val colors = MaterialTheme.colorScheme
    val semantic = IchscoThemeTokens.semantic

    val pair: Pair<Color, Color> = when (variant) {
        BadgeVariant.Primary -> colors.primaryContainer to colors.primary
        BadgeVariant.Secondary -> colors.secondaryContainer to colors.secondary
        BadgeVariant.Success -> semantic.successContainer to semantic.success
        BadgeVariant.Warning -> semantic.warningContainer to semantic.warning
        BadgeVariant.Danger -> semantic.dangerContainer to semantic.danger
        BadgeVariant.Info -> semantic.infoContainer to semantic.info
        BadgeVariant.Muted -> semantic.mutedContainer to semantic.muted
    }

    Text(
        text = text,
        modifier = modifier
            .background(pair.first, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        color = pair.second,
        style = MaterialTheme.typography.labelMedium,
    )
}
