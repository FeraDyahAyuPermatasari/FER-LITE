package com.example.fera_lite.sikuda.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// [MATERI P13 - ROOM] Entity tabel "aktivitas"
// Catatan kegiatan admin (pendaftaran, verifikasi, update data, simpanan)
// yang ditampilkan sebagai "Aktivitas terbaru" di Beranda.
@Entity(tableName = "aktivitas")
data class AktivitasEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val jenis: String,
    val judul: String,
    val keterangan: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val JENIS_PENDAFTARAN = "PENDAFTARAN"
        const val JENIS_VERIFIKASI = "VERIFIKASI"
        const val JENIS_UPDATE = "UPDATE"
        const val JENIS_SIMPANAN = "SIMPANAN"
    }
}
