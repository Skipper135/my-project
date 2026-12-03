package pl.fakturydn.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.fakturydn.app.data.local.InvoiceWithItems
import pl.fakturydn.app.data.model.DocumentStatus
import pl.fakturydn.app.domain.AmountInWordsPl
import pl.fakturydn.app.domain.PolishFormatters
import pl.fakturydn.app.pdf.DocumentShareHelper
import pl.fakturydn.app.pdf.PdfInvoiceGenerator
import pl.fakturydn.app.ui.components.DocumentStatusBadge
import pl.fakturydn.app.ui.theme.BrandTeal
import pl.fakturydn.app.ui.theme.OutlineSubtle
import pl.fakturydn.app.ui.theme.StatusDanger
import pl.fakturydn.app.ui.theme.StatusSafe
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(
    invoiceWithItems: InvoiceWithItems?,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDuplicate: (Long) -> Unit,
    onUpdateStatus: (Long, DocumentStatus) -> Unit,
    onDelete: (Long) -> Unit
) {
    val context = LocalContext.current
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var previewPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isRendering by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(invoiceWithItems) {
        if (invoiceWithItems != null) {
            isRendering = true
            val (file, bitmaps) = withContext(Dispatchers.IO) {
                val generated = PdfInvoiceGenerator.generatePdf(context, invoiceWithItems)
                val pages = PdfInvoiceGenerator.renderPreviewPages(generated)
                generated to pages
            }
            pdfFile = file
            previewPages = bitmaps
            isRendering = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = invoiceWithItems?.let {
                            "${it.invoice.type.labelPl} ${it.invoice.number}"
                        } ?: "Szczegóły dokumentu"
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                    }
                },
                actions = {
                    if (invoiceWithItems != null) {
                        IconButton(onClick = { onEdit(invoiceWithItems.invoice.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edytuj")
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Więcej opcji")
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Duplikuj jako nowy") },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                                    onClick = {
                                        showMenu = false
                                        onDuplicate(invoiceWithItems.invoice.id)
                                    }
                                )
                                if (invoiceWithItems.invoice.status != DocumentStatus.PAID) {
                                    DropdownMenuItem(
                                        text = { Text("Oznacz jako opłaconą") },
                                        leadingIcon = { Icon(Icons.Default.CheckCircle, null, tint = StatusSafe) },
                                        onClick = {
                                            showMenu = false
                                            onUpdateStatus(invoiceWithItems.invoice.id, DocumentStatus.PAID)
                                        }
                                    )
                                }
                                if (invoiceWithItems.invoice.status == DocumentStatus.PAID) {
                                    DropdownMenuItem(
                                        text = { Text("Oznacz jako nieopłaconą") },
                                        onClick = {
                                            showMenu = false
                                            onUpdateStatus(invoiceWithItems.invoice.id, DocumentStatus.ISSUED)
                                        }
                                    )
                                }
                                if (invoiceWithItems.invoice.status != DocumentStatus.CANCELLED) {
                                    DropdownMenuItem(
                                        text = { Text("Anuluj dokument") },
                                        onClick = {
                                            showMenu = false
                                            onUpdateStatus(invoiceWithItems.invoice.id, DocumentStatus.CANCELLED)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Usuń dokument", color = StatusDanger) },
                                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = StatusDanger) },
                                    onClick = {
                                        showMenu = false
                                        showDeleteConfirm = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (invoiceWithItems == null) {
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

        val inv = invoiceWithItems.invoice
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, OutlineSubtle),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = PolishFormatters.formatGrosze(inv.totalGrosze),
                                style = MaterialTheme.typography.headlineSmall,
                                color = BrandTeal
                            )
                            DocumentStatusBadge(status = inv.status)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Słownie: ${AmountInWordsPl.toWords(inv.totalGrosze)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Nabywca: ${inv.buyerName}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Wystawiono: ${PolishFormatters.formatDate(inv.issueDateEpochDay)}  •  Sprzedaż: ${PolishFormatters.formatDate(inv.saleDateEpochDay)}  •  Termin: ${PolishFormatters.formatDate(inv.dueDateEpochDay)}",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        if (inv.status == DocumentStatus.ISSUED) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { onUpdateStatus(inv.id, DocumentStatus.PAID) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusSafe, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Oznacz jako opłaconą", color = StatusSafe)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            pdfFile?.let {
                                DocumentShareHelper.shareFile(
                                    context,
                                    it,
                                    "application/pdf",
                                    "Udostępnij ${inv.type.labelPl} ${inv.number}"
                                )
                            }
                        },
                        enabled = pdfFile != null,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandTeal)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Wyślij PDF")
                    }

                    OutlinedButton(
                        onClick = { pdfFile?.let { DocumentShareHelper.openPdfExternally(context, it) } },
                        enabled = pdfFile != null,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Otwórz PDF", modifier = Modifier.size(18.dp))
                    }

                    OutlinedButton(
                        onClick = {
                            pdfFile?.let {
                                DocumentShareHelper.printPdf(context, it, "${inv.type.labelPl}_${inv.number}")
                            }
                        },
                        enabled = pdfFile != null,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Drukuj", modifier = Modifier.size(18.dp))
                    }
                }
            }

            item {
                Text(
                    text = "Podgląd dokumentu PDF (A4)",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (isRendering) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                items(previewPages.size) { index ->
                    val bmp = previewPages[index]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, OutlineSubtle),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Podgląd strony ${index + 1}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && invoiceWithItems != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Usunąć dokument?") },
            text = {
                Text("Czy na pewno chcesz trwale usunąć ${invoiceWithItems.invoice.type.labelPl.lowercase()} nr ${invoiceWithItems.invoice.number}?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(invoiceWithItems.invoice.id)
                        onBack()
                    }
                ) {
                    Text("Usuń", color = StatusDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Anuluj")
                }
            }
        )
    }
}
