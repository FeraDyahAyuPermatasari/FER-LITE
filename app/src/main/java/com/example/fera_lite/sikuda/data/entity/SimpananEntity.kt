package com.example.fera_lite.sikuda.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// [MATERI P13 - ROOM] Entity tabel "simpanan"
// Setiap baris adalah satu transaksi simpanan milik anggota:
// POKOK dan WAJIB menambah saldo, PENGAMBILAN mengurangi saldo.
@Entity(tableName = "simpanan")
data class SimpananEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val anggotaId: Int,
    val jenis: String,
    val jumlah: Long,
    val tanggal: String,        // format dd/MM/yyyy
    val keterangan: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val JENIS_POKOK = "POKOK"
        const val JENIS_WAJIB = "WAJIB"
        const val JENIS_PENGAMBILAN = "PENGAMBILAN"
    }
}
