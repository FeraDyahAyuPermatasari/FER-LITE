package com.example.fera_lite.sikuda.util

import android.widget.ImageView
import com.bumptech.glide.Glide
import com.example.fera_lite.R
import java.net.URLEncoder

// [MATERI P10 - GLIDE] Foto profil dimuat dari URL dengan Glide.
// Gambar avatar dibuat otomatis dari nama pengguna (warna hijau SIKUDA),
// sehingga foto ikut berubah ketika nama akun diganti di Pengaturan.
object Avatar {

    fun url(nama: String): String {
        val namaUrl = URLEncoder.encode(nama.ifBlank { "Admin" }, "UTF-8")
        return "https://ui-avatars.com/api/?name=$namaUrl&background=1E6438&color=ffffff&bold=true&size=256"
    }

    fun tampilkan(view: ImageView, nama: String) {
        Glide.with(view.context)
            .load(url(nama))
            .circleCrop()                              // foto dibuat bulat
            .placeholder(R.drawable.bg_logo_bulat)     // tampil saat gambar sedang dimuat
            .error(R.drawable.logo_sikuda)             // tampil jika tidak ada internet
            .into(view)
    }
}
