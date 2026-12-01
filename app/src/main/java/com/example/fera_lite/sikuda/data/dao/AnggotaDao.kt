package com.example.fera_lite.sikuda.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity

// [MATERI P13 - ROOM] DAO tabel anggota
// Berisi query Create, Read, Update, Delete untuk pendaftaran, verifikasi dan data anggota.
@Dao
interface AnggotaDao {
    @Insert
    suspend fun insert(anggota: AnggotaEntity): Long

    @Update
    suspend fun update(anggota: AnggotaEntity)

    @Delete
    suspend fun delete(anggota: AnggotaEntity)

    @Query("SELECT * FROM anggota WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): AnggotaEntity?

    @Query("SELECT * FROM anggota WHERE nik = :nik LIMIT 1")
    suspend fun cariNik(nik: String): AnggotaEntity?

    // Semua pengajuan pendaftaran (calon anggota), terbaru di atas
    @Query("SELECT * FROM anggota ORDER BY createdAt DESC")
    suspend fun getAll(): List<AnggotaEntity>

    @Query("SELECT * FROM anggota WHERE status = :status ORDER BY createdAt DESC")
    suspend fun getByStatus(status: String): List<AnggotaEntity>

    // Anggota resmi (sudah diterima): aktif, pasif dan keluar
    @Query("SELECT * FROM anggota WHERE status IN ('AKTIF', 'PASIF', 'KELUAR') ORDER BY nama ASC")
    suspend fun getAnggotaResmi(): List<AnggotaEntity>

    // Anggota yang boleh bertransaksi simpanan: aktif dan pasif
    @Query("SELECT * FROM anggota WHERE status IN ('AKTIF', 'PASIF') ORDER BY nama ASC")
    suspend fun getAnggotaSimpanan(): List<AnggotaEntity>

    @Query("SELECT COUNT(*) FROM anggota WHERE status = :status")
    suspend fun hitungStatus(status: String): Int

    @Query("SELECT COUNT(*) FROM anggota")
    suspend fun jumlah(): Int

    // Jumlah pengajuan yang diverifikasi (diterima/ditolak) sejak waktu tertentu, misal hari ini
    @Query("SELECT COUNT(*) FROM anggota WHERE status = :status AND tanggalVerifikasi >= :sejak")
    suspend fun hitungVerifikasiSejak(status: String, sejak: Long): Int

    // Anggota baru: anggota resmi yang diterima sejak waktu tertentu, misal awal bulan ini
    @Query("SELECT COUNT(*) FROM anggota WHERE status IN ('AKTIF', 'PASIF', 'KELUAR') AND tanggalVerifikasi >= :sejak")
    suspend fun hitungAnggotaBaruSejak(sejak: Long): Int

    // Dipakai untuk penomoran surat permohonan otomatis
    @Query("SELECT COUNT(*) FROM anggota WHERE createdAt >= :sejak")
    suspend fun hitungPengajuanSejak(sejak: Long): Int
}
