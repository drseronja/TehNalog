package com.tehnalog.app.util

import com.tehnalog.app.data.db.OrderListItem
import com.tehnalog.app.data.model.Billing

/** Kratak tekstualni izvještaj za Viber / WhatsApp / mail. */
object ReportFormatter {

    fun format(item: OrderListItem, photoCount: Int, technician: String): String {
        val o = item.order
        return buildString {
            appendLine("TEHNIČKI NALOG #${o.id}")
            appendLine("------------------------------")
            appendLine("Klijent: ${item.clientName}")
            if (item.clientAddress.isNotBlank()) appendLine("Adresa: ${item.clientAddress}")
            if (item.clientPhone.isNotBlank()) appendLine("Telefon: ${item.clientPhone}")
            appendLine()
            appendLine("Naslov: ${o.title}")
            appendLine("Tip: ${o.type.label} | Kategorija: ${o.category.label}")
            appendLine("Prioritet: ${o.priority.label}")
            appendLine("Status: ${o.status.label.uppercase()}")
            appendLine("Otvoren: ${Dates.dateTime(o.createdAt)}")
            o.completedAt?.let { appendLine("Završen: ${Dates.dateTime(it)}") }

            if (o.description.isNotBlank()) {
                appendLine()
                appendLine("Opis problema:")
                appendLine(o.description.trim())
            }
            if (o.workDone.isNotBlank()) {
                appendLine()
                appendLine("Urađeno:")
                appendLine(o.workDone.trim())
            }
            if (o.materials.isNotBlank()) {
                appendLine()
                appendLine("Utrošen materijal / delovi:")
                appendLine(o.materials.trim())
            }
            appendLine()
            if (o.billing != Billing.UNDEFINED) appendLine("Obračun: ${o.billing.label}")
            appendLine(
                "Naplaćeno: " + if (o.paid) {
                    "DA" + (o.paidAmount?.let { " – " + Money.format(it, o.currency) } ?: "")
                } else {
                    "NE"
                },
            )
            if (photoCount > 0) appendLine("Fotografije: $photoCount")
            if (technician.isNotBlank()) {
                appendLine()
                appendLine("Serviser: ${technician.trim()}")
            }
        }.trimEnd()
    }
}
