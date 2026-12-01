package com.example.fera_lite.sikuda.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.fera_lite.sikuda.data.entity.PenggunaEntity

// [MATERI P13 - ROOM] DAO tabel pengguna (login, registrasi, pengaturan akun)
@Dao
interface PenggunaDao {
    @Insert
    suspend fun insert(pengguna: PenggunaEntity): Long

    @Update
    suspend fun update(pengguna: PenggunaEntity)

    @Query("SELECT * FROM pengguna WHERE username = :username AND password = :password LIMIT 1")
    suspend fun login(username: String, password: String): PenggunaEntity?

    @Query("SELECT * FROM pengguna WHERE username = :username LIMIT 1")
    suspend fun cariUsername(username: String): PenggunaEntity?

    @Query("SELECT * FROM pengguna WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): PenggunaEntity?

    @Query("SELECT COUNT(*) FROM pengguna")
    suspend fun jumlah(): Int
}
