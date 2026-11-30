package com.aturdana.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Profil lokal pengguna. Autentikasi dilakukan Firebase; baris ini menghubungkan akun Firebase
 * ([firebaseUid]) dengan data lokal (Room) yang dipakai id [id] sebagai pemilik.
 */
@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true), Index(value = ["firebaseUid"], unique = true)]
)
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val email: String,
    val firebaseUid: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/** Target tabungan milik pengguna. */
@Entity(tableName = "tabungan", indices = [Index("userId")])
data class Tabungan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val judul: String,
    val deskripsi: String,
    val target: Long,
    val tanggal: Long,
    val pengingat: Boolean = false
)

/**
 * DATA UTAMA aplikasi: satu catatan keuangan (pemasukan / pengeluaran / tabungan).
 * Atribut selain id: userId, judul, jumlah, tipe, jenis, tanggal, deskripsi, pengingat, tabunganId.
 */
@Entity(
    tableName = "keuangan",
    foreignKeys = [
        ForeignKey(
            entity = Tabungan::class,
            parentColumns = ["id"],
            childColumns = ["tabunganId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId"), Index("tabunganId")]
)
data class Keuangan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val judul: String,
    val jumlah: Long,
    val tipe: String,
    val jenis: String,
    val tanggal: Long,
    val deskripsi: String,
    val pengingat: Boolean,
    val tabunganId: Long? = null,
    /** Path file foto (penyimpanan privat aplikasi); null bila tidak ada foto. */
    val fotoPath: String? = null
)

/** Setoran ke sebuah tabungan (dipakai untuk saldo dan grafik harian). */
@Entity(
    tableName = "setoran",
    foreignKeys = [
        ForeignKey(
            entity = Tabungan::class,
            parentColumns = ["id"],
            childColumns = ["tabunganId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tabunganId"), Index("userId")]
)
data class Setoran(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val tabunganId: Long,
    val jumlah: Long,
    val tanggal: Long
)

/** Tabungan beserta total yang sudah terkumpul (hasil agregasi query). */
data class TabunganWithSaved(
    @Embedded val tabungan: Tabungan,
    val terkumpul: Long
)

/** Hasil query ringan: id dan tanggal catatan yang punya pengingat. */
data class ReminderRow(val id: Long, val tanggal: Long)
