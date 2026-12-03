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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pl.fakturydn.app.data.local.ManualSaleEntity
import pl.fakturydn.app.data.repository.SalesRegisterEntry
import pl.fakturydn.app.domain.PolishFormatters
import pl.fakturydn.app.domain.QuarterLimitStatus
import pl.fakturydn.app.domain.YearQuarter
import pl.fakturydn.app.pdf.CsvExportHelper
import pl.fakturydn.app.pdf.DocumentShareHelper
import pl.fakturydn.app.ui.components.EpochDayDatePickerDialog
import pl.fakturydn.app.ui.components.QuarterLimitCard
import pl.fakturydn.app.ui.theme.BrandTeal
import pl.fakturydn.app.ui.theme.OutlineSubtle
import pl.fakturydn.app.ui.theme.StatusDanger

@Composable
fun SalesRegisterScreen(
    selectedQuarter: YearQuarter,
    limitStatus: QuarterLimitStatus,
    allEntries: List<SalesRegisterEntry>,
    onPreviousQuarter: () -> Unit,
    onNextQuarter: () -> Unit,
    onAddManualSale: (Long, String, Long, String) -> Unit,
    onDeleteManualSale: (ManualSaleEntity) -> Unit,
    onOpenInvoice: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }

    val quarterEntries = remember(allEntries, selectedQuarter) {
        val start = selectedQuarter.startEpochDay
        val end = selectedQuarter.endEpochDay
        allEntries
            .filter { it.saleDateEpochDay in start..end }
            .sortedBy { it.saleDateEpochDay }
    }

    // Precompute running cumulative sums
    val entriesWithCumulative = remember(quarterEntries) {
        var acc = 0L
        quarterEntries.map { entry ->
            acc += entry.amountGrosze
            entry to acc
        }.reversed()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Uproszczona ewidencja sprzedaży", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Zestawienie sprzedaży wg daty powstania przychodu (dokumenty wystawione/opłacone oraz wpisy ręczne).",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            QuarterLimitCard(
                status = limitStatus,
                onPreviousQuarter = onPreviousQuarter,
                onNextQuarter = onNextQuarter
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandTeal)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Wpis bez faktury")
                }
                OutlinedButton(
                    onClick = {
                        val file = CsvExportHelper.exportQuarterToCsvFile(
                            context = context,
                            entries = allEntries,
                            quarter = selectedQuarter
                        )
                        DocumentShareHelper.shareFile(
                            context = context,
                            file = file,
                            mimeType = "text/csv",
                            chooserTitle = "Eksportuj ewidencję ${selectedQuarter.label}"
                        )
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Eksport CSV")
                }
            }
        }

        if (entriesWithCumulative.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, OutlineSubtle)
                ) {
                    Text(
                        text = "Brak zapisów sprzedaży w kwartale ${selectedQuarter.label}.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            itemsIndexed(entriesWithCumulative, key = { _, pair -> pair.first.idKey }) { _, (entry, cumulative) ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = entry is SalesRegisterEntry.DocumentEntry) {
                            if (entry is SalesRegisterEntry.DocumentEntry) {
                                onOpenInvoice(entry.invoice.id)
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, OutlineSubtle),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = PolishFormatters.formatDate(entry.saleDateEpochDay),
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandTeal
                            )
                            Text(
                                text = entry.documentOrTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = entry.counterParty,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = PolishFormatters.formatGrosze(entry.amountGrosze),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrandTeal
                            )
                            Text(
                                text = "Narast.: ${PolishFormatters.formatGrosze(cumulative)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (entry is SalesRegisterEntry.ManualEntry) {
                            IconButton(
                                onClick = { onDeleteManualSale(entry.entry) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Usuń wpis",
                                    tint = StatusDanger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddManualSaleDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { date, desc, amount, notes ->
                onAddManualSale(date, desc, amount, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddManualSaleDialog(
    onDismiss: () -> Unit,
    onConfirm: (Long, String, Long, String) -> Unit
) {
    var dateEpochDay by remember { mutableStateOf(PolishFormatters.currentEpochDay()) }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nowy wpis do ewidencji") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, OutlineSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Data sprzedaży", style = MaterialTheme.typography.labelSmall)
                            Text(PolishFormatters.formatDate(dateEpochDay), style = MaterialTheme.typography.bodyLarge)
                        }
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; error = null },
                    label = { Text("Opis sprzedaży / towar / usługa *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("Kwota przychodu (zł) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Uwagi / klient (opcjonalnie)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = StatusDanger, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = PolishFormatters.parsePlnToGrosze(amountText)
                    when {
                        description.isBlank() -> error = "Podaj opis sprzedaży."
                        amount == null || amount <= 0L -> error = "Podaj poprawną kwotę."
                        else -> onConfirm(dateEpochDay, description, amount, notes)
                    }
                }
            ) {
                Text("Dodaj")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )

    if (showDatePicker) {
        EpochDayDatePickerDialog(
            initialEpochDay = dateEpochDay,
            onDismiss = { showDatePicker = false },
            onDateSelected = { dateEpochDay = it }
        )
    }
}
