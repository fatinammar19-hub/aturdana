package com.aturdana.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.notification.ReminderScheduler
import com.aturdana.app.util.DateHelper
import com.aturdana.app.util.ImageUtil
import com.aturdana.app.util.PercentResetMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class SettingsViewModel(private val app: Application) : AndroidViewModel(app) {
    private val container = app.appContainer
    private val repo = container.financeRepository
    private val session = container.session
    private val userId = session.userId

    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    /** Menyimpan jam notifikasi lalu menjadwalkan ulang semua pengingat yang aktif. */
    fun setReminderTime(hour: Int, minute: Int) {
        session.reminderHour = hour
        session.reminderMinute = minute
        viewModelScope.launch {
            try {
                val today = DateHelper.startOfDay()
                repo.pendingKeuanganReminders(userId, today).forEach {
                    ReminderScheduler.scheduleKeuangan(app, it.id, it.tanggal)
                }
                repo.savingReminderIds(userId).forEach { ReminderScheduler.scheduleTabungan(app, it) }
                if (session.percentReminderEnabled(userId)) ReminderScheduler.schedulePercent(app, userId)
                _messages.send(R.string.reminder_time_changed)
            } catch (e: Exception) {
                _messages.send(R.string.error_generic)
            }
        }
    }

    fun setPercentReminder(enabled: Boolean) {
        session.setPercentReminderEnabled(userId, enabled)
        if (enabled) ReminderScheduler.schedulePercent(app, userId) else ReminderScheduler.cancelPercent(app, userId)
    }

    fun setPercentMode(mode: PercentResetMode) = session.setPercentMode(userId, mode)

    /** Reset persentase tanpa menghapus riwayat: hanya catatan baru yang dihitung setelah ini. */
    fun resetPercentNow() {
        viewModelScope.launch {
            try {
                session.setPercentBaseline(userId, repo.maxKeuanganId(userId))
                _messages.send(R.string.percent_reset_done)
            } catch (e: Exception) {
                _messages.send(R.string.error_generic)
            }
        }
    }

    /** Reset riwayat (dipindahkan dari Profil): menghapus catatan, setoran, dan file foto. */
    fun resetHistory(onDone: () -> Unit) {
        viewModelScope.launch {
            val result = repo.deleteAllKeuangan(userId)
            result.reminderIds.forEach { ReminderScheduler.cancelKeuangan(app, it) }
            result.photoPaths.forEach { ImageUtil.delete(app, it) }
            onDone()
        }
    }
}
