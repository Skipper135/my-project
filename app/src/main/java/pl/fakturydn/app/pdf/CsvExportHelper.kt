package pl.fakturydn.app.pdf

import android.content.Context
import pl.fakturydn.app.data.repository.SalesRegisterEntry
import pl.fakturydn.app.domain.PolishFormatters
import pl.fakturydn.app.domain.YearQuarter
import java.io.File

object CsvExportHelper {
    fun buildSalesRegisterCsv(entries: List<SalesRegisterEntry>, quarter: YearQuarter): String {
        val start = quarter.startEpochDay
        val end = quarter.endEpochDay
        val filtered = entries
            .filter { it.saleDateEpochDay in start..end }
            .sortedBy { it.saleDateEpochDay }

        val sb = StringBuilder()
        // UTF-8 BOM for proper Polish characters when opened in Microsoft Excel
        sb.append('\uFEFF')
        sb.appendLine("Lp.;Data sprzedaży;Dokument / Opis;Nabywca / Uwagi;Kwota (PLN);Narastająco (PLN)")

        var runningTotal = 0L
        filtered.forEachIndexed { index, entry ->
            runningTotal += entry.amountGrosze
            val lp = index + 1
            val date = PolishFormatters.formatDate(entry.saleDateEpochDay)
            val doc = escapeCsv(entry.documentOrTitle)
            val party = escapeCsv(entry.counterParty)
            val amount = PolishFormatters.formatGrosze(entry.amountGrosze, withCurrency = false).replace(" ", "")
            val cumulative = PolishFormatters.formatGrosze(runningTotal, withCurrency = false).replace(" ", "")
            sb.appendLine("$lp;$date;$doc;$party;$amount;$cumulative")
        }
        return sb.toString()
    }

    fun exportQuarterToCsvFile(
        context: Context,
        entries: List<SalesRegisterEntry>,
        quarter: YearQuarter
    ): File {
        val dir = File(context.cacheDir, "documents").apply { mkdirs() }
        val file = File(dir, "Ewidencja_Sprzedazy_${quarter.year}_Q${quarter.quarter}.csv")
        val content = buildSalesRegisterCsv(entries, quarter)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    private fun escapeCsv(value: String): String {
        val sanitized = value.replace("\r", " ").replace("\n", " ")
        return if (sanitized.contains(";") || sanitized.contains("\"")) {
            "\"" + sanitized.replace("\"", "\"\"") + "\""
        } else {
            sanitized
        }
    }
}
