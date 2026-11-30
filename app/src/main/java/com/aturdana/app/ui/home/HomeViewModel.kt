package com.aturdana.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.data.local.Keuangan
import com.aturdana.app.data.local.TabunganWithSaved
import com.aturdana.app.util.DateHelper
import com.aturdana.app.util.PercentResetMode
import com.aturdana.app.util.PercentSettings
import com.aturdana.app.util.TipeKeuangan
import com.aturdana.app.util.UiState
import com.aturdana.app.util.asListState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FinanceStatus { NO_DATA, SAFE, WARNING, DANGER }

/** Ringkasan periode berjalan (sesuai pengaturan reset): persentase pengeluaran terhadap pemasukan. */
data class HomeSummary(
    val income: Long,
    val expense: Long,
    val mode: PercentResetMode = PercentResetMode.MONTHLY
) {
    val percent: Int
        get() = when {
            income > 0 -> (expense * 100 / income).coerceAtMost(999L).toInt()
            expense > 0 -> 100
            else -> 0
        }

    val status: FinanceStatus
        get() = when {
            income == 0L && expense == 0L -> FinanceStatus.NO_DATA
            percent <= 50 -> FinanceStatus.SAFE
            percent <= 80 -> FinanceStatus.WARNING
            else -> FinanceStatus.DANGER
        }

    companion object {
        val EMPTY = HomeSummary(0, 0)

        /** Hanya catatan dalam periode dan setelah titik reset ([PercentSettings.baselineId]) yang dihitung. */
        fun from(
            records: List<Keuangan>,
            settings: PercentSettings,
            now: Long = System.currentTimeMillis()
        ): HomeSummary {
            val (start, end) = settings.period(now)
            val counted = records.filter {
                it.id > settings.baselineId && it.tanggal >= start && it.tanggal < end
            }
            return HomeSummary(
                income = counted.filter { it.tipe == TipeKeuangan.INCOME }.sumOf { it.jumlah },
                expense = counted.filter { it.tipe == TipeKeuangan.EXPENSE }.sumOf { it.jumlah },
                mode = settings.mode
            )
        }
    }
}

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val container = app.appContainer
    private val repo = container.financeRepository
    private val userId = container.session.userId

    private val refresh = MutableStateFlow(0)

    /** Seluruh catatan pengguna (dipakai popup grafik); aktif terus agar nilainya selalu terbaru. */
    val records: StateFlow<List<Keuangan>> = repo.observeKeuangan(userId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val percentSettings = MutableStateFlow(container.session.percentSettings(userId))

    val summary: StateFlow<HomeSummary> = combine(records, percentSettings) { list, settings ->
        HomeSummary.from(list, settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeSummary.EMPTY)

    /** Dipanggil saat Beranda tampil lagi (pengaturan reset persen bisa berubah di halaman Pengaturan). */
    fun reloadSettings() {
        percentSettings.value = container.session.percentSettings(userId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val savings: StateFlow<UiState<List<TabunganWithSaved>>> = refresh
        .flatMapLatest { repo.observeTabungan(userId).asListState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun retry() {
        refresh.value = refresh.value + 1
    }

    fun addSaving(judul: String, deskripsi: String, target: Long) {
        viewModelScope.launch {
            try {
                repo.createSaving(userId, judul, deskripsi, target, DateHelper.startOfDay(), false)
                _messages.send(R.string.saving_created)
            } catch (e: Exception) {
                _messages.send(R.string.error_generic)
            }
        }
    }

}
