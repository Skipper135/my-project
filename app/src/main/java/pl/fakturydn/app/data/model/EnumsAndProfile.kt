package pl.fakturydn.app.data.model

enum class DocumentType(val labelPl: String, val defaultPrefix: String) {
    INVOICE("Faktura", "FV"),
    BILL("Rachunek", "R")
}

enum class DocumentStatus(val labelPl: String) {
    DRAFT("Wersja robocza"),
    ISSUED("Wystawiona"),
    PAID("Opłacona"),
    CANCELLED("Anulowana")
}

enum class PaymentMethod(val labelPl: String) {
    TRANSFER("Przelew"),
    CASH("Gotówka"),
    BLIK("BLIK"),
    CARD("Karta")
}

data class SellerProfile(
    val fullName: String = "",
    val businessAlias: String = "",
    val streetAndNumber: String = "",
    val postalCodeAndCity: String = "",
    val nipOrPesel: String = "",
    val bankAccountNumber: String = "",
    val bankName: String = "",
    val email: String = "",
    val phone: String = "",
    val defaultVatExemption: String = "Zwolnienie podmiotowe z VAT – art. 113 ust. 1 ustawy o VAT",
    val issueCity: String = "",
    val quarterlyLimitGrosze: Long = 1_081_350L
) {
    val isConfigured: Boolean
        get() = fullName.isNotBlank() && streetAndNumber.isNotBlank() && postalCodeAndCity.isNotBlank()

    val formattedAddress: String
        get() = listOf(streetAndNumber.trim(), postalCodeAndCity.trim())
            .filter { it.isNotEmpty() }
            .joinToString("\n")
}
