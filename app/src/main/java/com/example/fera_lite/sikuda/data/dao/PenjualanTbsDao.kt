package com.example.fera_lite.sikuda.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.fera_lite.sikuda.data.entity.PenjualanTbsEntity

// [MATERI P13 - ROOM] DAO tabel penjualan_tbs (dipakai menu Tracking Aktivitas)
@Dao
interface PenjualanTbsDao {
    @Insert
    suspend fun insert(penjualan: PenjualanTbsEntity): Long

    @Query("SELECT * FROM penjualan_tbs WHERE anggotaId = :anggotaId ORDER BY tanggal DESC")
    suspend fun getByAnggota(anggotaId: Int): List<PenjualanTbsEntity>

    @Query("SELECT SUM(beratKg) FROM penjualan_tbs WHERE anggotaId = :anggotaId")
    suspend fun totalBerat(anggotaId: Int): Double?

    @Query("SELECT MAX(tanggal) FROM penjualan_tbs WHERE anggotaId = :anggotaId")
    suspend fun transaksiTerakhir(anggotaId: Int): Long?

    @Query("SELECT COUNT(*) FROM penjualan_tbs WHERE anggotaId = :anggotaId")
    suspend fun jumlahTransaksi(anggotaId: Int): Int
}
