package com.aturdana.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert
    suspend fun insert(user: User): Long

    @Update
    suspend fun update(user: User)

    @Query("SELECT * FROM users WHERE firebaseUid = :uid LIMIT 1")
    suspend fun findByFirebaseUid(uid: String): User?

    @Query("SELECT * FROM users WHERE email = :email COLLATE NOCASE LIMIT 1")
    suspend fun findByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): User?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<User?>
}

@Dao
interface KeuanganDao {
    @Query("SELECT * FROM keuangan WHERE userId = :userId ORDER BY tanggal DESC, id DESC")
    fun observeAll(userId: Long): Flow<List<Keuangan>>

    @Query("SELECT * FROM keuangan WHERE id = :id AND userId = :userId LIMIT 1")
    fun observeById(id: Long, userId: Long): Flow<Keuangan?>

    @Query("SELECT * FROM keuangan WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getById(id: Long, userId: Long): Keuangan?

    @Query("SELECT * FROM keuangan WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): Keuangan?

    @Query("SELECT * FROM keuangan WHERE tabunganId = :tabunganId LIMIT 1")
    suspend fun findByTabunganId(tabunganId: Long): Keuangan?

    @Query("SELECT id FROM keuangan WHERE userId = :userId AND pengingat = 1 AND tipe != 'SAVING'")
    suspend fun reminderIds(userId: Long): List<Long>

    @Query("SELECT * FROM keuangan WHERE userId = :userId")
    suspend fun getAll(userId: Long): List<Keuangan>

    @Query("SELECT MAX(id) FROM keuangan WHERE userId = :userId")
    suspend fun maxId(userId: Long): Long?

    @Query("SELECT id, tanggal FROM keuangan WHERE userId = :userId AND pengingat = 1 AND tipe != 'SAVING' AND tanggal >= :from")
    suspend fun pendingReminders(userId: Long, from: Long): List<ReminderRow>

    @Query("SELECT fotoPath FROM keuangan WHERE userId = :userId AND fotoPath IS NOT NULL AND tipe != 'SAVING'")
    suspend fun photoPaths(userId: Long): List<String>

    @Insert
    suspend fun insert(keuangan: Keuangan): Long

    @Update
    suspend fun update(keuangan: Keuangan)

    @Delete
    suspend fun delete(keuangan: Keuangan)

    /** Menghapus pemasukan & pengeluaran; catatan tabungan ikut target tabungannya. */
    @Query("DELETE FROM keuangan WHERE userId = :userId AND tipe != 'SAVING'")
    suspend fun deleteNonSavingByUser(userId: Long)
}

@Dao
interface TabunganDao {
    @Query(
        "SELECT t.*, COALESCE((SELECT SUM(s.jumlah) FROM setoran s WHERE s.tabunganId = t.id), 0) AS terkumpul " +
            "FROM tabungan t WHERE t.userId = :userId ORDER BY t.tanggal DESC, t.id DESC"
    )
    fun observeWithSaved(userId: Long): Flow<List<TabunganWithSaved>>

    @Query(
        "SELECT t.*, COALESCE((SELECT SUM(s.jumlah) FROM setoran s WHERE s.tabunganId = t.id), 0) AS terkumpul " +
            "FROM tabungan t WHERE t.id = :id AND t.userId = :userId LIMIT 1"
    )
    fun observeOneWithSaved(id: Long, userId: Long): Flow<TabunganWithSaved?>

    @Query("SELECT * FROM tabungan WHERE userId = :userId ORDER BY judul COLLATE NOCASE")
    fun observeList(userId: Long): Flow<List<Tabungan>>

    @Query("SELECT * FROM tabungan WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Tabungan?

    @Query("SELECT id FROM tabungan WHERE userId = :userId AND pengingat = 1")
    suspend fun reminderIds(userId: Long): List<Long>

    @Insert
    suspend fun insert(tabungan: Tabungan): Long

    @Update
    suspend fun update(tabungan: Tabungan)

    @Delete
    suspend fun delete(tabungan: Tabungan)
}

@Dao
interface SetoranDao {
    @Insert
    suspend fun insert(setoran: Setoran): Long

    @Query("SELECT * FROM setoran WHERE tabunganId = :tabunganId ORDER BY tanggal DESC")
    fun observeByTabungan(tabunganId: Long): Flow<List<Setoran>>

    @Query("DELETE FROM setoran WHERE userId = :userId")
    suspend fun deleteAllByUser(userId: Long)
}
