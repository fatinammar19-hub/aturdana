package com.aturdana.app.ui.home

import android.content.Context
import android.view.LayoutInflater
import androidx.core.content.ContextCompat
import com.aturdana.app.R
import com.aturdana.app.data.local.Keuangan
import com.aturdana.app.databinding.DialogHistoryChartBinding
import com.aturdana.app.util.Formatters
import com.aturdana.app.util.TipeKeuangan
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Popup grafik batang pemasukan/pengeluaran: 7 hari terakhir (per hari) atau 12 bulan terakhir (per bulan). */
object HistoryChartDialog {

    fun show(context: Context, records: List<Keuangan>) {
        val b = DialogHistoryChartBinding.inflate(LayoutInflater.from(context))
        val dayLabels = context.resources.getStringArray(R.array.days_short).toList()

        fun render() {
            val tipe = if (b.cgChartType.checkedChipId == R.id.chipChartIncome) {
                TipeKeuangan.INCOME
            } else {
                TipeKeuangan.EXPENSE
            }
            val range = if (b.cgChartRange.checkedChipId == R.id.chipChartMonths) {
                ChartRange.MONTHS_12
            } else {
                ChartRange.DAYS_7
            }
            val result = ChartBuilder.build(records, tipe, range, dayLabels)
            val barColor = if (tipe == TipeKeuangan.EXPENSE) R.color.status_danger else R.color.brand_cyan
            b.chart.setBarColor(ContextCompat.getColor(context, barColor))
            b.chart.setData(result.values, result.labels)
            b.tvChartTotal.text = context.getString(
                if (range == ChartRange.DAYS_7) R.string.chart_total_days else R.string.chart_total_months,
                Formatters.rupiah(result.total)
            )
        }

        b.cgChartType.check(R.id.chipChartExpense)
        b.cgChartRange.check(R.id.chipChartDays)
        b.cgChartType.setOnCheckedStateChangeListener { _, _ -> render() }
        b.cgChartRange.setOnCheckedStateChangeListener { _, _ -> render() }
        render()

        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.chart_title)
            .setView(b.root)
            .setPositiveButton(R.string.back, null) // tombol Kembali di kanan bawah
            .show()
    }
}
