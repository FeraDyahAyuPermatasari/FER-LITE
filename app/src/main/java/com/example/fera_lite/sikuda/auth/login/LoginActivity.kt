package com.example.fera_lite.sikuda.auth.login

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityLoginBinding
import com.example.fera_lite.sikuda.anggota.BaseActivity
import com.example.fera_lite.sikuda.auth.register.EmailGmailActivity
import com.example.fera_lite.sikuda.data.AppDatabase
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

// Halaman Login (AuthActivity pada materi)
// Fokus: role Admin Keanggotaan. Akun dicek ke tabel "pengguna" di Room.
class LoginActivity : AppCompatActivity() {

    // [MATERI P3 - VIEWBINDING] akses komponen layout tanpa findViewById
    private lateinit var binding: ActivityLoginBinding
    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // [MATERI P13 - ROOM] Inisialisasi database
        db = AppDatabase.getInstance(this)

        // [MATERI P6 - SHAREDPREFERENCES] Langkah 1:
        // Kode ini harus selalu dipanggil saat butuh akses "user_pref"
        val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)

        // [MATERI P6 - SPLASH SCREEN] Langkah 4:
        // Pengecekan isLogin sudah dipindahkan ke SplashScreenActivity.

        // [MATERI P5 - TOOLBAR] Toolbar + tombol back
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = getString(R.string.judul_login)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        // Ketuk akun percobaan untuk mengisi username & password otomatis
        binding.chipAnggota.setOnClickListener {
            binding.inputUsername.setText("admin")
            binding.inputPassword.setText("123")
        }

        // [QUIZ P8 - SOAL 1] Tombol Register With Gmail.
        binding.btnRegisterGmail.setOnClickListener {
            startActivity(Intent(this, EmailGmailActivity::class.java))
        }

        binding.btnLogin.setOnClickListener {
            // (A) Ambil input dari EditText
            val username = binding.inputUsername.text.toString().trim()
            val password = binding.inputPassword.text.toString()

            // (B) Cek input kosong
            if (username.isEmpty() || password.isEmpty()) {
                Snackbar.make(binding.root, getString(R.string.login_kosong), Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // (C) [MATERI P13 - ROOM] Cek akun ke database memakai coroutine
            lifecycleScope.launch {
                val pengguna = db.penggunaDao().cariUsername(username)

                when {
                    // (E1) Username belum terdaftar
                    pengguna == null -> {
                        binding.inputPassword.text.clear()
                        tampilkanDialogGagal("Username \"$username\" tidak terdaftar. Periksa kembali username Anda atau daftar akun baru melalui Register With Gmail.")
                    }
                    // (E2) Username ada tetapi password salah
                    pengguna.password != password.trim() -> {
                        binding.inputPassword.text.clear()
                        tampilkanDialogGagal("Password untuk username \"${pengguna.username}\" salah. Silakan coba lagi.")
                    }
                    else -> {
                        // [MATERI P6 - SHAREDPREFERENCES] Langkah 2:
                        // Set isLogin menjadi true dan simpan data akun jika autentikasi berhasil
                        val editor = sharedPref.edit()
                        editor.putBoolean("isLogin", true)
                        editor.putInt("penggunaId", pengguna.id)
                        editor.putString("username", pengguna.username)
                        editor.putString("nama", pengguna.nama)
                        editor.putString("role", pengguna.role)
                        editor.apply()

                        // (D) Pindah ke halaman utama Admin Keanggotaan (BaseActivity + bottom navigation)
                        // CLEAR_TASK: Beranda Guest & Login dihapus dari tumpukan halaman
                        val intent = Intent(this@LoginActivity, BaseActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }
                }
            }
        }
    }

    // [MATERI P4 - ALERTDIALOG] Jika username/password salah -> AlertDialog "Silahkan coba lagi"
    private fun tampilkanDialogGagal(pesan: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.login_gagal_judul))
            .setMessage(pesan)
            .setPositiveButton(getString(R.string.tutup)) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    // Tombol back di Toolbar -> kembali ke Beranda (Guest)
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }
}
