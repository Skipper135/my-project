package pl.fakturydn.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.fakturydn.app.data.model.DocumentStatus
import pl.fakturydn.app.data.model.DocumentType
import pl.fakturydn.app.domain.PolishFormatters
import pl.fakturydn.app.ui.components.InvoiceRowCard
import pl.fakturydn.app.ui.components.QuarterLimitCard
import pl.fakturydn.app.ui.theme.BrandTeal
import pl.fakturydn.app.ui.theme.BrandTealContainer
import pl.fakturydn.app.ui.theme.OutlineSubtle
import pl.fakturydn.app.ui.theme.StatusWarning
import pl.fakturydn.app.ui.theme.StatusWarningBg
import pl.fakturydn.app.ui.viewmodel.MainUiState

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onPreviousQuarter: () -> Unit,
    onNextQuarter: () -> Unit,
    onCreateDocument: (DocumentType) -> Unit,
    onOpenInvoice: (Long) -> Unit,
    onMarkPaid: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRegister: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unpaidInvoices = uiState.invoices.filter { it.invoice.status == DocumentStatus.ISSUED }
    val unpaidSum = unpaidInvoices.sumOf { it.invoice.totalGrosze }
    val paidCount = uiState.invoices.count { it.invoice.status == DocumentStatus.PAID }
    val recentInvoices = uiState.invoices.take(5)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Faktury DN",
                    style = MaterialTheme.typography.headlineSmall,
                    color = BrandTeal
                )
                Text(
                    text = if (uiState.sellerProfile.fullName.isNotBlank()) {
                        "Sprzedawca: ${uiState.sellerProfile.fullName}"
                    } else {
                        "Działalność nierejestrowana • Faktury i rachunki"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (!uiState.sellerProfile.isConfigured) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSettings),
                    colors = CardDefaults.cardColors(containerColor = StatusWarningBg),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = StatusWarning,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Uzupełnij dane sprzedawcy",
                                style = MaterialTheme.typography.titleMedium,
                                color = StatusWarning
                            )
                            Text(
                                text = "Dodaj imię, nazwisko, adres i numer konta przed wystawieniem pierwszej faktury.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        item {
            QuarterLimitCard(
                status = uiState.quarterLimitStatus,
                onPreviousQuarter = onPreviousQuarter,
                onNextQuarter = onNextQuarter
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickStatCard(
                    title = "Do zapłaty (${unpaidInvoices.size})",
                    value = PolishFormatters.formatGrosze(unpaidSum),
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    title = "Opłacone dok.",
                    value = "$paidCount",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Szybkie wystawianie",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onCreateDocument(DocumentType.INVOICE) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandTeal)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nowa faktura")
                    }
                    OutlinedButton(
                        onClick = { onCreateDocument(DocumentType.BILL) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BrandTeal)
                    ) {
                        Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nowy rachunek")
                    }
                }
                OutlinedButton(
                    onClick = onOpenRegister,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Uproszczona ewidencja sprzedaży (CSV)")
                }
            }
        }

        item {
            Text(
                text = "Ostatnie dokumenty",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (recentInvoices.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, OutlineSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Brak wystawionych dokumentów",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Kliknij „Nowa faktura” lub „Nowy rachunek”, aby wygenerować swój pierwszy dokument PDF.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            items(recentInvoices, key = { it.invoice.id }) { item ->
                InvoiceRowCard(
                    item = item,
                    onClick = { onOpenInvoice(item.invoice.id) },
                    onTogglePaid = { onMarkPaid(item.invoice.id) }
                )
            }
        }
    }
}

@Composable
private fun QuickStatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, OutlineSubtle),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = BrandTeal
            )
        }
    }
}
