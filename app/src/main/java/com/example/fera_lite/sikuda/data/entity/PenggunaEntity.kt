package com.example.fera_lite.sikuda.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// [MATERI P13 - ROOM] Entity tabel "pengguna"
// Menyimpan akun Admin Keanggotaan yang dipakai untuk login (akun bawaan & hasil registrasi).
// Username dibuat unik agar tidak ada dua akun dengan username yang sama.
@Entity(tableName = "pengguna", indices = [Index(value = ["username"], unique = true)])
data class PenggunaEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nama: String,
    val email: String,
    val username: String,
    val password: String,
    val role: String = "Admin Anggota"
)
