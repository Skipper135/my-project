package pl.fakturydn.app.pdf

import org.junit.Assert.assertTrue
import org.junit.Test
import pl.fakturydn.app.data.local.InvoiceEntity
import pl.fakturydn.app.data.local.ManualSaleEntity
import pl.fakturydn.app.data.model.DocumentStatus
import pl.fakturydn.app.data.model.DocumentType
import pl.fakturydn.app.data.model.PaymentMethod
import pl.fakturydn.app.data.repository.SalesRegisterEntry
import pl.fakturydn.app.domain.YearQuarter
import java.time.LocalDate

class CsvExportHelperTest {

    @Test
    fun buildSalesRegisterCsv_filtersByQuarterAndComputesRunningTotal() {
        val q4 = YearQuarter(2026, 4)
        val dec1 = LocalDate.of(2026, 12, 1).toEpochDay()
        val dec3 = LocalDate.of(2026, 12, 3).toEpochDay()
        val sep10 = LocalDate.of(2026, 9, 10).toEpochDay() // Q3 - should be excluded

        val docQ4 = InvoiceEntity(
            id = 1L,
            type = DocumentType.INVOICE,
            number = "FV/2026/12/001",
            status = DocumentStatus.PAID,
            issueDateEpochDay = dec1,
            saleDateEpochDay = dec1,
            dueDateEpochDay = dec1,
            paymentMethod = PaymentMethod.TRANSFER,
            issueCity = "Warszawa",
            sellerName = "Jan Kowalski",
            sellerAlias = "",
            sellerAddress = "ul. Polna 1",
            sellerNipOrPesel = "",
            sellerBankAccount = "",
            sellerBankName = "",
            sellerEmail = "",
            sellerPhone = "",
            buyerName = "Firma ABC",
            buyerAddress = "ul. Leśna 2",
            buyerNip = "1234567890",
            vatExemptionBasis = "art. 113 ust. 1",
            notes = "",
            totalGrosze = 50000L
        )
        val docQ3 = docQ4.copy(id = 2L, number = "FV/2026/09/001", saleDateEpochDay = sep10)
        val manualQ4 = ManualSaleEntity(
            id = 1L,
            saleDateEpochDay = dec3,
            description = "Rękodzieło",
            amountGrosze = 25000L,
            notes = "Kiermasz"
        )

        val csv = CsvExportHelper.buildSalesRegisterCsv(
            entries = listOf(
                SalesRegisterEntry.DocumentEntry(docQ3),
                SalesRegisterEntry.DocumentEntry(docQ4),
                SalesRegisterEntry.ManualEntry(manualQ4)
            ),
            quarter = q4
        )

        assertTrue(csv.contains("FV/2026/12/001"))
        assertTrue(csv.contains("Rękodzieło"))
        assertTrue(csv.contains("750,00"))
        assertTrue(!csv.contains("FV/2026/09/001"))
    }
}
