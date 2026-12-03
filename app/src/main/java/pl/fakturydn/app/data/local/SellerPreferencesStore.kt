package pl.fakturydn.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.fakturydn.app.data.model.SellerProfile
import pl.fakturydn.app.domain.DnLegalDefaults

private val Context.sellerDataStore by preferencesDataStore(name = "seller_profile")

class SellerPreferencesStore(private val context: Context) {

    private object Keys {
        val FULL_NAME = stringPreferencesKey("full_name")
        val BUSINESS_ALIAS = stringPreferencesKey("business_alias")
        val STREET_AND_NUMBER = stringPreferencesKey("street_and_number")
        val POSTAL_CODE_AND_CITY = stringPreferencesKey("postal_code_and_city")
        val NIP_OR_PESEL = stringPreferencesKey("nip_or_pesel")
        val BANK_ACCOUNT = stringPreferencesKey("bank_account")
        val BANK_NAME = stringPreferencesKey("bank_name")
        val EMAIL = stringPreferencesKey("email")
        val PHONE = stringPreferencesKey("phone")
        val DEFAULT_VAT_EXEMPTION = stringPreferencesKey("default_vat_exemption")
        val ISSUE_CITY = stringPreferencesKey("issue_city")
        val QUARTERLY_LIMIT_GROSZE = longPreferencesKey("quarterly_limit_grosze")
    }

    val profileFlow: Flow<SellerProfile> = context.sellerDataStore.data.map { prefs ->
        SellerProfile(
            fullName = prefs[Keys.FULL_NAME] ?: "",
            businessAlias = prefs[Keys.BUSINESS_ALIAS] ?: "",
            streetAndNumber = prefs[Keys.STREET_AND_NUMBER] ?: "",
            postalCodeAndCity = prefs[Keys.POSTAL_CODE_AND_CITY] ?: "",
            nipOrPesel = prefs[Keys.NIP_OR_PESEL] ?: "",
            bankAccountNumber = prefs[Keys.BANK_ACCOUNT] ?: "",
            bankName = prefs[Keys.BANK_NAME] ?: "",
            email = prefs[Keys.EMAIL] ?: "",
            phone = prefs[Keys.PHONE] ?: "",
            defaultVatExemption = prefs[Keys.DEFAULT_VAT_EXEMPTION]
                ?: DnLegalDefaults.vatExemptionOptions.first(),
            issueCity = prefs[Keys.ISSUE_CITY] ?: "",
            quarterlyLimitGrosze = prefs[Keys.QUARTERLY_LIMIT_GROSZE]
                ?: DnLegalDefaults.DEFAULT_QUARTERLY_LIMIT_GROSZE
        )
    }

    suspend fun saveProfile(profile: SellerProfile) {
        context.sellerDataStore.edit { prefs ->
            prefs[Keys.FULL_NAME] = profile.fullName.trim()
            prefs[Keys.BUSINESS_ALIAS] = profile.businessAlias.trim()
            prefs[Keys.STREET_AND_NUMBER] = profile.streetAndNumber.trim()
            prefs[Keys.POSTAL_CODE_AND_CITY] = profile.postalCodeAndCity.trim()
            prefs[Keys.NIP_OR_PESEL] = profile.nipOrPesel.trim()
            prefs[Keys.BANK_ACCOUNT] = profile.bankAccountNumber.trim()
            prefs[Keys.BANK_NAME] = profile.bankName.trim()
            prefs[Keys.EMAIL] = profile.email.trim()
            prefs[Keys.PHONE] = profile.phone.trim()
            prefs[Keys.DEFAULT_VAT_EXEMPTION] = profile.defaultVatExemption.trim()
            prefs[Keys.ISSUE_CITY] = profile.issueCity.trim()
            prefs[Keys.QUARTERLY_LIMIT_GROSZE] = profile.quarterlyLimitGrosze
        }
    }
}
