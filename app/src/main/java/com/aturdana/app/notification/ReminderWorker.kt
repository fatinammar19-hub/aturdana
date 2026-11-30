package com.aturdana.app.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.ui.home.FinanceStatus
import com.aturdana.app.ui.home.HomeSummary
import com.aturdana.app.util.Formatters
import com.aturdana.app.util.periodLabelRes

/** Menampilkan notifikasi pengingat untuk catatan keuangan atau target tabungan. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = applicationContext.appContainer
        if (!container.session.notificationsEnabled) return Result.success()

        val id = inputData.getLong(KEY_ID, -1L)
        if (id < 0) return Result.success()

        when (inputData.getString(KEY_KIND)) {
            KIND_KEUANGAN -> {
                val record = container.database.keuanganDao().findById(id)
                if (record != null && record.pengingat && record.userId == container.session.userId) {
                    NotificationHelper.show(
                        applicationContext,
                        id.toInt(),
                        applicationContext.getString(R.string.notif_title_keuangan),
                        applicationContext.getString(
                            R.string.notif_text_keuangan, record.judul, Formatters.rupiah(record.jumlah)
                        )
                    )
                }
            }
            KIND_PERCENT -> {
                // KEY_ID berisi id pengguna pemilik pengingat ini.
                val session = container.session
                if (!session.percentReminderEnabled(id)) {
                    ReminderScheduler.cancelPercent(applicationContext, id)
                } else if (id == session.userId) {
                    val settings = session.percentSettings(id)
                    val summary = HomeSummary.from(container.financeRepository.getAllKeuangan(id), settings)
                    val period = applicationContext.getString(settings.mode.periodLabelRes())
                    when (summary.status) {
                        FinanceStatus.WARNING -> NotificationHelper.show(
                            applicationContext,
                            NOTIF_PERCENT_OFFSET + id.toInt(),
                            applicationContext.getString(R.string.notif_title_percent_warning),
                            applicationContext.getString(R.string.notif_text_percent_warning, summary.percent, period)
                        )
                        FinanceStatus.DANGER -> NotificationHelper.show(
                            applicationContext,
                            NOTIF_PERCENT_OFFSET + id.toInt(),
                            applicationContext.getString(R.string.notif_title_percent_danger),
                            applicationContext.getString(R.string.notif_text_percent_danger, summary.percent, period)
                        )
                        else -> Unit
                    }
                }
            }
            KIND_TABUNGAN -> {
                val saving = container.database.tabunganDao().getById(id)
                if (saving == null || !saving.pengingat) {
                    ReminderScheduler.cancelTabungan(applicationContext, id)
                } else if (saving.userId == container.session.userId) {
                    NotificationHelper.show(
                        applicationContext,
                        NOTIF_SAVING_OFFSET + id.toInt(),
                        applicationContext.getString(R.string.notif_title_tabungan),
                        applicationContext.getString(R.string.notif_text_tabungan, saving.judul)
                    )
                }
            }
        }
        return Result.success()
    }

    companion object {
        const val KEY_KIND = "kind"
        const val KEY_ID = "id"
        const val KIND_KEUANGAN = "keuangan"
        const val KIND_TABUNGAN = "tabungan"
        const val KIND_PERCENT = "percent"
        private const val NOTIF_SAVING_OFFSET = 1_000_000
        private const val NOTIF_PERCENT_OFFSET = 2_000_000
    }
}
