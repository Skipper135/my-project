package pl.fakturydn.app.domain

import java.time.LocalDate

data class YearQuarter(
    val year: Int,
    val quarter: Int
) : Comparable<YearQuarter> {
    init {
        require(quarter in 1..4) { "Quarter must be between 1 and 4" }
    }

    val label: String get() = "Q$quarter $year"

    val startEpochDay: Long
        get() = LocalDate.of(year, (quarter - 1) * 3 + 1, 1).toEpochDay()

    val endEpochDay: Long
        get() {
            val startMonth = (quarter - 1) * 3 + 1
            val endMonthDate = LocalDate.of(year, startMonth + 2, 1)
            return endMonthDate.withDayOfMonth(endMonthDate.lengthOfMonth()).toEpochDay()
        }

    fun previous(): YearQuarter = if (quarter == 1) YearQuarter(year - 1, 4) else YearQuarter(year, quarter - 1)

    fun next(): YearQuarter = if (quarter == 4) YearQuarter(year + 1, 1) else YearQuarter(year, quarter + 1)

    override fun compareTo(other: YearQuarter): Int {
        return compareValuesBy(this, other, { it.year }, { it.quarter })
    }

    companion object {
        fun fromDate(date: LocalDate): YearQuarter {
            val q = ((date.monthValue - 1) / 3) + 1
            return YearQuarter(date.year, q)
        }

        fun fromEpochDay(epochDay: Long): YearQuarter {
            return fromDate(LocalDate.ofEpochDay(epochDay))
        }

        fun current(): YearQuarter = fromDate(LocalDate.now())
    }
}

enum class LimitAlertLevel {
    SAFE,
    WARNING,
    EXCEEDED
}

data class QuarterLimitStatus(
    val quarter: YearQuarter,
    val revenueGrosze: Long,
    val limitGrosze: Long
) {
    val remainingGrosze: Long
        get() = (limitGrosze - revenueGrosze).coerceAtLeast(0L)

    val exceededByGrosze: Long
        get() = (revenueGrosze - limitGrosze).coerceAtLeast(0L)

    val progressFraction: Float
        get() = if (limitGrosze <= 0L) 1f else (revenueGrosze.toFloat() / limitGrosze.toFloat()).coerceIn(0f, 1f)

    val percentageInt: Int
        get() = if (limitGrosze <= 0L) 100 else ((revenueGrosze * 100L) / limitGrosze).toInt()

    val alertLevel: LimitAlertLevel
        get() = when {
            limitGrosze > 0L && revenueGrosze > limitGrosze -> LimitAlertLevel.EXCEEDED
            limitGrosze > 0L && revenueGrosze >= (limitGrosze * 80L) / 100L -> LimitAlertLevel.WARNING
            else -> LimitAlertLevel.SAFE
        }
}

object DnLegalDefaults {
    /**
     * Od 1 stycznia 2026 r. limit działalności nierejestrowanej wynosi 225% płacy minimalnej
     * kwartalnie (225% * 4 806 zł = 10 813,50 zł = 1 081 350 gr).
     */
    const val DEFAULT_QUARTERLY_LIMIT_GROSZE: Long = 1_081_350L

    val vatExemptionOptions = listOf(
        "Zwolnienie podmiotowe z VAT – art. 113 ust. 1 ustawy o VAT",
        "Zwolnienie podmiotowe z VAT – art. 113 ust. 9 ustawy o VAT",
        "Zwolnienie przedmiotowe z VAT – art. 43 ust. 1 ustawy o VAT",
        "Sprzedawca nie jest podatnikiem VAT czynnym (działalność nierejestrowana)"
    )

    val commonUnits = listOf("szt.", "usł.", "godz.", "dni", "mies.", "kg", "m²", "km", "kpl.")
}
