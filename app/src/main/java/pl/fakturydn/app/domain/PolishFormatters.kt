package pl.fakturydn.app.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object PolishFormatters {
    private val polishLocale = Locale("pl", "PL")
    private val symbols = DecimalFormatSymbols(polishLocale).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }
    private val moneyFormat = DecimalFormat("#,##0.00", symbols)
    private val qtyFormat = DecimalFormat("#,##0.###", symbols)
    val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun formatGrosze(grosze: Long, withCurrency: Boolean = true): String {
        val bd = BigDecimal.valueOf(grosze).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        val formatted = moneyFormat.format(bd)
        return if (withCurrency) "$formatted zł" else formatted
    }

    fun parsePlnToGrosze(input: String): Long? {
        val cleaned = input.trim()
            .replace("zł", "", ignoreCase = true)
            .replace(" ", "")
            .replace("\u00A0", "")
            .replace(",", ".")
        if (cleaned.isEmpty()) return null
        return runCatching {
            BigDecimal(cleaned)
                .multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrNull()
    }

    fun formatGroszeForInput(grosze: Long): String {
        if (grosze == 0L) return ""
        val bd = BigDecimal.valueOf(grosze).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        return bd.toPlainString().replace(".", ",")
    }

    fun formatQuantity(quantity: Double): String {
        return qtyFormat.format(quantity)
    }

    fun parseQuantity(input: String): Double? {
        val cleaned = input.trim().replace(" ", "").replace(",", ".")
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    fun calculateLineTotalGrosze(quantity: Double, unitPriceGrosze: Long): Long {
        val q = BigDecimal.valueOf(quantity)
        val p = BigDecimal.valueOf(unitPriceGrosze)
        return q.multiply(p).setScale(0, RoundingMode.HALF_UP).longValueExact()
    }

    fun formatDate(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(dateFormatter)
    }

    fun currentEpochDay(): Long = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
}
