package com.example.fera_lite.sikuda.anggota.tracking

import com.example.fera_lite.sikuda.data.entity.AnggotaEntity

// [MATERI P11 - DATA CLASS] Model satu baris evaluasi keaktifan anggota
data class TrackingModel(
    val anggota: AnggotaEntity,
    val totalKg: Double,
    val jumlahTransaksi: Int,
    val transaksiTerakhir: Long?,
    val evaluasi: String
)
