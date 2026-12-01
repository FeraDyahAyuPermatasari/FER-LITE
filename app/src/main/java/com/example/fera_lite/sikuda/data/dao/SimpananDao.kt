package com.example.fera_lite.sikuda.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.fera_lite.sikuda.data.entity.SimpananEntity

// [MATERI P13 - ROOM] DAO tabel simpanan
// SUM() bisa bernilai null jika belum ada transaksi, maka tipe kembaliannya Long?
@Dao
interface SimpananDao {
    @Insert
    suspend fun insert(simpanan: SimpananEntity): Long

    @Update
    suspend fun update(simpanan: SimpananEntity)

    @Delete
    suspend fun delete(simpanan: SimpananEntity)

    @Query("SELECT * FROM simpanan WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): SimpananEntity?

    @Query("SELECT * FROM simpanan WHERE anggotaId = :anggotaId ORDER BY createdAt DESC")
    suspend fun getByAnggota(anggotaId: Int): List<SimpananEntity>

    @Query("SELECT SUM(jumlah) FROM simpanan WHERE jenis = :jenis")
    suspend fun totalJenis(jenis: String): Long?

    @Query("SELECT SUM(jumlah) FROM simpanan WHERE anggotaId = :anggotaId AND jenis = :jenis")
    suspend fun totalJenisAnggota(anggotaId: Int, jenis: String): Long?

    @Query("SELECT COUNT(*) FROM simpanan WHERE anggotaId = :anggotaId")
    suspend fun jumlahTransaksi(anggotaId: Int): Int
}
