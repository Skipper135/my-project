package pl.fakturydn.app.domain

import java.time.LocalDate

object InvoiceNumberGenerator {
    fun suggestNextNumber(
        prefix: String,
        issueDate: LocalDate,
        existingNumbers: List<String>
    ): String {
        val monthStr = issueDate.monthValue.toString().padStart(2, '0')
        val patternPrefix = "$prefix/${issueDate.year}/$monthStr/"

        val maxSeq = existingNumbers
            .asSequence()
            .filter { it.startsWith(patternPrefix) }
            .mapNotNull { number ->
                number.removePrefix(patternPrefix).toIntOrNull()
            }
            .maxOrNull() ?: 0

        val nextSeq = (maxSeq + 1).toString().padStart(3, '0')
        return "$patternPrefix$nextSeq"
    }
}
