package com.aturdana.app.ui.saving

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.data.local.Keuangan
import com.aturdana.app.data.local.Setoran
import com.aturdana.app.data.local.Tabungan
import com.aturdana.app.data.local.TabunganWithSaved
import com.aturdana.app.notification.ReminderScheduler
import com.aturdana.app.util.Args
import com.aturdana.app.util.DateHelper
import com.aturdana.app.util.TipeKeuangan
import com.aturdana.app.util.UiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SavingUi(val saving: Tabungan, val saved: Long, val week: List<Long>) {
    val percent: Int
        get() = if (saving.target > 0) (saved * 100 / saving.target).coerceIn(0L, 100L).toInt() else 0
}

class SavingViewModel(private val app: Application, handle: SavedStateHandle) : AndroidViewModel(app) {
    private val container = app.appContainer
    private val repo = container.financeRepository
    private val userId = container.session.userId
    val tabunganId: Long = handle.get<Long>(Args.TABUNGAN_ID) ?: -1L

    val state: StateFlow<UiState<SavingUi>> =
        combine<TabunganWithSaved?, List<Setoran>, UiState<SavingUi>>(
            repo.observeTabunganOne(tabunganId, userId),
            repo.observeDeposits(tabunganId)
        ) { saving, deposits ->
            if (saving == null) {
                UiState.Empty
            } else {
                UiState.Success(SavingUi(saving.tabungan, saving.terkumpul, weekly(deposits)))
            }
        }
            .onStart { emit(UiState.Loading) }
            .catch { emit(UiState.Error(it.message)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private fun current(): Tabungan? = (state.value as? UiState.Success<SavingUi>)?.data?.saving

    private fun weekly(deposits: List<Setoran>): List<Long> {
        val days = DateHelper.currentWeekDayStarts()
        return days.map { day ->
            deposits.filter { DateHelper.startOfDay(it.tanggal) == day }.sumOf { it.jumlah }
        }
    }

    /** [fromFinance] true: uang berasal dari keuangan, jadi setoran juga dicatat sebagai pengeluaran. */
    fun deposit(amount: Long, fromFinance: Boolean) {
        val saving = current() ?: return
        viewModelScope.launch {
            try {
                val today = DateHelper.startOfDay()
                val expense = if (fromFinance) {
                    Keuangan(
                        userId = userId,
                        judul = app.getString(R.string.saving_expense_title, saving.judul),
                        jumlah = amount,
                        tipe = TipeKeuangan.EXPENSE,
                        jenis = app.getString(R.string.category_saving),
                        tanggal = today,
                        deskripsi = app.getString(R.string.saving_expense_note),
                        pengingat = false
                    )
                } else {
                    null
                }
                repo.addDeposit(userId, saving.id, amount, today, expense)
                _messages.send(
                    if (fromFinance) R.string.saving_deposit_success_expense else R.string.saving_deposit_success
                )
            } catch (e: Exception) {
                _messages.send(R.string.error_generic)
            }
        }
    }

    fun update(judul: String, deskripsi: String, target: Long) {
        val saving = current() ?: return
        viewModelScope.launch {
            try {
                repo.updateSaving(saving.copy(judul = judul, deskripsi = deskripsi, target = target))
                _messages.send(R.string.saving_updated)
            } catch (e: Exception) {
                _messages.send(R.string.error_generic)
            }
        }
    }

    fun setReminder(enabled: Boolean) {
        val saving = current() ?: return
        viewModelScope.launch {
            try {
                repo.updateSaving(saving.copy(pengingat = enabled))
                if (enabled) {
                    ReminderScheduler.scheduleTabungan(app, saving.id)
                } else {
                    ReminderScheduler.cancelTabungan(app, saving.id)
                }
            } catch (e: Exception) {
                _messages.send(R.string.error_generic)
            }
        }
    }

    fun delete() {
        val saving = current() ?: return
        viewModelScope.launch {
            try {
                ReminderScheduler.cancelTabungan(app, saving.id)
                repo.deleteTabungan(saving)
            } catch (e: Exception) {
                _messages.send(R.string.error_generic)
            }
        }
    }
}
