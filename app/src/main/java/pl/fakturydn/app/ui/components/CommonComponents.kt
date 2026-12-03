package pl.fakturydn.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.fakturydn.app.data.local.InvoiceWithItems
import pl.fakturydn.app.data.model.DocumentStatus
import pl.fakturydn.app.data.model.DocumentType
import pl.fakturydn.app.domain.LimitAlertLevel
import pl.fakturydn.app.domain.PolishFormatters
import pl.fakturydn.app.domain.QuarterLimitStatus
import pl.fakturydn.app.domain.YearQuarter
import pl.fakturydn.app.ui.theme.BrandTeal
import pl.fakturydn.app.ui.theme.BrandTealContainer
import pl.fakturydn.app.ui.theme.OutlineSubtle
import pl.fakturydn.app.ui.theme.StatusDanger
import pl.fakturydn.app.ui.theme.StatusDangerBg
import pl.fakturydn.app.ui.theme.StatusNeutral
import pl.fakturydn.app.ui.theme.StatusNeutralBg
import pl.fakturydn.app.ui.theme.StatusSafe
import pl.fakturydn.app.ui.theme.StatusSafeBg
import pl.fakturydn.app.ui.theme.StatusWarning
import pl.fakturydn.app.ui.theme.StatusWarningBg
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun QuarterSelectorHeader(
    quarter: YearQuarter,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(onClick = onPrevious, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Poprzedni kwartał"
            )
        }
        Surface(
            color = BrandTealContainer,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = quarter.label,
                style = MaterialTheme.typography.labelLarge,
                color = BrandTeal,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
        IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Następny kwartał"
            )
        }
    }
}

@Composable
fun QuarterLimitCard(
    status: QuarterLimitStatus,
    onPreviousQuarter: () -> Unit,
    onNextQuarter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (accentColor, badgeBg, statusText) = when (status.alertLevel) {
        LimitAlertLevel.SAFE -> Triple(StatusSafe, StatusSafeBg, "W limicie (${status.percentageInt}%)")
        LimitAlertLevel.WARNING -> Triple(StatusWarning, StatusWarningBg, "Blisko limitu (${status.percentageInt}%)")
        LimitAlertLevel.EXCEEDED -> Triple(StatusDanger, StatusDangerBg, "Limit przekroczony!")
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, OutlineSubtle),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Limit przychodu DN",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Rozliczenie kwartalne (225% płacy min.)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                QuarterSelectorHeader(
                    quarter = status.quarter,
                    onPrevious = onPreviousQuarter,
                    onNext = onNextQuarter
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = PolishFormatters.formatGrosze(status.revenueGrosze),
                        style = MaterialTheme.typography.headlineSmall,
                        color = accentColor
                    )
                    Text(
                        text = "z limitu ${PolishFormatters.formatGrosze(status.limitGrosze)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { status.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = accentColor,
                trackColor = Color(0xFFE9EEF1)
            )

            Spacer(modifier = Modifier.height(10.dp))

            when (status.alertLevel) {
                LimitAlertLevel.EXCEEDED -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = StatusDanger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Przekroczono limit o ${PolishFormatters.formatGrosze(status.exceededByGrosze)}. Od dnia przekroczenia masz 7 dni na rejestrację działalności w CEIDG.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusDanger
                        )
                    }
                }
                LimitAlertLevel.WARNING -> {
                    Text(
                        text = "Pozostało tylko ${PolishFormatters.formatGrosze(status.remainingGrosze)} w tym kwartale.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusWarning
                    )
                }
                LimitAlertLevel.SAFE -> {
                    Text(
                        text = "Pozostało do limitu: ${PolishFormatters.formatGrosze(status.remainingGrosze)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
fun DocumentStatusBadge(status: DocumentStatus, modifier: Modifier = Modifier) {
    val (textColor, bgColor) = when (status) {
        DocumentStatus.PAID -> StatusSafe to StatusSafeBg
        DocumentStatus.ISSUED -> StatusWarning to StatusWarningBg
        DocumentStatus.DRAFT -> StatusNeutral to StatusNeutralBg
        DocumentStatus.CANCELLED -> StatusDanger to StatusDangerBg
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Text(
            text = status.labelPl,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun InvoiceRowCard(
    item: InvoiceWithItems,
    onClick: () -> Unit,
    onTogglePaid: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val inv = item.invoice
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, OutlineSubtle),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val typeBg = if (inv.type == DocumentType.INVOICE) BrandTealContainer else Color(0xFFE8EEF5)
                    val typeFg = if (inv.type == DocumentType.INVOICE) BrandTeal else Color(0xFF2E5A88)
                    Box(
                        modifier = Modifier
                            .background(typeBg, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = inv.type.labelPl,
                            style = MaterialTheme.typography.labelSmall,
                            color = typeFg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = inv.number,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DocumentStatusBadge(status = inv.status)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = inv.buyerName.ifBlank { "Brak nazwy nabywcy" },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Wystawiono: ${PolishFormatters.formatDate(inv.issueDateEpochDay)}  •  Sprzedaż: ${PolishFormatters.formatDate(inv.saleDateEpochDay)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onTogglePaid != null && inv.status == DocumentStatus.ISSUED) {
                        IconButton(onClick = onTogglePaid, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Oznacz jako opłaconą",
                                tint = StatusSafe,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = PolishFormatters.formatGrosze(inv.totalGrosze),
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandTeal
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpochDayDatePickerDialog(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit
) {
    val initialMillis = LocalDate.ofEpochDay(initialEpochDay)
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selected = state.selectedDateMillis
                    if (selected != null) {
                        val date = Instant.ofEpochMilli(selected)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        onDateSelected(date.toEpochDay())
                    }
                    onDismiss()
                }
            ) {
                Text("Wybierz")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    ) {
        DatePicker(state = state)
    }
}
