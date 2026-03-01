package org.ichoose.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.ichoose.app.R
import org.ichoose.app.app.MobileRepository
import org.ichoose.app.core.design.components.BadgeVariant
import org.ichoose.app.core.design.components.ButtonVariant
import org.ichoose.app.core.design.components.CardAccent
import org.ichoose.app.core.design.components.IchscoButton
import org.ichoose.app.core.design.components.IchscoCard
import org.ichoose.app.core.design.components.IchscoStatusBanner
import org.ichoose.app.core.design.components.IchscoTextField
import org.ichoose.app.core.design.tokens.SpacingTokens
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    repository: MobileRepository,
    onLoginSuccess: () -> Unit,
    onForgotPassword: (() -> Unit)? = null,
    onJoinWaitlist: (() -> Unit)? = null,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val requiredFieldsMessage = stringResource(R.string.auth_required_fields)
    val loginFailedMessage = stringResource(R.string.auth_login_failed)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isTablet = maxWidth >= 600.dp

        if (isTablet) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(SpacingTokens.Xl),
                horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Lg),
            ) {
                HeroPane(modifier = Modifier.weight(1f))
                LoginPane(
                    modifier = Modifier.weight(1f),
                    email = email,
                    onEmailChange = { email = it },
                    password = password,
                    onPasswordChange = { password = it },
                    rememberMe = rememberMe,
                    onRememberMeChange = { rememberMe = it },
                    error = error,
                    onLogin = {
                        scope.launch {
                            val normalizedEmail = email.trim()
                            val normalizedPassword = password.trim()
                            if (normalizedEmail.isBlank() || normalizedPassword.isBlank()) {
                                error = requiredFieldsMessage
                                return@launch
                            }

                            val result = repository.login(normalizedEmail, normalizedPassword, "android")
                            if (result.success) {
                                error = null
                                onLoginSuccess()
                            } else {
                                error = result.errorMessage ?: loginFailedMessage
                            }
                        }
                    },
                    onForgotPassword = onForgotPassword,
                    onJoinWaitlist = onJoinWaitlist,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(SpacingTokens.Lg),
                verticalArrangement = Arrangement.Center,
            ) {
                LoginPane(
                    modifier = Modifier.fillMaxWidth(),
                    email = email,
                    onEmailChange = { email = it },
                    password = password,
                    onPasswordChange = { password = it },
                    rememberMe = rememberMe,
                    onRememberMeChange = { rememberMe = it },
                    error = error,
                    showInlineLogo = true,
                    onLogin = {
                        scope.launch {
                            val normalizedEmail = email.trim()
                            val normalizedPassword = password.trim()
                            if (normalizedEmail.isBlank() || normalizedPassword.isBlank()) {
                                error = requiredFieldsMessage
                                return@launch
                            }

                            val result = repository.login(normalizedEmail, normalizedPassword, "android")
                            if (result.success) {
                                error = null
                                onLoginSuccess()
                            } else {
                                error = result.errorMessage ?: loginFailedMessage
                            }
                        }
                    },
                    onForgotPassword = onForgotPassword,
                    onJoinWaitlist = onJoinWaitlist,
                )
            }
        }
    }
}

@Composable
private fun HeroPane(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(SpacingTokens.Xl),
        verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.foundation.Image(
            painter = painterResource(id = R.drawable.logo_ichoose),
            contentDescription = stringResource(R.string.login_logo_content_description),
            modifier = Modifier.fillMaxWidth(),
            contentScale = ContentScale.Fit,
        )

        Spacer(modifier = Modifier.height(SpacingTokens.Xl))

        Text(
            text = stringResource(R.string.auth_hero_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(SpacingTokens.Lg))

        Text(stringResource(R.string.auth_bullet_1), style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(SpacingTokens.Sm))
        Text(stringResource(R.string.auth_bullet_2), style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(SpacingTokens.Sm))
        Text(stringResource(R.string.auth_bullet_3), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun LoginPane(
    modifier: Modifier,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    rememberMe: Boolean,
    onRememberMeChange: (Boolean) -> Unit,
    error: String?,
    showInlineLogo: Boolean = false,
    onLogin: () -> Unit,
    onForgotPassword: (() -> Unit)?,
    onJoinWaitlist: (() -> Unit)?,
) {
    IchscoCard(modifier = modifier, accent = CardAccent.Orange) {
        Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Lg)) {
            if (showInlineLogo) {
                androidx.compose.foundation.Image(
                    painter = painterResource(id = R.drawable.logo_ichoose),
                    contentDescription = stringResource(R.string.login_logo_content_description),
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.Fit,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Xs)) {
                Text(
                    text = stringResource(R.string.auth_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.auth_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IchscoTextField(
                value = email,
                onValueChange = onEmailChange,
                label = stringResource(R.string.auth_email_label),
            )

            IchscoTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = stringResource(R.string.auth_password_label),
                isPassword = true,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = rememberMe, onCheckedChange = onRememberMeChange)
                    Text(
                        text = stringResource(R.string.auth_remember_me),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Text(
                    text = stringResource(R.string.auth_forgot_password),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(enabled = onForgotPassword != null) {
                        onForgotPassword?.invoke()
                    },
                )
            }

            if (error != null) {
                IchscoStatusBanner(
                    message = error,
                    variant = BadgeVariant.Danger,
                )
            }

            IchscoButton(
                text = stringResource(R.string.auth_sign_in),
                onClick = onLogin,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.auth_or),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(modifier = Modifier.weight(1f))
            }

            IchscoButton(
                text = stringResource(R.string.auth_join_waitlist),
                onClick = { onJoinWaitlist?.invoke() },
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Secondary,
                enabled = onJoinWaitlist != null,
            )
        }
    }
}
