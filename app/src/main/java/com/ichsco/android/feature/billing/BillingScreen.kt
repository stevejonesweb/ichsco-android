package org.ichoose.app.feature.billing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.ichoose.app.app.MobileRepository
import org.ichoose.app.core.design.IchscoThemeTokens
import org.ichoose.app.core.design.components.BadgeVariant
import org.ichoose.app.core.design.components.ButtonVariant
import org.ichoose.app.core.design.components.CardAccent
import org.ichoose.app.core.design.components.IchscoBadge
import org.ichoose.app.core.design.components.IchscoButton
import org.ichoose.app.core.design.components.IchscoCard
import org.ichoose.app.core.design.components.IchscoEmptyState
import org.ichoose.app.core.design.components.IchscoStatusBanner
import org.ichoose.app.core.design.tokens.SpacingTokens
import org.ichoose.app.core.network.InvoiceDto
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

@Composable
fun BillingScreen(
    repository: MobileRepository,
    onPayInvoice: (Long) -> Unit = {},
    onOpenInvoice: (Long) -> Unit = {},
) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var invoices by remember { mutableStateOf(emptyList<InvoiceDto>()) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        loading = true
        error = null
        repository.invoices()
            .onSuccess { invoices = it }
            .onFailure { error = it.message ?: "Failed to load invoices." }
        loading = false
    }

    when {
        loading -> BillingLoadingSkeleton()
        error != null -> BillingErrorState(
            message = error ?: "Failed to load invoices.",
            onRetry = { reloadKey++ },
        )
        invoices.isEmpty() -> BillingEmptyState()
        else -> BillingContent(
            invoices = invoices,
            onPayInvoice = onPayInvoice,
            onOpenInvoice = onOpenInvoice,
        )
    }
}

@Composable
private fun BillingLoadingSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(SpacingTokens.Lg),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md),
    ) {
        Text("Billing", style = MaterialTheme.typography.headlineMedium)
        repeat(4) {
            IchscoCard {
                Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
                    Text(
                        text = "Loading...",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Please wait",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun BillingErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(SpacingTokens.Lg),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md),
    ) {
        Text("Billing", style = MaterialTheme.typography.headlineMedium)
        IchscoStatusBanner(message = message, variant = BadgeVariant.Danger)
        IchscoButton(
            text = "Retry",
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BillingEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Text(
            text = "Billing",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(SpacingTokens.Lg),
        )
        IchscoEmptyState(
            title = "No invoices",
            message = "There are no invoices for your current session.",
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun BillingContent(
    invoices: List<InvoiceDto>,
    onPayInvoice: (Long) -> Unit,
    onOpenInvoice: (Long) -> Unit,
) {
    val uiInvoices = invoices.map { it.toUiModel() }
    val totalOutstanding = invoices.sumOf { it.balanceDue.coerceAtLeast(0.0) }
    val totalInvoiced = invoices.sumOf { it.total.coerceAtLeast(0.0) }
    val totalPaid = invoices.sumOf { it.amountPaid.coerceAtLeast(0.0) }
    val nextDueDate = invoices
        .filter { it.balanceDue > 0.0 }
        .mapNotNull { it.dueDate.asLocalDateOrNull() }
        .minOrNull()
    val paidCount = uiInvoices.count { it.balanceRaw <= 0.0 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(SpacingTokens.Lg),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Billing", style = MaterialTheme.typography.headlineMedium)
                IchscoBadge(
                    text = "${uiInvoices.size} TOTAL",
                    variant = BadgeVariant.Muted,
                )
            }
        }

        item {
            OutstandingBalanceCard(
                totalOutstanding = totalOutstanding,
                nextDueDate = nextDueDate,
                onPayNow = {
                    invoices.firstOrNull { it.balanceDue > 0.0 }?.let { onPayInvoice(it.id) }
                },
            )
        }

        item {
            SessionSnapshotCard(
                totalInvoiced = totalInvoiced,
                totalPaid = totalPaid,
                paidCount = paidCount,
                totalCount = uiInvoices.size,
            )
        }

        item {
            SectionHeader(
                title = "Invoice History",
                subtitle = "Tap any invoice for details or payment options.",
            )
        }

        items(uiInvoices, key = { it.id }) { invoice ->
            InvoiceCard(
                invoice = invoice,
                onPay = { onPayInvoice(invoice.id) },
                onDetails = { onOpenInvoice(invoice.id) },
            )
        }
    }
}

@Composable
private fun OutstandingBalanceCard(
    totalOutstanding: Double,
    nextDueDate: LocalDate?,
    onPayNow: () -> Unit,
) {
    IchscoCard(accent = CardAccent.Yellow) {
        Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "OUTSTANDING BALANCE",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
                IconCircle(
                    image = Icons.Filled.CreditCard,
                    contentDescription = "Outstanding balance",
                )
            }
            Text(
                text = totalOutstanding.asCurrency(),
                style = MaterialTheme.typography.headlineMedium,
            )

            val dueText = if (totalOutstanding > 0.0) {
                "Due ${nextDueDate?.format(DateTimeFormatter.ofPattern("MMM d, yyyy")) ?: "soon"}"
            } else {
                "You're all caught up!"
            }

            Text(
                text = dueText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (totalOutstanding > 0.0) {
                IchscoButton(
                    text = "Pay Now",
                    onClick = onPayNow,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SessionSnapshotCard(
    totalInvoiced: Double,
    totalPaid: Double,
    paidCount: Int,
    totalCount: Int,
) {
    IchscoCard(accent = CardAccent.Orange) {
        Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "PAYMENT SNAPSHOT",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
                IconCircle(
                    image = Icons.Filled.Schedule,
                    contentDescription = "Payment snapshot",
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
            ) {
                MetricPill(
                    label = "Invoiced",
                    value = totalInvoiced.asCurrency(),
                    modifier = Modifier.weight(1f),
                )
                MetricPill(
                    label = "Paid",
                    value = totalPaid.asCurrency(),
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "$paidCount of $totalCount invoices are fully paid",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Xs)) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun IconCircle(
    image: ImageVector,
    contentDescription: String,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = image,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun InvoiceCard(
    invoice: InvoiceCardUiModel,
    onPay: () -> Unit,
    onDetails: () -> Unit,
) {
    IchscoCard(accent = invoice.cardAccent) {
        Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Invoice #${invoice.id}",
                    style = MaterialTheme.typography.titleMedium,
                )
                IchscoBadge(text = invoice.statusLabel, variant = invoice.statusVariant)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Xs),
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = "Due date",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Due ${invoice.dueDateLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = invoice.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            InvoiceAmountGrid(invoice)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
            ) {
                if (invoice.showPayAction) {
                    IchscoButton(
                        text = "Pay",
                        onClick = onPay,
                        modifier = Modifier.weight(1f),
                    )
                }

                IchscoButton(
                    text = "Details",
                    onClick = onDetails,
                    modifier = if (invoice.showPayAction) Modifier.weight(1f) else Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Secondary,
                )
            }
        }
    }
}

@Composable
private fun InvoiceAmountGrid(invoice: InvoiceCardUiModel) {
    Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.Sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SpacingTokens.Sm),
        ) {
            MetricPill(label = "Total", value = invoice.totalLabel, modifier = Modifier.weight(1f))
            MetricPill(label = "Paid", value = invoice.paidLabel, modifier = Modifier.weight(1f))
        }
        MetricPill(
            label = "Balance Due",
            value = invoice.balanceLabel,
            modifier = Modifier.fillMaxWidth(),
            emphasize = true,
            tone = invoice.balanceTone,
        )
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    emphasize: Boolean = false,
    tone: MetricTone = MetricTone.Default,
) {
    val semantic = IchscoThemeTokens.semantic
    val valueColor = when (tone) {
        MetricTone.Default -> MaterialTheme.colorScheme.onSurface
        MetricTone.Success -> semantic.success
        MetricTone.Warning -> semantic.warning
        MetricTone.Danger -> semantic.danger
    }

    Column(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
            )
            .padding(SpacingTokens.Sm),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.Xs),
    ) {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
            color = valueColor,
        )
    }
}

private enum class MetricTone { Default, Success, Warning, Danger }

private data class InvoiceCardUiModel(
    val id: Long,
    val description: String,
    val dueDateLabel: String,
    val statusLabel: String,
    val statusVariant: BadgeVariant,
    val cardAccent: CardAccent,
    val totalLabel: String,
    val paidLabel: String,
    val balanceLabel: String,
    val balanceRaw: Double,
    val balanceTone: MetricTone,
    val showPayAction: Boolean,
)

private fun InvoiceDto.toUiModel(): InvoiceCardUiModel {
    val statusLower = status.lowercase(Locale.US)
    val statusVariant = statusLower.toBadgeVariant()
    val cardAccent = when (statusLower) {
        "past_due", "overdue" -> CardAccent.Red
        "partial", "partially_paid" -> CardAccent.Yellow
        "unpaid" -> CardAccent.Orange
        else -> CardAccent.None
    }

    val clampedBalance = balanceDue.coerceAtLeast(0.0)
    val balanceTone = when {
        clampedBalance <= 0.0 -> MetricTone.Success
        statusLower in setOf("past_due", "overdue") -> MetricTone.Danger
        statusLower in setOf("partial", "partially_paid") -> MetricTone.Warning
        else -> MetricTone.Default
    }

    return InvoiceCardUiModel(
        id = id,
        description = description?.ifBlank { "Invoice #$id" } ?: "Invoice #$id",
        dueDateLabel = dueDate?.asLocalDateOrNull()?.format(DateTimeFormatter.ofPattern("MMM d, yyyy")) ?: "-",
        statusLabel = status.replace('_', ' ').uppercase(Locale.US),
        statusVariant = statusVariant,
        cardAccent = cardAccent,
        totalLabel = total.coerceAtLeast(0.0).asCurrency(),
        paidLabel = amountPaid.coerceAtLeast(0.0).asCurrency(),
        balanceLabel = clampedBalance.asCurrency(),
        balanceRaw = clampedBalance,
        balanceTone = balanceTone,
        showPayAction = clampedBalance > 0.0 && statusLower != "paid",
    )
}

private fun String.toBadgeVariant(): BadgeVariant = when (this) {
    "paid" -> BadgeVariant.Success
    "unpaid" -> BadgeVariant.Muted
    "past_due", "overdue" -> BadgeVariant.Danger
    "partial", "partially_paid" -> BadgeVariant.Warning
    else -> BadgeVariant.Muted
}

private fun String?.asLocalDateOrNull(): LocalDate? {
    if (this.isNullOrBlank()) return null
    return try {
        LocalDate.parse(this)
    } catch (_: DateTimeParseException) {
        null
    }
}

private fun Double.asCurrency(): String = NumberFormat.getCurrencyInstance(Locale.US).format(this)
