package com.aturdana.app.ui.keuangan

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.data.local.Keuangan
import com.aturdana.app.notification.ReminderScheduler
import com.aturdana.app.util.Args
import com.aturdana.app.util.DateHelper
import com.aturdana.app.util.ImageUtil
import com.aturdana.app.util.TipeKeuangan
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface FormEvent {
    data object Saved : FormEvent
    data class Error(@StringRes val messageRes: Int) : FormEvent
}

/**
 * State form disimpan di ViewModel supaya tidak hilang saat layar diputar.
 * keuanganId > 0 berarti mode ubah (edit), selain itu mode tambah.
 */
class FormViewModel(private val app: Application, handle: SavedStateHandle) : AndroidViewModel(app) {
    private val container = app.appContainer
    private val repo = container.financeRepository
    private val userId = container.session.userId

    val keuanganId: Long = handle.get<Long>(Args.KEUANGAN_ID) ?: -1L
    val isEdit: Boolean get() = keuanganId > 0

    var tipe: String? = null
    var jenis: String? = null
    var tanggal: Long = DateHelper.startOfDay()
    var pengingat: Boolean = false

    /** true setelah field diisi dari data yang sedang diedit (agar tidak menimpa ketikan pengguna). */
    var initialized: Boolean = !isEdit
    private var saving = false

    /** Foto yang sedang dipilih (path file privat). Disimpan di ViewModel agar aman saat layar diputar. */
    private val _foto = MutableStateFlow<String?>(null)
    val foto: StateFlow<String?> = _foto
    private var originalFoto: String? = null
    private var savedOk = false

    private val _existing = MutableStateFlow<Keuangan?>(null)
    val existing: StateFlow<Keuangan?> = _existing

    private val _events = Channel<FormEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        if (isEdit) {
            viewModelScope.launch {
                val record = repo.getKeuangan(keuanganId, userId)
                if (record == null) _events.send(FormEvent.Error(R.string.error_not_found)) else _existing.value = record
            }
        }
    }

    fun applyExisting(record: Keuangan) {
        tipe = record.tipe
        jenis = record.jenis
        tanggal = record.tanggal
        pengingat = record.pengingat
        originalFoto = record.fotoPath
        _foto.value = record.fotoPath
        initialized = true
    }

    fun importPhoto(uri: Uri) {
        viewModelScope.launch {
            val path = ImageUtil.importFromUri(app, uri)
            if (path == null) _events.send(FormEvent.Error(R.string.error_photo)) else replacePhoto(path)
        }
    }

    fun importCameraPhoto() {
        viewModelScope.launch {
            val path = ImageUtil.importFromFile(app, ImageUtil.cameraTempFile(app))
            if (path == null) _events.send(FormEvent.Error(R.string.error_photo)) else replacePhoto(path)
        }
    }

    fun removePhoto() = replacePhoto(null)

    private fun replacePhoto(path: String?) {
        val old = _foto.value
        _foto.value = path
        // Foto baru yang diganti/dibuang sebelum disimpan langsung dihapus dari penyimpanan.
        if (old != null && old != originalFoto) ImageUtil.delete(app, old)
    }

    override fun onCleared() {
        // Form ditutup tanpa menyimpan: buang foto baru yang belum dipakai.
        if (!savedOk) _foto.value?.takeIf { it != originalFoto }?.let { ImageUtil.delete(app, it) }
        super.onCleared()
    }

    /**
     * Tipe Tabungan: jenis keuangan tidak dipakai (boleh kosong). Menyimpan akan membuat target
     * tabungan baru (jumlah = target) yang bisa dibuka dari Beranda maupun Riwayat.
     */
    fun save(judul: String, jumlah: Long, deskripsi: String) {
        val selectedTipe = tipe ?: return
        val isSaving = selectedTipe == TipeKeuangan.SAVING
        val selectedJenis = if (isSaving) "" else (jenis ?: return)
        if (saving) return
        saving = true
        viewModelScope.launch {
            try {
                if (isSaving && !isEdit) {
                    val savingId = repo.createSaving(userId, judul, deskripsi, jumlah, tanggal, pengingat)
                    if (pengingat) ReminderScheduler.scheduleTabungan(app, savingId)
                } else {
                    val record = Keuangan(
                        id = if (isEdit) keuanganId else 0L,
                        userId = userId,
                        judul = judul,
                        jumlah = jumlah,
                        tipe = selectedTipe,
                        jenis = selectedJenis,
                        tanggal = tanggal,
                        deskripsi = deskripsi,
                        pengingat = pengingat,
                        tabunganId = existing.value?.tabunganId,
                        fotoPath = _foto.value
                    )
                    val id = repo.saveKeuangan(record)
                    if (pengingat) {
                        ReminderScheduler.scheduleKeuangan(app, id, tanggal)
                    } else {
                        ReminderScheduler.cancelKeuangan(app, id)
                    }
                }
                // Foto lama yang diganti/dihapus saat edit ikut dibersihkan.
                if (!isSaving || isEdit) {
                    val old = originalFoto
                    if (old != null && old != _foto.value) ImageUtil.delete(app, old)
                }
                // Tipe Tabungan tidak menyimpan foto: buang foto sementara yang sempat dipilih.
                if (isSaving && !isEdit) _foto.value?.let { ImageUtil.delete(app, it) }
                savedOk = true
                _events.send(FormEvent.Saved)
            } catch (e: Exception) {
                saving = false
                _events.send(FormEvent.Error(R.string.error_generic))
            }
        }
    }
}
