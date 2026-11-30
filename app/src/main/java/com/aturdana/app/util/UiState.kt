package com.aturdana.app.util

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** State layar: loading, kosong (empty), sukses, atau error. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String?) : UiState<Nothing>
}

fun <T> Flow<List<T>>.asListState(): Flow<UiState<List<T>>> =
    map<List<T>, UiState<List<T>>> { if (it.isEmpty()) UiState.Empty else UiState.Success(it) }
        .onStart { emit(UiState.Loading) }
        .catch { emit(UiState.Error(it.message)) }
