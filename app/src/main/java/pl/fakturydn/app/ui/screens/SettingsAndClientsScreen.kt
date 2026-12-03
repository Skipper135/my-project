package pl.fakturydn.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.fakturydn.app.data.local.ClientEntity
import pl.fakturydn.app.data.model.SellerProfile
import pl.fakturydn.app.domain.DnLegalDefaults
import pl.fakturydn.app.domain.PolishFormatters
import pl.fakturydn.app.ui.theme.BrandTeal
import pl.fakturydn.app.ui.theme.OutlineSubtle
import pl.fakturydn.app.ui.theme.StatusDanger

@Composable
fun SettingsAndClientsScreen(
    sellerProfile: SellerProfile,
    clients: List<ClientEntity>,
    snackbarHostState: SnackbarHostState,
    onSaveProfile: (SellerProfile) -> Unit,
    onUpsertClient: (ClientEntity) -> Unit,
    onDeleteClient: (ClientEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Dane sprzedawcy", "Kontrahenci (${clients.size})")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text("Ustawienia i klienci", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(10.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            tabs.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    shape = SegmentedButtonDefaults.itemShape(index, tabs.size)
                ) {
                    Text(label)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 0) {
            SellerSettingsForm(
                sellerProfile = sellerProfile,
                snackbarHostState = snackbarHostState,
                onSaveProfile = onSaveProfile
            )
        } else {
            ClientsDirectoryTab(
                clients = clients,
                onUpsertClient = onUpsertClient,
                onDeleteClient = onDeleteClient
            )
        }
    }
}

@Composable
private fun SellerSettingsForm(
    sellerProfile: SellerProfile,
    snackbarHostState: SnackbarHostState,
    onSaveProfile: (SellerProfile) -> Unit
) {
    val scope = rememberCoroutineScope()

    var fullName by remember(sellerProfile) { mutableStateOf(sellerProfile.fullName) }
    var businessAlias by remember(sellerProfile) { mutableStateOf(sellerProfile.businessAlias) }
    var street by remember(sellerProfile) { mutableStateOf(sellerProfile.streetAndNumber) }
    var postalCity by remember(sellerProfile) { mutableStateOf(sellerProfile.postalCodeAndCity) }
    var nipOrPesel by remember(sellerProfile) { mutableStateOf(sellerProfile.nipOrPesel) }
    var bankAccount by remember(sellerProfile) { mutableStateOf(sellerProfile.bankAccountNumber) }
    var bankName by remember(sellerProfile) { mutableStateOf(sellerProfile.bankName) }
    var email by remember(sellerProfile) { mutableStateOf(sellerProfile.email) }
    var phone by remember(sellerProfile) { mutableStateOf(sellerProfile.phone) }
    var issueCity by remember(sellerProfile) { mutableStateOf(sellerProfile.issueCity) }
    var vatBasis by remember(sellerProfile) { mutableStateOf(sellerProfile.defaultVatExemption) }
    var limitText by remember(sellerProfile) {
        mutableStateOf(PolishFormatters.formatGroszeForInput(sellerProfile.quarterlyLimitGrosze))
    }
    var showVatDropdown by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, OutlineSubtle),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Twoje dane na fakturach i rachunkach", style = MaterialTheme.typography.titleMedium, color = BrandTeal)
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Imię i nazwisko *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = businessAlias,
                        onValueChange = { businessAlias = it },
                        label = { Text("Nazwa handlowa / marka (opcjonalnie)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = street,
                        onValueChange = { street = it },
                        label = { Text("Ulica i numer domu/lokalu *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = postalCity,
                        onValueChange = { postalCity = it },
                        label = { Text("Kod pocztowy i miejscowość *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nipOrPesel,
                        onValueChange = { nipOrPesel = it },
                        label = { Text("NIP lub PESEL (opcjonalnie)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = issueCity,
                        onValueChange = { issueCity = it },
                        label = { Text("Domyślne miejsce wystawienia") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, OutlineSubtle),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Płatność i kontakt", style = MaterialTheme.typography.titleMedium, color = BrandTeal)
                    OutlinedTextField(
                        value = bankAccount,
                        onValueChange = { bankAccount = it },
                        label = { Text("Numer konta bankowego (NRB / IBAN)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it },
                        label = { Text("Nazwa banku (opcjonalnie)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Telefon (opcjonalnie)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("E-mail (opcjonalnie)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, OutlineSubtle),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Podatki i limit kwartalny DN", style = MaterialTheme.typography.titleMedium, color = BrandTeal)
                    OutlinedTextField(
                        value = vatBasis,
                        onValueChange = { vatBasis = it },
                        label = { Text("Domyślna podstawa zwolnienia z VAT") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box {
                        TextButton(onClick = { showVatDropdown = true }) {
                            Text("Wybierz z szablonów VAT")
                        }
                        DropdownMenu(
                            expanded = showVatDropdown,
                            onDismissRequest = { showVatDropdown = false }
                        ) {
                            DnLegalDefaults.vatExemptionOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        vatBasis = option
                                        showVatDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { Text("Limit przychodu na kwartał (zł)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = {
                            limitText = PolishFormatters.formatGroszeForInput(DnLegalDefaults.DEFAULT_QUARTERLY_LIMIT_GROSZE)
                        }
                    ) {
                        Text("Przywróć limit 2026 (10 813,50 zł / kwartał)")
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    val parsedLimit = PolishFormatters.parsePlnToGrosze(limitText)
                        ?.takeIf { it > 0L }
                        ?: DnLegalDefaults.DEFAULT_QUARTERLY_LIMIT_GROSZE
                    onSaveProfile(
                        SellerProfile(
                            fullName = fullName,
                            businessAlias = businessAlias,
                            streetAndNumber = street,
                            postalCodeAndCity = postalCity,
                            nipOrPesel = nipOrPesel,
                            bankAccountNumber = bankAccount,
                            bankName = bankName,
                            email = email,
                            phone = phone,
                            defaultVatExemption = vatBasis,
                            issueCity = issueCity,
                            quarterlyLimitGrosze = parsedLimit
                        )
                    )
                    scope.launch {
                        snackbarHostState.showSnackbar("Zapisano dane sprzedawcy")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandTeal)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Zapisz ustawienia")
            }
        }
    }
}

@Composable
private fun ClientsDirectoryTab(
    clients: List<ClientEntity>,
    onUpsertClient: (ClientEntity) -> Unit,
    onDeleteClient: (ClientEntity) -> Unit
) {
    var editingClient by remember { mutableStateOf<ClientEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = {
                editingClient = null
                showDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BrandTeal)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Dodaj kontrahenta")
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (clients.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Brak zapisanych kontrahentów. Dodaj stałych klientów, aby szybko wybierać ich na fakturach.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(clients, key = { it.id }) { client ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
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
                                Text(client.name, style = MaterialTheme.typography.titleMedium)
                                if (client.formattedAddress.isNotBlank()) {
                                    Text(client.formattedAddress, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (client.nip.isNotBlank()) {
                                    Text("NIP: ${client.nip}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingClient = client
                                    showDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edytuj")
                                }
                                IconButton(onClick = { onDeleteClient(client) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Usuń", tint = StatusDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        ClientEditorDialog(
            initial = editingClient,
            onDismiss = { showDialog = false },
            onSave = { client ->
                onUpsertClient(client)
                showDialog = false
            }
        )
    }
}

@Composable
private fun ClientEditorDialog(
    initial: ClientEntity?,
    onDismiss: () -> Unit,
    onSave: (ClientEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var addr1 by remember { mutableStateOf(initial?.addressLine1 ?: "") }
    var addr2 by remember { mutableStateOf(initial?.addressLine2 ?: "") }
    var nip by remember { mutableStateOf(initial?.nip ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nowy kontrahent" else "Edytuj kontrahenta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nazwa / Imię i nazwisko *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = addr1,
                    onValueChange = { addr1 = it },
                    label = { Text("Ulica i numer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = addr2,
                    onValueChange = { addr2 = it },
                    label = { Text("Kod pocztowy i miasto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nip,
                    onValueChange = { nip = it },
                    label = { Text("NIP (opcjonalnie)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-mail (opcjonalnie)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Telefon (opcjonalnie)") },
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
                    if (name.isBlank()) {
                        error = "Podaj nazwę kontrahenta."
                    } else {
                        onSave(
                            ClientEntity(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                addressLine1 = addr1.trim(),
                                addressLine2 = addr2.trim(),
                                nip = nip.trim(),
                                email = email.trim(),
                                phone = phone.trim()
                            )
                        )
                    }
                }
            ) {
                Text("Zapisz")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}
