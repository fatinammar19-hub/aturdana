package com.aturdana.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [User::class, Keuangan::class, Tabungan::class, Setoran::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun keuanganDao(): KeuanganDao
    abstract fun tabunganDao(): TabunganDao
    abstract fun setoranDao(): SetoranDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null


        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aturdana.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
