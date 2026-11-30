package com.aturdana.app.ui.keuangan

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.data.local.Keuangan
import com.aturdana.app.notification.ReminderScheduler
import com.aturdana.app.util.Args
import com.aturdana.app.util.ImageUtil
import com.aturdana.app.util.UiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetailViewModel(private val app: Application, handle: SavedStateHandle) : AndroidViewModel(app) {
    private val repo = app.appContainer.financeRepository
    private val userId = app.appContainer.session.userId
    val keuanganId: Long = handle.get<Long>(Args.KEUANGAN_ID) ?: -1L

    val state: StateFlow<UiState<Keuangan>> = repo.observeKeuanganById(keuanganId, userId)
        .map<Keuangan?, UiState<Keuangan>> { if (it == null) UiState.Empty else UiState.Success(it) }
        .onStart { emit(UiState.Loading) }
        .catch { emit(UiState.Error(it.message)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun delete() {
        val record = (state.value as? UiState.Success<Keuangan>)?.data ?: return
        viewModelScope.launch {
            try {
                ReminderScheduler.cancelKeuangan(app, record.id)
                repo.deleteKeuangan(record)
                ImageUtil.delete(app, record.fotoPath)
                _messages.send(R.string.deleted_success)
            } catch (e: Exception) {
                _messages.send(R.string.error_generic)
            }
        }
    }
}
