package pl.fakturydn.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DomainLogicTest {

    @Test
    fun amountInWords_handlesPolishGrammarCases() {
        assertEquals("zero złotych 00/100", AmountInWordsPl.toWords(0L))
        assertEquals("jeden złoty 00/100", AmountInWordsPl.toWords(100L))
        assertEquals("dwa złote 50/100", AmountInWordsPl.toWords(250L))
        assertEquals("pięć złotych 05/100", AmountInWordsPl.toWords(505L))
        assertEquals("dwanaście złotych 00/100", AmountInWordsPl.toWords(1200L))
        assertEquals("dwadzieścia cztery złote 99/100", AmountInWordsPl.toWords(2499L))
        assertEquals(
            "jeden tysiąc dwieście trzydzieści cztery złote 50/100",
            AmountInWordsPl.toWords(123450L)
        )
        assertEquals(
            "dziesięć tysięcy osiemset trzynaście złotych 50/100",
            AmountInWordsPl.toWords(1_081_350L)
        )
        assertEquals("dwa tysiące złotych 00/100", AmountInWordsPl.toWords(200000L))
        assertEquals("pięć tysięcy złotych 00/100", AmountInWordsPl.toWords(500000L))
    }

    @Test
    fun polishFormatters_parsesAndCalculatesExactTotals() {
        assertEquals(1_081_350L, PolishFormatters.parsePlnToGrosze("10 813,50 zł"))
        assertEquals(12345L, PolishFormatters.parsePlnToGrosze("123.45"))
        assertEquals(500L, PolishFormatters.parsePlnToGrosze("5"))
        assertNull(PolishFormatters.parsePlnToGrosze(""))
        assertNull(PolishFormatters.parsePlnToGrosze("abc"))

        // 1.5 * 33.33 = 49.995 -> 50.00 PLN (5000 grosze)
        assertEquals(5000L, PolishFormatters.calculateLineTotalGrosze(1.5, 3333L))
        assertEquals("10 813,50 zł", PolishFormatters.formatGrosze(1_081_350L))
    }

    @Test
    fun yearQuarter_boundariesAndNavigation() {
        val q1 = YearQuarter.fromDate(LocalDate.of(2026, 2, 15))
        assertEquals(YearQuarter(2026, 1), q1)
        assertEquals(LocalDate.of(2026, 1, 1).toEpochDay(), q1.startEpochDay)
        assertEquals(LocalDate.of(2026, 3, 31).toEpochDay(), q1.endEpochDay)
        assertEquals(YearQuarter(2025, 4), q1.previous())
        assertEquals(YearQuarter(2026, 2), q1.next())
    }

    @Test
    fun quarterLimitStatus_alertsAt80PercentAndExceeded() {
        val q = YearQuarter(2026, 4)
        val limit = DnLegalDefaults.DEFAULT_QUARTERLY_LIMIT_GROSZE // 1_081_350

        val safe = QuarterLimitStatus(q, 500_000L, limit)
        assertEquals(LimitAlertLevel.SAFE, safe.alertLevel)
        assertEquals(581_350L, safe.remainingGrosze)

        val warning = QuarterLimitStatus(q, 900_000L, limit)
        assertEquals(LimitAlertLevel.WARNING, warning.alertLevel)

        val exceeded = QuarterLimitStatus(q, 1_100_000L, limit)
        assertEquals(LimitAlertLevel.EXCEEDED, exceeded.alertLevel)
        assertEquals(0L, exceeded.remainingGrosze)
        assertEquals(18_650L, exceeded.exceededByGrosze)
    }

    @Test
    fun invoiceNumberGenerator_incrementsSequentiallyPerPrefixAndMonth() {
        val date = LocalDate.of(2026, 12, 3)
        val existing = listOf(
            "FV/2026/12/001",
            "FV/2026/12/002",
            "FV/2026/11/015",
            "R/2026/12/004"
        )
        assertEquals("FV/2026/12/003", InvoiceNumberGenerator.suggestNextNumber("FV", date, existing))
        assertEquals("R/2026/12/005", InvoiceNumberGenerator.suggestNextNumber("R", date, existing))
    }
}
