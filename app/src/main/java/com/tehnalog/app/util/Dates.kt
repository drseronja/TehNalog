package com.tehnalog.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Dates {
    fun date(ms: Long): String = SimpleDateFormat("dd.MM.yyyy.", Locale.ROOT).format(Date(ms))
    fun dateTime(ms: Long): String = SimpleDateFormat("dd.MM.yyyy. HH:mm", Locale.ROOT).format(Date(ms))
    fun fileStamp(): String = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.ROOT).format(Date())

    /** Lokalni datum -> UTC ponoć (format koji očekuje Material DatePicker). */
    fun toPickerMillis(local: Long): Long {
        val l = Calendar.getInstance().apply { timeInMillis = local }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(l.get(Calendar.YEAR), l.get(Calendar.MONTH), l.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    /** Uzima dan iz DatePickera (UTC) i zadržava vrijeme (sat/minut) iz [original]. */
    fun mergePickedDate(pickerUtcMillis: Long, original: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = pickerUtcMillis }
        return Calendar.getInstance().apply {
            timeInMillis = original
            set(Calendar.YEAR, utc.get(Calendar.YEAR))
            set(Calendar.MONTH, utc.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }
}
