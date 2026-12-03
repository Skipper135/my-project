package pl.fakturydn.app

import android.app.Application
import pl.fakturydn.app.data.local.AppDatabase
import pl.fakturydn.app.data.local.SellerPreferencesStore
import pl.fakturydn.app.data.repository.FakturyRepository

class FakturyDnApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val sellerStore: SellerPreferencesStore by lazy { SellerPreferencesStore(this) }
    val repository: FakturyRepository by lazy {
        FakturyRepository(
            invoiceDao = database.invoiceDao(),
            clientDao = database.clientDao(),
            manualSaleDao = database.manualSaleDao(),
            sellerStore = sellerStore
        )
    }
}
