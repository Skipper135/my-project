package pl.fakturydn.app.domain

import kotlin.math.abs

/**
 * Converts a monetary amount in grosze to Polish words, e.g.
 * 123450 -> "jeden tysiąc dwieście trzydzieści cztery złote 50/100".
 */
object AmountInWordsPl {

    private val units = arrayOf(
        "", "jeden", "dwa", "trzy", "cztery", "pięć", "sześć", "siedem", "osiem", "dziewięć"
    )
    private val teens = arrayOf(
        "dziesięć", "jedenaście", "dwanaście", "trzynaście", "czternaście",
        "piętnaście", "szesnaście", "siedemnaście", "osiemnaście", "dziewiętnaście"
    )
    private val tens = arrayOf(
        "", "dziesięć", "dwadzieścia", "trzydzieści", "czterdzieści",
        "pięćdziesiąt", "sześćdziesiąt", "siedemdziesiąt", "osiemdziesiąt", "dziewięćdziesiąt"
    )
    private val hundreds = arrayOf(
        "", "sto", "dwieście", "trzysta", "czterysta",
        "pięćset", "sześćset", "siedemset", "osiemset", "dziewięćset"
    )

    private val scaleForms = arrayOf(
        Triple("", "", ""),
        Triple("tysiąc", "tysiące", "tysięcy"),
        Triple("milion", "miliony", "milionów"),
        Triple("miliard", "miliardy", "miliardów")
    )

    fun toWords(grosze: Long): String {
        val isNegative = grosze < 0
        val absolute = abs(grosze)
        val zloty = absolute / 100
        val gr = (absolute % 100).toInt()

        val zlotyWords = if (zloty == 0L) {
            "zero"
        } else {
            convertWholeNumber(zloty)
        }

        val currencyForm = pluralForm(zloty, "złoty", "złote", "złotych")
        val grFormatted = gr.toString().padStart(2, '0')
        val prefix = if (isNegative) "minus " else ""
        return "$prefix$zlotyWords $currencyForm $grFormatted/100"
    }

    private fun convertWholeNumber(number: Long): String {
        val groups = mutableListOf<Int>()
        var remaining = number
        while (remaining > 0) {
            groups.add((remaining % 1000).toInt())
            remaining /= 1000
        }

        val parts = mutableListOf<String>()
        for (i in groups.indices.reversed()) {
            val groupVal = groups[i]
            if (groupVal == 0) continue

            val groupWords = convertHundreds(groupVal)
            val scale = scaleForms.getOrNull(i)
            if (scale != null && i > 0) {
                val form = pluralForm(groupVal.toLong(), scale.first, scale.second, scale.third)
                parts.add("$groupWords $form")
            } else {
                parts.add(groupWords)
            }
        }
        return parts.joinToString(" ")
    }

    private fun convertHundreds(value: Int): String {
        val h = value / 100
        val t = (value % 100) / 10
        val u = value % 10
        val parts = mutableListOf<String>()
        if (h > 0) parts.add(hundreds[h])
        if (t == 1) {
            parts.add(teens[u])
        } else {
            if (t > 1) parts.add(tens[t])
            if (u > 0) parts.add(units[u])
        }
        return parts.joinToString(" ")
    }

    private fun pluralForm(n: Long, singular: String, plural234: String, pluralMany: String): String {
        val mod100 = (n % 100).toInt()
        val mod10 = (n % 10).toInt()
        return when {
            n == 1L -> singular
            mod100 in 12..14 -> pluralMany
            mod10 in 2..4 -> plural234
            else -> pluralMany
        }
    }
}
