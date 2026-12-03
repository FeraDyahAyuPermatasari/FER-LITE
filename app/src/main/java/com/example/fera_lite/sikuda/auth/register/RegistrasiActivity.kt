package com.example.fera_lite.sikuda.auth.register

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fera_lite.databinding.ActivityRegistrasiBinding
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.PenggunaEntity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

// [QUIZ P8 - SOAL 2] Input registrasi + validasi.
// Akun hasil registrasi disimpan ke tabel "pengguna" (Room) sebagai Admin Keanggotaan,
// sehingga bisa dipakai login dan diubah di menu Pengaturan.
class RegistrasiActivity : AppCompatActivity() {
    // [MATERI P3 - VIEWBINDING] akses komponen layout tanpa findViewById
    private lateinit var binding: ActivityRegistrasiBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegistrasiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Email dikirim lewat Intent pada soal 1 dan field tidak dapat diedit.
        binding.inputEmail.setText(intent.getStringExtra("email") ?: "")

        binding.btnLanjut.setOnClickListener {
            val nama = binding.inputNama.text.toString().trim()
            val email = binding.inputEmail.text.toString().trim()
            val username = binding.inputUsername.text.toString()
            val password = binding.inputPassword.text.toString()

            val pesan = when {
                nama.isEmpty() || email.isEmpty() || username.isEmpty() || password.isEmpty() ->
                    "Semua kolom wajib diisi."
                username.any { it.isWhitespace() } -> "Username tidak boleh mengandung spasi."
                password.length < 6 -> "Password minimal 6 karakter."
                else -> null
            }
            if (pesan != null) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Registrasi belum berhasil")
                    .setMessage(pesan)
                    .setPositiveButton("OK", null)
                    .show()
            } else {
                // [MATERI P13 - ROOM] Simpan akun ke database memakai coroutine
                val db = AppDatabase.getInstance(this)
                lifecycleScope.launch {
                    if (db.penggunaDao().cariUsername(username) != null) {
                        MaterialAlertDialogBuilder(this@RegistrasiActivity)
                            .setTitle("Registrasi belum berhasil")
                            .setMessage("Username \"$username\" sudah dipakai. Gunakan username lain.")
                            .setPositiveButton("OK", null)
                            .show()
                    } else {
                        db.penggunaDao().insert(
                            PenggunaEntity(nama = nama, email = email, username = username, password = password)
                        )
                        startActivity(Intent(this@RegistrasiActivity, RegistrasiBerhasilActivity::class.java))
                        finish()
                    }
                }
            }
        }
    }
}
