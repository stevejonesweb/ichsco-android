package org.ichoose.app.feature.billing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.ichoose.app.app.MobileRepository
import org.ichoose.app.core.design.components.BadgeVariant
import org.ichoose.app.core.design.components.ButtonVariant
import org.ichoose.app.core.design.components.CardAccent
import org.ichoose.app.core.design.components.IchscoBadge
import org.ichoose.app.core.design.components.IchscoButton
import org.ichoose.app.core.design.components.IchscoCard
import org.ichoose.app.core.design.components.IchscoStatusBanner
import org.ichoose.app.core.design.tokens.SpacingTokens
import org.ichoose.app.core.network.InvoiceDto
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

@Composable
fun InvoiceDetailScreen(
    repository: MobileRepository,
    invoiceId: Long,
    paymentReturn: Boolean,
    autopay: Boolean,
    onBack: () -> Unit,
    paymentLauncher: PaymentLauncher,
) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var invoice by remember { mutableStateOf<InvoiceDto?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var bannerMessage by remember { mutableStateOf<String?>(null) }
    var bannerVariant by remember { mutableStateOf(BadgeVariant.Info) }
    var paying by remember { mutableStateOf(false) }
    var refreshingStatus by remember { mutableStateOf(false) }
    var autoPayConsumed by remember { mutableStateOf(false) }
    var returnConsumed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    suspend fun refreshInvoice() {
        loading = true
        error = null
        repository.invoice(invoiceId)
            .onSuccess { invoice = it }
            .onFailure { error = it.message ?: "Unable to load invoice." }
        loading = false
    }

    suspend fun refreshPaymentStatus() {
        refreshingStatus = true
        repository.invoicePaymentStatus(invoiceId)
            .onSuccess { status ->
                val statusLower = status.status.lowercase(Locale.US)
                when (statusLower) {
                    "paid", "completed", "succeeded" -> {
                        bannerVariant = BadgeVariant.Success
                        bannerMessage = "Payment confirmed. Your invoice has been updated."
                    }
                    "pending", "processing" -> {
                        bannerVariant = BadgeVariant.Warning
                        bannerMessage = "Payment is still processing. Pull to refresh shortly."
                    }
                    "failed", "canceled", "cancelled" -> {
                        bannerVariant = BadgeVariant.Danger
                        bannerMessage = "Payment was not completed. Please try again."
                    }
                    else -> {
                        bannerVariant = BadgeVariant.Info
                        bannerMessage = "Current payment status: ${status.status}"
                    }
                }
                reloadKey++
            }
            .onFailure {
                bannerVariant = BadgeVariant.Warning
                bannerMessage = it.message ?: "Unable to refresh payment status."
            }
        refreshingStatus = false
    }

    suspend fun startPaymentFlow() {
        paying = true
        bannerMessage = null

        val venmoLink = repository.invoiceVenmoLink(invoiceId).getOrNull()
        val venmoLaunchResult = venmoLink?.let { paymentLauncher.launchVenmo(it.venmoUrl) }
        if (venmoLaunchResult == LaunchResult.Success) {
            bannerVariant = BadgeVariant.Info
            bannerMessage = "Complete payment in Venmo and return to this screen."
            paying = false
            return
        }

        val fallbackPayUrl = venmoLink?.fallbackPayUrl ?: repository.invoicePayLink(invoiceId).getOrNull()?.payUrl
        if (fallbackPayUrl.isNullOrBlank()) {
            bannerVariant = BadgeVariant.Danger
            bannerMessage = "Unable to start payment. Please try again in a moment."
            paying = false
            return
        }

        val fallbackResult = paymentLauncher.launchHosted(fallbackPayUrl)
        if (fallbackResult == LaunchResult.Success) {
            bannerVariant = BadgeVariant.Info
            bannerMessage = if (venmoLink == null) {
                "Opened secure hosted payment."
            } else {
                "Venmo is unavailable. Opened secure hosted payment instead."
            }
        } else {
            bannerVariant = BadgeVariant.Danger
            bannerMessage = "Unable to launch payment app or browser."
        }

        paying = false
    }

    LaunchedEffect(invoiceId, reloadKey) {
        refreshInvoice()
    }

    LaunchedEffect(paymentReturn) {
        if (paymentReturn && !returnConsumed) {
            returnConsumed = true
            refreshPaymentStatus()
        }
    }

    LaunchedEffect(autopay, invoice?.id) {
        if (autopay && invoice != null && !autoPayConsumed) {
            autoPayConsumed = true
            startPaymentFlow()
        }
    }

    when {
        loading -> InvoiceLoadingState(onBack = onBack)
        error != null -> InvoiceErrorState(
            message = error ?: "Unable to load invoice.",
            onBack = onBack,
            onRetry = { reloadKey++ },
        )
        invoice == null -> InvoiceErrorState(
            message = "Invoice not found.",
            onBack = onBack,
            onRetry = { reloadKey++ },
        )
        else -> {
            val item = invoice!!
            val canPay = item.balanceDue > 0.0 && item.status.lowercase(Locale.US) !in setOf("paid", "completed")
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .padding(SpacingTokens.Lg),
                verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "Invoice #${item.id}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }

                bannerMessage?.let { message ->
                    IchscoStatusBanner(message = message, variant = bannerVariant)
                }

                IchscoCard(accent = item.status.toCardAccent()) {
                    Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.description?.ifBlank { "Invoice #${item.id}" } ?: "Invoice #${item.id}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            IchscoBadge(
                                text = item.status.replace('_', ' ').uppercase(Locale.US),
                                variant = item.status.toBadgeVariant(),
                            )
                        }
                        DetailRow("Invoice Date", item.invoiceDate.toDisplayDate())
                        DetailRow("Due Date", item.dueDate.toDisplayDate())
                        DetailRow("Status", item.status.replace('_', ' ').uppercase(Locale.US))
                    }
                }

                IchscoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                        Text("Amounts", style = MaterialTheme.typography.titleMedium)
                        DetailRow("Total", item.total.asCurrency())
                        DetailRow("Paid", item.amountPaid.asCurrency())
                        DetailRow("Balance Due", item.balanceDue.asCurrency(), emphasize = true)
                    }
                }

                if (canPay) {
                    IchscoButton(
                        text = if (paying) "Preparing..." else "Pay with Venmo",
                        onClick = { scope.launch { startPaymentFlow() } },
                        enabled = !paying && !refreshingStatus,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                IchscoButton(
                    text = if (refreshingStatus) "Refreshing..." else "Refresh Status",
                    onClick = { scope.launch { refreshPaymentStatus() } },
                    enabled = !refreshingStatus && !paying,
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Secondary,
                )
            }
        }
    }
}

@Composable
private fun InvoiceLoadingState(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(SpacingTokens.Lg),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md),
    ) {
        IconButton(onClick = onBack) {
            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Text("Loading invoice...", style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun InvoiceErrorState(
    message: String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(SpacingTokens.Lg),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md),
    ) {
        IconButton(onClick = onBack) {
            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        IchscoStatusBanner(message = message, variant = BadgeVariant.Danger)
        IchscoButton(text = "Retry", onClick = onRetry, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    emphasize: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun String.toBadgeVariant(): BadgeVariant = when (this.lowercase(Locale.US)) {
    "paid", "completed", "succeeded" -> BadgeVariant.Success
    "pending", "processing", "partial", "partially_paid" -> BadgeVariant.Warning
    "failed", "canceled", "cancelled", "past_due", "overdue" -> BadgeVariant.Danger
    else -> BadgeVariant.Muted
}

private fun String.toCardAccent(): CardAccent = when (this.lowercase(Locale.US)) {
    "past_due", "overdue", "failed", "canceled", "cancelled" -> CardAccent.Red
    "partial", "partially_paid", "pending", "processing" -> CardAccent.Yellow
    "unpaid" -> CardAccent.Orange
    else -> CardAccent.None
}

private fun String?.toDisplayDate(): String {
    if (this.isNullOrBlank()) return "-"
    return try {
        LocalDate.parse(this).format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
    } catch (_: DateTimeParseException) {
        this
    }
}

private fun Double.asCurrency(): String = NumberFormat.getCurrencyInstance(Locale.US).format(this)
