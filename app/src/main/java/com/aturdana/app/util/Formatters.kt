package com.aturdana.app.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val localeId: Locale = Locale.forLanguageTag("id-ID")

    fun number(value: Long): String = NumberFormat.getInstance(localeId).format(value)

    fun rupiah(value: Long): String = "Rp " + number(value)

    /** Contoh: 19-08-2026 */
    fun date(millis: Long): String = SimpleDateFormat("dd-MM-yyyy", localeId).format(Date(millis))

    /** Contoh: September 2026 */
    fun monthYear(millis: Long): String = SimpleDateFormat("MMMM yyyy", localeId).format(Date(millis))
}
