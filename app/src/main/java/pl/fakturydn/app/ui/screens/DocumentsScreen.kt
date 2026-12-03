package pl.fakturydn.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import pl.fakturydn.app.data.local.InvoiceWithItems
import pl.fakturydn.app.data.model.DocumentStatus
import pl.fakturydn.app.data.model.DocumentType
import pl.fakturydn.app.ui.components.InvoiceRowCard
import pl.fakturydn.app.ui.theme.BrandTeal

private enum class DocumentFilter(val label: String) {
    ALL("Wszystkie"),
    INVOICES("Faktury"),
    BILLS("Rachunki"),
    UNPAID("Do zapłaty"),
    PAID("Opłacone")
}

@Composable
fun DocumentsScreen(
    invoices: List<InvoiceWithItems>,
    onOpenInvoice: (Long) -> Unit,
    onCreateDocument: (DocumentType) -> Unit,
    onMarkPaid: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(DocumentFilter.ALL) }
    var showCreateMenu by remember { mutableStateOf(false) }

    val filtered = remember(invoices, searchQuery, selectedFilter) {
        invoices.filter { item ->
            val inv = item.invoice
            val matchesFilter = when (selectedFilter) {
                DocumentFilter.ALL -> true
                DocumentFilter.INVOICES -> inv.type == DocumentType.INVOICE
                DocumentFilter.BILLS -> inv.type == DocumentType.BILL
                DocumentFilter.UNPAID -> inv.status == DocumentStatus.ISSUED
                DocumentFilter.PAID -> inv.status == DocumentStatus.PAID
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                inv.number.contains(q, ignoreCase = true) ||
                inv.buyerName.contains(q, ignoreCase = true) ||
                inv.buyerNip.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            Box {
                FloatingActionButton(
                    onClick = { showCreateMenu = true },
                    containerColor = BrandTeal,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Wystaw dokument")
                }
                DropdownMenu(
                    expanded = showCreateMenu,
                    onDismissRequest = { showCreateMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Nowa faktura") },
                        onClick = {
                            showCreateMenu = false
                            onCreateDocument(DocumentType.INVOICE)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Nowy rachunek") },
                        onClick = {
                            showCreateMenu = false
                            onCreateDocument(DocumentType.BILL)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Dokumenty sprzedaży",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Szukaj po numerze, nabywcy, NIP...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Wyczyść")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DocumentFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (invoices.isEmpty()) {
                            "Nie masz jeszcze żadnych faktur ani rachunków."
                        } else {
                            "Brak dokumentów pasujących do filtrów."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filtered, key = { it.invoice.id }) { item ->
                        InvoiceRowCard(
                            item = item,
                            onClick = { onOpenInvoice(item.invoice.id) },
                            onTogglePaid = { onMarkPaid(item.invoice.id) }
                        )
                    }
                }
            }
        }
    }
}
