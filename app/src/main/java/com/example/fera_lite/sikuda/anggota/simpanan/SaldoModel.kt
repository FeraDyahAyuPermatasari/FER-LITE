package com.example.fera_lite.sikuda.anggota.simpanan

import com.example.fera_lite.sikuda.data.entity.AnggotaEntity

// [MATERI P11 - DATA CLASS] Model satu baris saldo simpanan per anggota
data class SaldoModel(
    val anggota: AnggotaEntity,
    val pokok: Long,
    val wajib: Long,
    val pengambilan: Long
) {
    val saldo: Long get() = pokok + wajib - pengambilan
}
