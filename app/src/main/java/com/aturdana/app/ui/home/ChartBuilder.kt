package com.aturdana.app.ui.home

import com.aturdana.app.data.local.Keuangan
import com.aturdana.app.util.DateHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ChartRange { DAYS_7, MONTHS_12 }

data class ChartResult(val values: List<Long>, val labels: List<String>, val total: Long)

/** Mengelompokkan catatan per hari (7 hari terakhir) atau per bulan (12 bulan terakhir). */
object ChartBuilder {
    private val localeId: Locale = Locale.forLanguageTag("id-ID")

    /** [dayLabels] berurutan Senin..Minggu. */
    fun build(
        records: List<Keuangan>,
        tipe: String,
        range: ChartRange,
        dayLabels: List<String>,
        now: Long = System.currentTimeMillis()
    ): ChartResult {
        val filtered = records.filter { it.tipe == tipe }
        return when (range) {
            ChartRange.DAYS_7 -> byDay(filtered, dayLabels, now)
            ChartRange.MONTHS_12 -> byMonth(filtered, now)
        }
    }

    private fun byDay(records: List<Keuangan>, dayLabels: List<String>, now: Long): ChartResult {
        val cal = Calendar.getInstance().apply {
            timeInMillis = DateHelper.startOfDay(now)
            add(Calendar.DAY_OF_YEAR, -6)
        }
        val starts = mutableListOf<Long>()
        val labels = mutableListOf<String>()
        repeat(7) {
            starts.add(cal.timeInMillis)
            labels.add(dayLabels.getOrElse((cal.get(Calendar.DAY_OF_WEEK) + 5) % 7) { "" })
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        val sums = records.groupBy { DateHelper.startOfDay(it.tanggal) }
            .mapValues { entry -> entry.value.sumOf { it.jumlah } }
        val values = starts.map { sums[it] ?: 0L }
        return ChartResult(values, labels, values.sum())
    }

    private fun byMonth(records: List<Keuangan>, now: Long): ChartResult {
        val format = SimpleDateFormat("MMM", localeId)
        val cal = Calendar.getInstance().apply {
            timeInMillis = DateHelper.monthStart(now)
            add(Calendar.MONTH, -11)
        }
        val starts = mutableListOf<Long>()
        val labels = mutableListOf<String>()
        repeat(12) {
            starts.add(cal.timeInMillis)
            labels.add(format.format(Date(cal.timeInMillis)))
            cal.add(Calendar.MONTH, 1)
        }
        val sums = records.groupBy { DateHelper.monthStart(it.tanggal) }
            .mapValues { entry -> entry.value.sumOf { it.jumlah } }
        val values = starts.map { sums[it] ?: 0L }
        return ChartResult(values, labels, values.sum())
    }
}
