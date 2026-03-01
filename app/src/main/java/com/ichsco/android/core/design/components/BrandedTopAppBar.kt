package org.ichoose.app.core.design.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.ichoose.app.R
import org.ichoose.app.core.design.tokens.ShapeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandedTopAppBar(
    unreadAlerts: Int,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    TopAppBar(
        title = {
            Image(
                painter = painterResource(id = R.drawable.mobile_logo),
                contentDescription = stringResource(R.string.login_logo_content_description),
                modifier = Modifier.size(112.dp),
                contentScale = ContentScale.Fit,
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        ),
        actions = {
            Box(
                modifier = Modifier
                    .background(
                        androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                        ShapeTokens.Pill,
                    ),
            ) {
                IconButton(onClick = onOpenNotifications) {
                    BadgedBox(
                        badge = {
                            if (unreadAlerts > 0) {
                                Badge {
                                    Text(text = if (unreadAlerts > 99) "99+" else unreadAlerts.toString())
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = stringResource(id = R.string.topbar_open_notifications),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .background(
                        androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                        ShapeTokens.Pill,
                    ),
            ) {
                IconButton(onClick = onOpenProfile) {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = stringResource(id = R.string.topbar_open_profile),
                    )
                }
            }
        },
    )
}
