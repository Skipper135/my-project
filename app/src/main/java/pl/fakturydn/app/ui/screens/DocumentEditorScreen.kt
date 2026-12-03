package pl.fakturydn.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pl.fakturydn.app.data.local.ClientEntity
import pl.fakturydn.app.data.model.DocumentStatus
import pl.fakturydn.app.data.model.DocumentType
import pl.fakturydn.app.data.model.PaymentMethod
import pl.fakturydn.app.domain.AmountInWordsPl
import pl.fakturydn.app.domain.DnLegalDefaults
import pl.fakturydn.app.domain.PolishFormatters
import pl.fakturydn.app.ui.components.EpochDayDatePickerDialog
import pl.fakturydn.app.ui.theme.BrandTeal
import pl.fakturydn.app.ui.theme.OutlineSubtle
import pl.fakturydn.app.ui.theme.StatusDanger
import pl.fakturydn.app.ui.theme.StatusDangerBg
import pl.fakturydn.app.ui.theme.StatusWarning
import pl.fakturydn.app.ui.theme.StatusWarningBg
import pl.fakturydn.app.ui.viewmodel.DocumentEditorState
import pl.fakturydn.app.ui.viewmodel.DocumentEditorViewModel
import pl.fakturydn.app.ui.viewmodel.EditableItem

private enum class DateTarget {
    ISSUE, SALE, DUE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DocumentEditorScreen(
    state: DocumentEditorState,
    savedClients: List<ClientEntity>,
    viewModel: DocumentEditorViewModel,
    onBack: () -> Unit,
    onGoToSettings: () -> Unit,
    onSaved: (Long) -> Unit
) {
    var activeDatePicker by remember { mutableStateOf<DateTarget?>(null) }
    var showClientPicker by remember { mutableStateOf(false) }
    var showVatOptions by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val titlePrefix = if (state.editingInvoiceId > 0L) "Edycja" else "Nowy dokument"
                    Text("$titlePrefix • ${state.type.labelPl}")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Razem do zapłaty", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = AmountInWordsPl.toWords(state.totalGrosze),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = PolishFormatters.formatGrosze(state.totalGrosze),
                            style = MaterialTheme.typography.headlineSmall,
                            color = BrandTeal
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.save(onSaved) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandTeal)
                    ) {
                        Text("Zapisz dokument i generuj PDF")
                    }
                }
            }
        }
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.sellerProfile.fullName.isBlank()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onGoToSettings),
                        colors = CardDefaults.cardColors(containerColor = StatusWarningBg),
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Brak danych sprzedawcy!",
                                style = MaterialTheme.typography.titleMedium,
                                color = StatusWarning
                            )
                            Text(
                                text = "Kliknij tutaj, aby uzupełnić swoje imię, nazwisko i adres w Ustawieniach.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            if (state.errorMessage != null) {
                item {
                    Surface(
                        color = StatusDangerBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage,
                            color = StatusDanger,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Document type & number
            item {
                EditorSectionCard(title = "Typ i numer dokumentu") {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        DocumentType.entries.forEachIndexed { index, docType ->
                            SegmentedButton(
                                selected = state.type == docType,
                                onClick = { viewModel.setDocumentType(docType) },
                                shape = SegmentedButtonDefaults.itemShape(index, DocumentType.entries.size)
                            ) {
                                Text(docType.labelPl)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = state.number,
                        onValueChange = viewModel::updateNumber,
                        label = { Text("Numer dokumentu") },
                        trailingIcon = {
                            IconButton(onClick = viewModel::regenerateNumber) {
                                Icon(Icons.Default.Refresh, contentDescription = "Zaproponuj numer")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = state.issueCity,
                        onValueChange = viewModel::updateIssueCity,
                        label = { Text("Miejsce wystawienia (opcjonalnie)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Status dokumentu", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(DocumentStatus.ISSUED, DocumentStatus.PAID, DocumentStatus.DRAFT).forEach { status ->
                            FilterChip(
                                selected = state.status == status,
                                onClick = { viewModel.setStatus(status) },
                                label = { Text(status.labelPl) }
                            )
                        }
                    }
                }
            }

            // Dates & payment
            item {
                EditorSectionCard(title = "Daty i płatność") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateFieldButton(
                            label = "Data wystawienia",
                            epochDay = state.issueDateEpochDay,
                            onClick = { activeDatePicker = DateTarget.ISSUE },
                            modifier = Modifier.weight(1f)
                        )
                        DateFieldButton(
                            label = "Data sprzedaży",
                            epochDay = state.saleDateEpochDay,
                            onClick = { activeDatePicker = DateTarget.SALE },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    DateFieldButton(
                        label = "Termin płatności",
                        epochDay = state.dueDateEpochDay,
                        onClick = { activeDatePicker = DateTarget.DUE },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Dziś", 7 to "+7 dni", 14 to "+14 dni", 30 to "+30 dni").forEach { (days, label) ->
                            FilterChip(
                                selected = state.dueDateEpochDay == state.issueDateEpochDay + days,
                                onClick = { viewModel.setDueDate(state.issueDateEpochDay + days) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Sposób płatności", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMethod.entries.forEach { method ->
                            FilterChip(
                                selected = state.paymentMethod == method,
                                onClick = { viewModel.setPaymentMethod(method) },
                                label = { Text(method.labelPl) }
                            )
                        }
                    }
                }
            }

            // Buyer
            item {
                EditorSectionCard(
                    title = "Nabywca",
                    headerAction = {
                        if (savedClients.isNotEmpty()) {
                            TextButton(onClick = { showClientPicker = true }) {
                                Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Wybierz")
                            }
                        }
                    }
                ) {
                    OutlinedTextField(
                        value = state.buyerName,
                        onValueChange = viewModel::updateBuyerName,
                        label = { Text("Nazwa firmy lub imię i nazwisko *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.buyerAddress,
                        onValueChange = viewModel::updateBuyerAddress,
                        label = { Text("Adres nabywcy (ulica, kod, miasto)") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.buyerNip,
                        onValueChange = viewModel::updateBuyerNip,
                        label = { Text("NIP nabywcy (opcjonalnie)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setSaveBuyerToClients(!state.saveBuyerToClients) }
                            .padding(top = 6.dp)
                    ) {
                        Checkbox(
                            checked = state.saveBuyerToClients,
                            onCheckedChange = viewModel::setSaveBuyerToClients
                        )
                        Text(
                            text = "Zapisz nabywcę w książce kontrahentów",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Line items
            item {
                EditorSectionCard(
                    title = "Pozycje na dokumencie (${state.items.size})",
                    headerAction = {
                        TextButton(onClick = viewModel::addItem) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Dodaj pozycję")
                        }
                    }
                ) {
                    state.items.forEachIndexed { idx, item ->
                        if (idx > 0) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = OutlineSubtle)
                        }
                        EditableItemBlock(
                            index = idx + 1,
                            item = item,
                            canDelete = state.items.size > 1,
                            onUpdate = { transform -> viewModel.updateItem(item.uid, transform) },
                            onDelete = { viewModel.removeItem(item.uid) }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = viewModel::addItem,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dodaj kolejną pozycję")
                    }
                }
            }

            // VAT basis & notes
            item {
                EditorSectionCard(title = "Zwolnienie z VAT i uwagi") {
                    Box {
                        OutlinedTextField(
                            value = state.vatExemptionBasis,
                            onValueChange = viewModel::updateVatBasis,
                            label = { Text("Podstawa zwolnienia z VAT / adnotacja") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box {
                        TextButton(onClick = { showVatOptions = true }) {
                            Text("Wybierz z gotowych podstaw prawnych")
                        }
                        DropdownMenu(
                            expanded = showVatOptions,
                            onDismissRequest = { showVatOptions = false }
                        ) {
                            DnLegalDefaults.vatExemptionOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        viewModel.updateVatBasis(option)
                                        showVatOptions = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.notes,
                        onValueChange = viewModel::updateNotes,
                        label = { Text("Uwagi dodatkowe (opcjonalnie)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    activeDatePicker?.let { target ->
        val current = when (target) {
            DateTarget.ISSUE -> state.issueDateEpochDay
            DateTarget.SALE -> state.saleDateEpochDay
            DateTarget.DUE -> state.dueDateEpochDay
        }
        EpochDayDatePickerDialog(
            initialEpochDay = current,
            onDismiss = { activeDatePicker = null },
            onDateSelected = { chosen ->
                when (target) {
                    DateTarget.ISSUE -> viewModel.setIssueDate(chosen)
                    DateTarget.SALE -> viewModel.setSaleDate(chosen)
                    DateTarget.DUE -> viewModel.setDueDate(chosen)
                }
            }
        )
    }

    if (showClientPicker) {
        AlertDialog(
            onDismissRequest = { showClientPicker = false },
            title = { Text("Wybierz kontrahenta") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(savedClients, key = { it.id }) { client ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectClient(client)
                                    showClientPicker = false
                                },
                            border = BorderStroke(1.dp, OutlineSubtle),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(client.name, style = MaterialTheme.typography.titleMedium)
                                if (client.formattedAddress.isNotBlank()) {
                                    Text(client.formattedAddress, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (client.nip.isNotBlank()) {
                                    Text("NIP: ${client.nip}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showClientPicker = false }) {
                    Text("Zamknij")
                }
            }
        )
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = BrandTeal)
                headerAction?.invoke()
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun DateFieldButton(
    label: String,
    epochDay: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, OutlineSubtle),
        color = Color(0xFFFAFBFB)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(PolishFormatters.formatDate(epochDay), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            }
            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp), tint = BrandTeal)
        }
    }
}

@Composable
private fun EditableItemBlock(
    index: Int,
    item: EditableItem,
    canDelete: Boolean,
    onUpdate: ((EditableItem) -> EditableItem) -> Unit,
    onDelete: () -> Unit
) {
    var showUnitsMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pozycja #$index", style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = PolishFormatters.formatGrosze(item.totalGrosze),
                    style = MaterialTheme.typography.titleMedium,
                    color = BrandTeal
                )
                if (canDelete) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Usuń pozycję", tint = StatusDanger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        OutlinedTextField(
            value = item.name,
            onValueChange = { text -> onUpdate { it.copy(name = text) } },
            label = { Text("Nazwa towaru lub usługi *") },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = item.quantityText,
                onValueChange = { text -> onUpdate { it.copy(quantityText = text) } },
                label = { Text("Ilość") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            Box(modifier = Modifier.weight(0.9f)) {
                OutlinedTextField(
                    value = item.unit,
                    onValueChange = { text -> onUpdate { it.copy(unit = text) } },
                    label = { Text("J.m.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        TextButton(onClick = { showUnitsMenu = true }, contentPadding = PaddingValues(0.dp)) {
                            Text("▼")
                        }
                    }
                )
                DropdownMenu(
                    expanded = showUnitsMenu,
                    onDismissRequest = { showUnitsMenu = false }
                ) {
                    DnLegalDefaults.commonUnits.forEach { u ->
                        DropdownMenuItem(
                            text = { Text(u) },
                            onClick = {
                                onUpdate { it.copy(unit = u) }
                                showUnitsMenu = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = item.unitPriceText,
                onValueChange = { text -> onUpdate { it.copy(unitPriceText = text) } },
                label = { Text("Cena (zł) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1.3f)
            )
        }
    }
}
