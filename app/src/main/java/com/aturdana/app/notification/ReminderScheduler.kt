package com.aturdana.app.notification

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.aturdana.app.appContainer
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Menjadwalkan notifikasi lokal memakai WorkManager (tidak butuh izin alarm eksak).
 * Jam tampil mengikuti pengaturan pengguna (bawaan 08.00).
 */
object ReminderScheduler {
    private const val MIN_DELAY_MS = 5_000L

    private fun hour(context: Context) = context.appContainer.session.reminderHour
    private fun minute(context: Context) = context.appContainer.session.reminderMinute

    /** Pengingat sekali, pada jam pengaturan di tanggal catatan. */
    fun scheduleKeuangan(context: Context, id: Long, dateMillis: Long) {
        val offset = TimeUnit.HOURS.toMillis(hour(context).toLong()) +
            TimeUnit.MINUTES.toMillis(minute(context).toLong())
        val delay = maxOf(dateMillis + offset - System.currentTimeMillis(), MIN_DELAY_MS)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_KIND to ReminderWorker.KIND_KEUANGAN, ReminderWorker.KEY_ID to id))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("keuangan_$id", ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelKeuangan(context: Context, id: Long) {
        WorkManager.getInstance(context).cancelUniqueWork("keuangan_$id")
    }

    /** Pengingat menabung harian pada jam pengaturan. */
    fun scheduleTabungan(context: Context, id: Long) {
        enqueueDaily(context, "tabungan_$id", ReminderWorker.KIND_TABUNGAN, id)
    }

    fun cancelTabungan(context: Context, id: Long) {
        WorkManager.getInstance(context).cancelUniqueWork("tabungan_$id")
    }

    /** Pengingat harian kondisi keuangan Beranda (hanya muncul saat waspada atau boros). */
    fun schedulePercent(context: Context, userId: Long) {
        enqueueDaily(context, "percent_$userId", ReminderWorker.KIND_PERCENT, userId)
    }

    fun cancelPercent(context: Context, userId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork("percent_$userId")
    }

    private fun enqueueDaily(context: Context, name: String, kind: String, id: Long) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayUntilNext(hour(context), minute(context)), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_KIND to kind, ReminderWorker.KEY_ID to id))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(name, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private fun delayUntilNext(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        return next.timeInMillis - now.timeInMillis
    }
}
