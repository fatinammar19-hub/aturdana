package com.aturdana.app.ui.riwayat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aturdana.app.appContainer
import com.aturdana.app.data.local.Keuangan
import com.aturdana.app.util.DateHelper
import com.aturdana.app.util.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

enum class SortOrder { NEWEST, OLDEST, HIGHEST, LOWEST }

data class RiwayatFilter(val tipe: String? = null, val sort: SortOrder = SortOrder.NEWEST)

sealed interface HistoryRow {
    data class Header(val monthStart: Long) : HistoryRow
    data class Item(val keuangan: Keuangan) : HistoryRow
}

data class HistoryUi(val rows: List<HistoryRow>, val hasAnyData: Boolean)

class RiwayatViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = app.appContainer.financeRepository
    private val userId = app.appContainer.session.userId

    private val refresh = MutableStateFlow(0)
    private val _query = MutableStateFlow("")
    private val _filter = MutableStateFlow(RiwayatFilter())
    val query: StateFlow<String> = _query
    val filter: StateFlow<RiwayatFilter> = _filter

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<UiState<HistoryUi>> = refresh
        .flatMapLatest {
            combine(repo.observeKeuangan(userId), _query, _filter) { all, q, f -> build(all, q, f) }
                .map<HistoryUi, UiState<HistoryUi>> { UiState.Success(it) }
                .onStart { emit(UiState.Loading) }
                .catch { emit(UiState.Error(it.message)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun setQuery(value: String) {
        _query.value = value
    }

    fun setFilter(value: RiwayatFilter) {
        _filter.value = value
    }

    fun retry() {
        refresh.value = refresh.value + 1
    }

    private fun build(all: List<Keuangan>, query: String, filter: RiwayatFilter): HistoryUi {
        val q = query.trim().lowercase()
        var list = all.filter { filter.tipe == null || it.tipe == filter.tipe }
        if (q.isNotEmpty()) {
            list = list.filter {
                it.judul.lowercase().contains(q) ||
                    it.deskripsi.lowercase().contains(q) ||
                    it.jenis.lowercase().contains(q)
            }
        }
        list = when (filter.sort) {
            SortOrder.NEWEST -> list.sortedWith(compareByDescending<Keuangan> { it.tanggal }.thenByDescending { it.id })
            SortOrder.OLDEST -> list.sortedWith(compareBy<Keuangan> { it.tanggal }.thenBy { it.id })
            SortOrder.HIGHEST -> list.sortedByDescending { it.jumlah }
            SortOrder.LOWEST -> list.sortedBy { it.jumlah }
        }
        val rows = if (filter.sort == SortOrder.NEWEST || filter.sort == SortOrder.OLDEST) {
            groupByMonth(list)
        } else {
            list.map { HistoryRow.Item(it) }
        }
        return HistoryUi(rows, hasAnyData = all.isNotEmpty())
    }

    private fun groupByMonth(list: List<Keuangan>): List<HistoryRow> {
        val result = mutableListOf<HistoryRow>()
        var currentMonth = -1L
        for (item in list) {
            val month = DateHelper.monthStart(item.tanggal)
            if (month != currentMonth) {
                currentMonth = month
                result.add(HistoryRow.Header(month))
            }
            result.add(HistoryRow.Item(item))
        }
        return result
    }
}
