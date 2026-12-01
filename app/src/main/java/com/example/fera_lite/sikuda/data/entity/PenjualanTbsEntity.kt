package com.example.fera_lite.sikuda.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// [MATERI P13 - ROOM] Entity tabel "penjualan_tbs"
// Riwayat penjualan TBS anggota di unit RAM. Data ini dipakai Admin Keanggotaan
// pada menu Tracking Aktivitas untuk menilai keaktifan anggota.
@Entity(tableName = "penjualan_tbs")
data class PenjualanTbsEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val anggotaId: Int,
    val beratKg: Double,
    val tanggal: Long          // waktu transaksi (millis)
)
