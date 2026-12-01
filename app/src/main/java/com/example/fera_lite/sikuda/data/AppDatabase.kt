package com.example.fera_lite.sikuda.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.fera_lite.sikuda.data.dao.AktivitasDao
import com.example.fera_lite.sikuda.data.dao.AnggotaDao
import com.example.fera_lite.sikuda.data.dao.PenggunaDao
import com.example.fera_lite.sikuda.data.dao.PenjualanTbsDao
import com.example.fera_lite.sikuda.data.dao.SimpananDao
import com.example.fera_lite.sikuda.data.entity.AktivitasEntity
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.data.entity.PenggunaEntity
import com.example.fera_lite.sikuda.data.entity.PenjualanTbsEntity
import com.example.fera_lite.sikuda.data.entity.SimpananEntity

// [MATERI P13 - ROOM] AppDatabase menghubungkan Entity dan Dao dengan SQLite.
// Setiap ada tabel baru, Entity & Dao didaftarkan di sini lalu version dinaikkan.
@Database(
    entities = [
        PenggunaEntity::class,
        AnggotaEntity::class,
        SimpananEntity::class,
        PenjualanTbsEntity::class,
        AktivitasEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun penggunaDao(): PenggunaDao
    abstract fun anggotaDao(): AnggotaDao
    abstract fun simpananDao(): SimpananDao
    abstract fun penjualanTbsDao(): PenjualanTbsDao
    abstract fun aktivitasDao(): AktivitasDao

    // [MATERI P13 - ROOM] companion object -> pola Singleton,
    // hanya satu instance database selama aplikasi berjalan
    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sikuda_database"
                )
                    .fallbackToDestructiveMigration() // jika skema berubah, database dibuat ulang
                    .build().also { INSTANCE = it }
            }
        }
    }
}
