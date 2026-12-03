package pl.fakturydn.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.fakturydn.app.data.local.ClientEntity
import pl.fakturydn.app.data.local.InvoiceWithItems
import pl.fakturydn.app.data.local.ManualSaleEntity
import pl.fakturydn.app.data.model.DocumentStatus
import pl.fakturydn.app.data.model.SellerProfile
import pl.fakturydn.app.data.repository.FakturyRepository
import pl.fakturydn.app.data.repository.SalesRegisterEntry
import pl.fakturydn.app.domain.DnLegalDefaults
import pl.fakturydn.app.domain.QuarterLimitStatus
import pl.fakturydn.app.domain.YearQuarter

data class MainUiState(
    val selectedQuarter: YearQuarter = YearQuarter.current(),
    val quarterLimitStatus: QuarterLimitStatus = QuarterLimitStatus(
        quarter = YearQuarter.current(),
        revenueGrosze = 0L,
        limitGrosze = DnLegalDefaults.DEFAULT_QUARTERLY_LIMIT_GROSZE
    ),
    val sellerProfile: SellerProfile = SellerProfile(),
    val invoices: List<InvoiceWithItems> = emptyList(),
    val clients: List<ClientEntity> = emptyList(),
    val salesRegister: List<SalesRegisterEntry> = emptyList()
)

class MainViewModel(private val repository: FakturyRepository) : ViewModel() {

    private val _selectedQuarter = MutableStateFlow(YearQuarter.current())
    val selectedQuarter: StateFlow<YearQuarter> = _selectedQuarter.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val quarterLimitFlow = _selectedQuarter.flatMapLatest { quarter ->
        repository.observeQuarterLimitStatus(quarter)
    }

    val uiState: StateFlow<MainUiState> = combine(
        _selectedQuarter,
        quarterLimitFlow,
        repository.sellerProfile,
        repository.invoices,
        repository.clients,
        repository.salesRegisterEntries
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        MainUiState(
            selectedQuarter = values[0] as YearQuarter,
            quarterLimitStatus = values[1] as QuarterLimitStatus,
            sellerProfile = values[2] as SellerProfile,
            invoices = values[3] as List<InvoiceWithItems>,
            clients = values[4] as List<ClientEntity>,
            salesRegister = values[5] as List<SalesRegisterEntry>
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    fun previousQuarter() {
        _selectedQuarter.value = _selectedQuarter.value.previous()
    }

    fun nextQuarter() {
        _selectedQuarter.value = _selectedQuarter.value.next()
    }

    fun markInvoicePaid(invoiceId: Long) {
        viewModelScope.launch {
            repository.updateInvoiceStatus(invoiceId, DocumentStatus.PAID)
        }
    }

    fun updateInvoiceStatus(invoiceId: Long, status: DocumentStatus) {
        viewModelScope.launch {
            repository.updateInvoiceStatus(invoiceId, status)
        }
    }

    fun deleteInvoice(invoiceId: Long) {
        viewModelScope.launch {
            repository.deleteInvoice(invoiceId)
        }
    }

    fun saveSellerProfile(profile: SellerProfile) {
        viewModelScope.launch {
            repository.saveSellerProfile(profile)
        }
    }

    fun upsertClient(client: ClientEntity) {
        viewModelScope.launch {
            repository.upsertClient(client)
        }
    }

    fun deleteClient(client: ClientEntity) {
        viewModelScope.launch {
            repository.deleteClient(client)
        }
    }

    fun addManualSale(saleDateEpochDay: Long, description: String, amountGrosze: Long, notes: String) {
        viewModelScope.launch {
            repository.upsertManualSale(
                ManualSaleEntity(
                    saleDateEpochDay = saleDateEpochDay,
                    description = description.trim(),
                    amountGrosze = amountGrosze,
                    notes = notes.trim()
                )
            )
        }
    }

    fun deleteManualSale(entry: ManualSaleEntity) {
        viewModelScope.launch {
            repository.deleteManualSale(entry)
        }
    }

    fun observeInvoice(id: Long) = repository.observeInvoiceById(id)

    class Factory(private val repository: FakturyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
