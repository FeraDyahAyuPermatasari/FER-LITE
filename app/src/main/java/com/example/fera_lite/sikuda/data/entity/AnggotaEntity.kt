package com.example.fera_lite.sikuda.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// [MATERI P13 - ROOM] Entity tabel "anggota"
// Satu tabel untuk calon anggota dan anggota. Posisinya dibedakan lewat kolom status:
// MENUNGGU (menunggu verifikasi) -> AKTIF / DITOLAK, lalu AKTIF <-> PASIF -> KELUAR.
@Entity(tableName = "anggota", indices = [Index(value = ["nik"], unique = true)])
data class AnggotaEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nik: String,
    val nama: String,
    val alamat: String,
    val telepon: String,
    val tanggalDaftar: String,          // format dd/MM/yyyy dari DatePicker
    val noSurat: String,                // nomor surat permohonan (dibuat otomatis)
    val status: String = STATUS_MENUNGGU,
    val alasanTolak: String = "",
    val tanggalVerifikasi: Long = 0L,   // waktu diterima / ditolak
    val ktpUri: String = "",
    val kkUri: String = "",
    val suratUri: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val STATUS_MENUNGGU = "MENUNGGU"
        const val STATUS_AKTIF = "AKTIF"
        const val STATUS_PASIF = "PASIF"
        const val STATUS_KELUAR = "KELUAR"
        const val STATUS_DITOLAK = "DITOLAK"
    }
}
