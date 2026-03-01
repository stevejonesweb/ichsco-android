package org.ichoose.app.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.ichoose.app.core.design.IchscoThemeTokens
import org.ichoose.app.core.design.tokens.ShapeTokens

enum class CardAccent {
    None,
    Orange,
    Red,
    Yellow,
}

@Composable
fun IchscoCard(
    modifier: Modifier = Modifier,
    accent: CardAccent = CardAccent.None,
    content: @Composable () -> Unit,
) {
    val semantic = IchscoThemeTokens.semantic
    val accentColor: Color = when (accent) {
        CardAccent.None -> Color.Transparent
        CardAccent.Orange -> MaterialTheme.colorScheme.primary
        CardAccent.Red -> semantic.danger
        CardAccent.Yellow -> semantic.warning
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        shape = ShapeTokens.Lg,
    ) {
        Column {
            if (accent != CardAccent.None) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(accentColor),
                )
            }
            Box(
                modifier = Modifier
                    .padding(16.dp)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.32f),
                        shape = ShapeTokens.Md,
                    )
                    .padding(14.dp),
            ) {
                content()
            }
        }
    }
}
