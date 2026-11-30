package com.aturdana.app.data.repository

import androidx.room.withTransaction
import com.aturdana.app.data.local.AppDatabase
import com.aturdana.app.data.local.Keuangan
import com.aturdana.app.data.local.ReminderRow
import com.aturdana.app.data.local.Setoran
import com.aturdana.app.data.local.Tabungan
import com.aturdana.app.data.local.TabunganWithSaved
import com.aturdana.app.util.TipeKeuangan
import kotlinx.coroutines.flow.Flow

/** Hasil reset riwayat: id pengingat yang harus dibatalkan dan file foto yang harus dihapus. */
data class ResetResult(val reminderIds: List<Long>, val photoPaths: List<String>)

class FinanceRepository(private val database: AppDatabase) {
    private val keuanganDao = database.keuanganDao()
    private val tabunganDao = database.tabunganDao()
    private val setoranDao = database.setoranDao()

    // ----- Keuangan (data utama) -----
    fun observeKeuangan(userId: Long): Flow<List<Keuangan>> = keuanganDao.observeAll(userId)

    fun observeKeuanganById(id: Long, userId: Long): Flow<Keuangan?> =
        keuanganDao.observeById(id, userId)

    suspend fun getKeuangan(id: Long, userId: Long): Keuangan? = keuanganDao.getById(id, userId)

    /** Insert jika id == 0, selain itu update. Mengembalikan id record. */
    suspend fun saveKeuangan(keuangan: Keuangan): Long =
        if (keuangan.id == 0L) {
            keuanganDao.insert(keuangan)
        } else {
            keuanganDao.update(keuangan)
            keuangan.id
        }

    suspend fun deleteKeuangan(keuangan: Keuangan) = keuanganDao.delete(keuangan)

    /**
     * Reset riwayat: menghapus pemasukan, pengeluaran, dan setoran tabungan.
     * Target tabungan tetap ada. Mengembalikan id catatan yang punya pengingat (untuk dibatalkan).
     */
    suspend fun deleteAllKeuangan(userId: Long): ResetResult {
        val ids = keuanganDao.reminderIds(userId)
        val photos = keuanganDao.photoPaths(userId)
        database.withTransaction {
            keuanganDao.deleteNonSavingByUser(userId)
            setoranDao.deleteAllByUser(userId)
        }
        return ResetResult(ids, photos)
    }

    suspend fun getAllKeuangan(userId: Long): List<Keuangan> = keuanganDao.getAll(userId)

    /** Id catatan terbesar; dipakai sebagai titik awal saat persentase direset. */
    suspend fun maxKeuanganId(userId: Long): Long = keuanganDao.maxId(userId) ?: 0L

    suspend fun pendingKeuanganReminders(userId: Long, from: Long): List<ReminderRow> =
        keuanganDao.pendingReminders(userId, from)

    suspend fun savingReminderIds(userId: Long): List<Long> = tabunganDao.reminderIds(userId)

    // ----- Tabungan -----
    /** Membuat target tabungan sekaligus catatan bertipe Tabungan di riwayat (satu transaksi). */
    suspend fun createSaving(
        userId: Long,
        judul: String,
        deskripsi: String,
        target: Long,
        tanggal: Long,
        pengingat: Boolean
    ): Long = database.withTransaction {
        val savingId = tabunganDao.insert(
            Tabungan(
                userId = userId,
                judul = judul,
                deskripsi = deskripsi,
                target = target,
                tanggal = tanggal,
                pengingat = pengingat
            )
        )
        keuanganDao.insert(
            Keuangan(
                userId = userId,
                judul = judul,
                jumlah = target,
                tipe = TipeKeuangan.SAVING,
                jenis = "",
                tanggal = tanggal,
                deskripsi = deskripsi,
                pengingat = pengingat,
                tabunganId = savingId
            )
        )
        savingId
    }

    /** Memperbarui tabungan dan catatan riwayatnya agar tetap sinkron. */
    suspend fun updateSaving(saving: Tabungan) {
        database.withTransaction {
            tabunganDao.update(saving)
            keuanganDao.findByTabunganId(saving.id)?.let {
                keuanganDao.update(
                    it.copy(
                        judul = saving.judul,
                        jumlah = saving.target,
                        deskripsi = saving.deskripsi,
                        pengingat = saving.pengingat
                    )
                )
            }
        }
    }

    fun observeTabungan(userId: Long): Flow<List<TabunganWithSaved>> =
        tabunganDao.observeWithSaved(userId)

    fun observeTabunganOne(id: Long, userId: Long): Flow<TabunganWithSaved?> =
        tabunganDao.observeOneWithSaved(id, userId)

    fun observeDeposits(tabunganId: Long): Flow<List<Setoran>> =
        setoranDao.observeByTabungan(tabunganId)

    /**
     * Menambah setoran. Jika [expense] diisi (uang berasal dari keuangan), pengeluaran dicatat
     * dalam satu transaksi yang sama sehingga setoran dan pengeluaran selalu konsisten.
     */
    suspend fun addDeposit(
        userId: Long,
        tabunganId: Long,
        jumlah: Long,
        tanggal: Long,
        expense: Keuangan? = null
    ) {
        database.withTransaction {
            setoranDao.insert(
                Setoran(userId = userId, tabunganId = tabunganId, jumlah = jumlah, tanggal = tanggal)
            )
            if (expense != null) keuanganDao.insert(expense)
        }
    }

    /** Menghapus tabungan; catatan riwayat dan setorannya ikut terhapus (cascade). */
    suspend fun deleteTabungan(tabungan: Tabungan) = tabunganDao.delete(tabungan)
}
