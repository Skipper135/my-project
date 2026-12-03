package pl.fakturydn.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.fakturydn.app.data.local.ClientEntity
import pl.fakturydn.app.data.local.InvoiceEntity
import pl.fakturydn.app.data.local.InvoiceItemEntity
import pl.fakturydn.app.data.model.DocumentStatus
import pl.fakturydn.app.data.model.DocumentType
import pl.fakturydn.app.data.model.PaymentMethod
import pl.fakturydn.app.data.model.SellerProfile
import pl.fakturydn.app.data.repository.FakturyRepository
import pl.fakturydn.app.domain.DnLegalDefaults
import pl.fakturydn.app.domain.PolishFormatters
import java.time.LocalDate
import java.util.UUID

data class EditableItem(
    val uid: String = UUID.randomUUID().toString(),
    val name: String = "",
    val unit: String = "usł.",
    val quantityText: String = "1",
    val unitPriceText: String = ""
) {
    val quantity: Double
        get() = PolishFormatters.parseQuantity(quantityText) ?: 0.0

    val unitPriceGrosze: Long
        get() = PolishFormatters.parsePlnToGrosze(unitPriceText) ?: 0L

    val totalGrosze: Long
        get() = if (quantity > 0.0 && unitPriceGrosze >= 0L) {
            PolishFormatters.calculateLineTotalGrosze(quantity, unitPriceGrosze)
        } else 0L

    val isValid: Boolean
        get() = name.isNotBlank() && quantity > 0.0 && unitPriceGrosze > 0L
}

data class DocumentEditorState(
    val isLoading: Boolean = true,
    val editingInvoiceId: Long = 0L,
    val type: DocumentType = DocumentType.INVOICE,
    val number: String = "",
    val status: DocumentStatus = DocumentStatus.ISSUED,
    val issueDateEpochDay: Long = PolishFormatters.currentEpochDay(),
    val saleDateEpochDay: Long = PolishFormatters.currentEpochDay(),
    val dueDateEpochDay: Long = PolishFormatters.currentEpochDay() + 7,
    val paymentMethod: PaymentMethod = PaymentMethod.TRANSFER,
    val issueCity: String = "",
    val buyerName: String = "",
    val buyerAddress: String = "",
    val buyerNip: String = "",
    val saveBuyerToClients: Boolean = false,
    val vatExemptionBasis: String = DnLegalDefaults.vatExemptionOptions.first(),
    val notes: String = "",
    val items: List<EditableItem> = listOf(EditableItem()),
    val sellerProfile: SellerProfile = SellerProfile(),
    val errorMessage: String? = null
) {
    val totalGrosze: Long
        get() = items.sumOf { it.totalGrosze }
}

class DocumentEditorViewModel(
    private val repository: FakturyRepository,
    private val invoiceId: Long,
    private val initialType: DocumentType,
    private val duplicateFromId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(DocumentEditorState(type = initialType))
    val state: StateFlow<DocumentEditorState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = repository.sellerProfile.first()
            when {
                invoiceId > 0L -> {
                    val existing = repository.getInvoiceById(invoiceId)
                    if (existing != null) {
                        val inv = existing.invoice
                        _state.value = DocumentEditorState(
                            isLoading = false,
                            editingInvoiceId = inv.id,
                            type = inv.type,
                            number = inv.number,
                            status = inv.status,
                            issueDateEpochDay = inv.issueDateEpochDay,
                            saleDateEpochDay = inv.saleDateEpochDay,
                            dueDateEpochDay = inv.dueDateEpochDay,
                            paymentMethod = inv.paymentMethod,
                            issueCity = inv.issueCity,
                            buyerName = inv.buyerName,
                            buyerAddress = inv.buyerAddress,
                            buyerNip = inv.buyerNip,
                            vatExemptionBasis = inv.vatExemptionBasis,
                            notes = inv.notes,
                            items = existing.sortedItems.map {
                                EditableItem(
                                    name = it.name,
                                    unit = it.unit,
                                    quantityText = PolishFormatters.formatQuantity(it.quantity),
                                    unitPriceText = PolishFormatters.formatGroszeForInput(it.unitPriceGrosze)
                                )
                            }.ifEmpty { listOf(EditableItem()) },
                            sellerProfile = profile
                        )
                        return@launch
                    }
                }
                duplicateFromId > 0L -> {
                    val source = repository.getInvoiceById(duplicateFromId)
                    if (source != null) {
                        val today = PolishFormatters.currentEpochDay()
                        val inv = source.invoice
                        val nextNumber = repository.suggestNextDocumentNumber(inv.type, LocalDate.now())
                        _state.value = DocumentEditorState(
                            isLoading = false,
                            editingInvoiceId = 0L,
                            type = inv.type,
                            number = nextNumber,
                            status = DocumentStatus.ISSUED,
                            issueDateEpochDay = today,
                            saleDateEpochDay = today,
                            dueDateEpochDay = today + 7,
                            paymentMethod = inv.paymentMethod,
                            issueCity = profile.issueCity.ifBlank { inv.issueCity },
                            buyerName = inv.buyerName,
                            buyerAddress = inv.buyerAddress,
                            buyerNip = inv.buyerNip,
                            vatExemptionBasis = inv.vatExemptionBasis,
                            notes = inv.notes,
                            items = source.sortedItems.map {
                                EditableItem(
                                    name = it.name,
                                    unit = it.unit,
                                    quantityText = PolishFormatters.formatQuantity(it.quantity),
                                    unitPriceText = PolishFormatters.formatGroszeForInput(it.unitPriceGrosze)
                                )
                            }.ifEmpty { listOf(EditableItem()) },
                            sellerProfile = profile
                        )
                        return@launch
                    }
                }
            }

            val today = PolishFormatters.currentEpochDay()
            val suggested = repository.suggestNextDocumentNumber(initialType, LocalDate.now())
            val vatDefault = if (initialType == DocumentType.INVOICE) {
                profile.defaultVatExemption
            } else {
                DnLegalDefaults.vatExemptionOptions.last()
            }
            _state.value = DocumentEditorState(
                isLoading = false,
                type = initialType,
                number = suggested,
                issueDateEpochDay = today,
                saleDateEpochDay = today,
                dueDateEpochDay = today + 7,
                issueCity = profile.issueCity,
                vatExemptionBasis = vatDefault,
                sellerProfile = profile
            )
        }
    }

    fun setDocumentType(type: DocumentType) {
        val current = _state.value
        if (current.type == type) return
        viewModelScope.launch {
            val shouldUpdateNumber = current.editingInvoiceId == 0L
            val newNumber = if (shouldUpdateNumber) {
                repository.suggestNextDocumentNumber(type, LocalDate.ofEpochDay(current.issueDateEpochDay))
            } else {
                current.number
            }
            val newVat = if (type == DocumentType.INVOICE) {
                current.sellerProfile.defaultVatExemption
            } else {
                DnLegalDefaults.vatExemptionOptions.last()
            }
            _state.update {
                it.copy(type = type, number = newNumber, vatExemptionBasis = newVat)
            }
        }
    }

    fun updateNumber(value: String) = _state.update { it.copy(number = value, errorMessage = null) }

    fun regenerateNumber() {
        viewModelScope.launch {
            val s = _state.value
            val suggested = repository.suggestNextDocumentNumber(s.type, LocalDate.ofEpochDay(s.issueDateEpochDay))
            _state.update { it.copy(number = suggested) }
        }
    }

    fun setStatus(status: DocumentStatus) = _state.update { it.copy(status = status) }
    fun setIssueDate(epochDay: Long) = _state.update { it.copy(issueDateEpochDay = epochDay) }
    fun setSaleDate(epochDay: Long) = _state.update { it.copy(saleDateEpochDay = epochDay) }
    fun setDueDate(epochDay: Long) = _state.update { it.copy(dueDateEpochDay = epochDay) }
    fun setPaymentMethod(method: PaymentMethod) = _state.update { it.copy(paymentMethod = method) }
    fun updateIssueCity(value: String) = _state.update { it.copy(issueCity = value) }
    fun updateBuyerName(value: String) = _state.update { it.copy(buyerName = value, errorMessage = null) }
    fun updateBuyerAddress(value: String) = _state.update { it.copy(buyerAddress = value) }
    fun updateBuyerNip(value: String) = _state.update { it.copy(buyerNip = value) }
    fun setSaveBuyerToClients(save: Boolean) = _state.update { it.copy(saveBuyerToClients = save) }
    fun updateVatBasis(value: String) = _state.update { it.copy(vatExemptionBasis = value) }
    fun updateNotes(value: String) = _state.update { it.copy(notes = value) }

    fun selectClient(client: ClientEntity) {
        _state.update {
            it.copy(
                buyerName = client.name,
                buyerAddress = client.formattedAddress,
                buyerNip = client.nip,
                saveBuyerToClients = false,
                errorMessage = null
            )
        }
    }

    fun addItem() {
        _state.update { it.copy(items = it.items + EditableItem()) }
    }

    fun removeItem(uid: String) {
        _state.update { current ->
            val updated = current.items.filterNot { it.uid == uid }
            current.copy(items = updated.ifEmpty { listOf(EditableItem()) })
        }
    }

    fun updateItem(uid: String, transform: (EditableItem) -> EditableItem) {
        _state.update { current ->
            current.copy(
                items = current.items.map { if (it.uid == uid) transform(it) else it },
                errorMessage = null
            )
        }
    }

    fun save(onSaved: (Long) -> Unit) {
        val s = _state.value
        val profile = s.sellerProfile
        if (profile.fullName.isBlank()) {
            _state.update { it.copy(errorMessage = "Najpierw uzupełnij swoje imię i nazwisko w Ustawieniach (Dane sprzedawcy).") }
            return
        }
        if (s.number.isBlank()) {
            _state.update { it.copy(errorMessage = "Podaj numer dokumentu.") }
            return
        }
        if (s.buyerName.isBlank()) {
            _state.update { it.copy(errorMessage = "Podaj nazwę lub imię i nazwisko nabywcy.") }
            return
        }
        val validItems = s.items.filter { it.name.isNotBlank() }
        if (validItems.isEmpty() || validItems.any { !it.isValid }) {
            _state.update { it.copy(errorMessage = "Każda pozycja musi mieć nazwę, ilość > 0 oraz cenę > 0.") }
            return
        }

        viewModelScope.launch {
            val itemEntities = validItems.mapIndexed { index, item ->
                InvoiceItemEntity(
                    position = index + 1,
                    name = item.name.trim(),
                    unit = item.unit.trim().ifBlank { "szt." },
                    quantity = item.quantity,
                    unitPriceGrosze = item.unitPriceGrosze,
                    totalGrosze = item.totalGrosze
                )
            }
            val total = itemEntities.sumOf { it.totalGrosze }
            val entity = InvoiceEntity(
                id = s.editingInvoiceId,
                type = s.type,
                number = s.number.trim(),
                status = s.status,
                issueDateEpochDay = s.issueDateEpochDay,
                saleDateEpochDay = s.saleDateEpochDay,
                dueDateEpochDay = s.dueDateEpochDay,
                paymentMethod = s.paymentMethod,
                issueCity = s.issueCity.trim(),
                sellerName = profile.fullName,
                sellerAlias = profile.businessAlias,
                sellerAddress = profile.formattedAddress,
                sellerNipOrPesel = profile.nipOrPesel,
                sellerBankAccount = profile.bankAccountNumber,
                sellerBankName = profile.bankName,
                sellerEmail = profile.email,
                sellerPhone = profile.phone,
                buyerName = s.buyerName.trim(),
                buyerAddress = s.buyerAddress.trim(),
                buyerNip = s.buyerNip.trim(),
                vatExemptionBasis = s.vatExemptionBasis.trim(),
                notes = s.notes.trim(),
                totalGrosze = total
            )

            val savedId = repository.saveInvoice(entity, itemEntities)

            if (s.saveBuyerToClients) {
                val lines = s.buyerAddress.trim().lines()
                repository.upsertClient(
                    ClientEntity(
                        name = s.buyerName.trim(),
                        addressLine1 = lines.getOrNull(0) ?: "",
                        addressLine2 = lines.drop(1).joinToString(", "),
                        nip = s.buyerNip.trim()
                    )
                )
            }
            onSaved(savedId)
        }
    }

    class Factory(
        private val repository: FakturyRepository,
        private val invoiceId: Long,
        private val initialType: DocumentType,
        private val duplicateFromId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DocumentEditorViewModel(repository, invoiceId, initialType, duplicateFromId) as T
        }
    }
}
