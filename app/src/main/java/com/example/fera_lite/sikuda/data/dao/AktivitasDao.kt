package com.example.fera_lite.sikuda.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.fera_lite.sikuda.data.entity.AktivitasEntity

// [MATERI P13 - ROOM] DAO tabel aktivitas (riwayat kegiatan admin di Beranda)
@Dao
interface AktivitasDao {
    @Insert
    suspend fun insert(aktivitas: AktivitasEntity): Long

    @Query("SELECT * FROM aktivitas ORDER BY createdAt DESC LIMIT :batas")
    suspend fun terbaru(batas: Int): List<AktivitasEntity>
}
