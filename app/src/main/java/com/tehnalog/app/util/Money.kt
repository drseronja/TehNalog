package com.tehnalog.app.util

import com.tehnalog.app.data.model.Currency
import java.util.Locale

object Money {
    /** 1234.5 -> "1.234,50 BAM" */
    fun format(amount: Double, currency: Currency): String =
        String.format(Locale.GERMANY, "%,.2f", amount) + " " + currency.label

    /** Prihvata "150", "150,50", "150.50", "1.234,50", "1 234,50". Vraća null ako nije broj. */
    fun parse(text: String): Double? {
        var t = text.trim().replace(" ", "").replace(" ", "")
        if (t.isEmpty()) return null
        val lastComma = t.lastIndexOf(',')
        val lastDot = t.lastIndexOf('.')
        t = when {
            lastComma >= 0 && lastDot >= 0 ->
                if (lastComma > lastDot) t.replace(".", "").replace(',', '.') else t.replace(",", "")
            lastComma >= 0 -> t.replace(',', '.')
            else -> t
        }
        return t.toDoubleOrNull()?.takeIf { it >= 0 && !it.isInfinite() && !it.isNaN() }
    }

    /** Za prikaz u polju za unos: 150.0 -> "150", 150.5 -> "150,50" */
    fun toInput(amount: Double): String =
        if (amount % 1.0 == 0.0) amount.toLong().toString()
        else String.format(Locale.GERMANY, "%.2f", amount)
}
