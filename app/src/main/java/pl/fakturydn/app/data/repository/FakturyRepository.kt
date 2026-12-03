package pl.fakturydn.app.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import pl.fakturydn.app.data.local.ClientDao
import pl.fakturydn.app.data.local.ClientEntity
import pl.fakturydn.app.data.local.InvoiceDao
import pl.fakturydn.app.data.local.InvoiceEntity
import pl.fakturydn.app.data.local.InvoiceItemEntity
import pl.fakturydn.app.data.local.InvoiceWithItems
import pl.fakturydn.app.data.local.ManualSaleDao
import pl.fakturydn.app.data.local.ManualSaleEntity
import pl.fakturydn.app.data.local.SellerPreferencesStore
import pl.fakturydn.app.data.model.DocumentStatus
import pl.fakturydn.app.data.model.DocumentType
import pl.fakturydn.app.data.model.SellerProfile
import pl.fakturydn.app.domain.InvoiceNumberGenerator
import pl.fakturydn.app.domain.QuarterLimitStatus
import pl.fakturydn.app.domain.YearQuarter
import java.time.LocalDate

sealed class SalesRegisterEntry {
    abstract val idKey: String
    abstract val saleDateEpochDay: Long
    abstract val documentOrTitle: String
    abstract val counterParty: String
    abstract val amountGrosze: Long
    abstract val isManual: Boolean

    data class DocumentEntry(
        val invoice: InvoiceEntity
    ) : SalesRegisterEntry() {
        override val idKey: String = "doc_${invoice.id}"
        override val saleDateEpochDay: Long = invoice.saleDateEpochDay
        override val documentOrTitle: String = "${invoice.type.labelPl} ${invoice.number}"
        override val counterParty: String = invoice.buyerName
        override val amountGrosze: Long = invoice.totalGrosze
        override val isManual: Boolean = false
    }

    data class ManualEntry(
        val entry: ManualSaleEntity
    ) : SalesRegisterEntry() {
        override val idKey: String = "man_${entry.id}"
        override val saleDateEpochDay: Long = entry.saleDateEpochDay
        override val documentOrTitle: String = entry.description
        override val counterParty: String = entry.notes.ifBlank { "Sprzedaż bez dokumentu" }
        override val amountGrosze: Long = entry.amountGrosze
        override val isManual: Boolean = true
    }
}

class FakturyRepository(
    private val invoiceDao: InvoiceDao,
    private val clientDao: ClientDao,
    private val manualSaleDao: ManualSaleDao,
    private val sellerStore: SellerPreferencesStore
) {
    val sellerProfile: Flow<SellerProfile> = sellerStore.profileFlow
    val invoices: Flow<List<InvoiceWithItems>> = invoiceDao.observeAllWithItems()
    val clients: Flow<List<ClientEntity>> = clientDao.observeAll()
    val manualSales: Flow<List<ManualSaleEntity>> = manualSaleDao.observeAll()

    val salesRegisterEntries: Flow<List<SalesRegisterEntry>> = combine(
        invoices,
        manualSales
    ) { docs, manuals ->
        val activeDocs = docs
            .map { it.invoice }
            .filter { it.status == DocumentStatus.ISSUED || it.status == DocumentStatus.PAID }
            .map { SalesRegisterEntry.DocumentEntry(it) }
        val manualEntries = manuals.map { SalesRegisterEntry.ManualEntry(it) }
        (activeDocs + manualEntries).sortedWith(
            compareByDescending<SalesRegisterEntry> { it.saleDateEpochDay }
                .thenBy { it.documentOrTitle }
        )
    }

    fun observeQuarterLimitStatus(quarter: YearQuarter): Flow<QuarterLimitStatus> {
        return combine(salesRegisterEntries, sellerProfile) { entries, profile ->
            val start = quarter.startEpochDay
            val end = quarter.endEpochDay
            val revenue = entries
                .filter { it.saleDateEpochDay in start..end }
                .sumOf { it.amountGrosze }
            QuarterLimitStatus(
                quarter = quarter,
                revenueGrosze = revenue,
                limitGrosze = profile.quarterlyLimitGrosze
            )
        }
    }

    fun observeInvoiceById(id: Long): Flow<InvoiceWithItems?> = invoiceDao.observeByIdWithItems(id)

    suspend fun getInvoiceById(id: Long): InvoiceWithItems? = invoiceDao.getByIdWithItems(id)

    suspend fun saveSellerProfile(profile: SellerProfile) {
        sellerStore.saveProfile(profile)
    }

    suspend fun suggestNextDocumentNumber(type: DocumentType, issueDate: LocalDate): String {
        val existingNumbers = invoiceDao.getAllNumbers()
        return InvoiceNumberGenerator.suggestNextNumber(
            prefix = type.defaultPrefix,
            issueDate = issueDate,
            existingNumbers = existingNumbers
        )
    }

    suspend fun saveInvoice(invoice: InvoiceEntity, items: List<InvoiceItemEntity>): Long {
        return invoiceDao.saveInvoiceWithItems(invoice, items)
    }

    suspend fun updateInvoiceStatus(invoiceId: Long, status: DocumentStatus) {
        invoiceDao.updateStatus(invoiceId, status)
    }

    suspend fun deleteInvoice(invoiceId: Long) {
        invoiceDao.deleteById(invoiceId)
    }

    suspend fun upsertClient(client: ClientEntity): Long = clientDao.upsert(client)

    suspend fun deleteClient(client: ClientEntity) = clientDao.delete(client)

    suspend fun upsertManualSale(entry: ManualSaleEntity): Long = manualSaleDao.upsert(entry)

    suspend fun deleteManualSale(entry: ManualSaleEntity) = manualSaleDao.delete(entry)
}
