package com.aturdana.app.util

/** Cara persentase Beranda direset: manual, atau otomatis per hari / minggu / bulan. */
enum class PercentResetMode { MANUAL, DAILY, WEEKLY, MONTHLY }

/**
 * [baselineId]: hanya catatan dengan id lebih besar yang dihitung (dipakai untuk "reset persen"
 * tanpa menghapus riwayat). [mode] menentukan rentang tanggal yang dihitung.
 */
data class PercentSettings(
    val mode: PercentResetMode = PercentResetMode.MONTHLY,
    val baselineId: Long = 0L
) {
    /** Rentang tanggal [awal, akhir) yang dihitung pada persentase. */
    fun period(now: Long = System.currentTimeMillis()): Pair<Long, Long> = when (mode) {
        PercentResetMode.MANUAL -> 0L to Long.MAX_VALUE
        PercentResetMode.DAILY -> DateHelper.startOfDay(now) to DateHelper.nextDayStart(now)
        PercentResetMode.WEEKLY -> DateHelper.weekStart(now) to DateHelper.nextWeekStart(now)
        PercentResetMode.MONTHLY -> DateHelper.monthStart(now) to DateHelper.nextMonthStart(now)
    }
}
