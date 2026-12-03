package com.example.fera_lite.sikuda.anggota.pengaturan

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityPengaturanBinding
import com.example.fera_lite.sikuda.auth.onboarding.OnboardingActivity
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.PenggunaEntity
import com.example.fera_lite.sikuda.guest.beranda.MainActivity
import com.example.fera_lite.sikuda.util.Avatar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

// Pengaturan Akun Admin Keanggotaan (SKPL UC14)
// Nama, username dan password disimpan dengan SATU tombol "Simpan Perubahan".
// Bagian password boleh dikosongkan jika tidak ingin diganti.
class PengaturanActivity : AppCompatActivity() {

    // [MATERI P3 - VIEWBINDING]
    private lateinit var binding: ActivityPengaturanBinding
    private lateinit var db: AppDatabase
    private var pengguna: PenggunaEntity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPengaturanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // [MATERI P5 - TOOLBAR]
        setSupportActionBar(binding.header.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.header.txtSubjudul.text = "Akun Admin Anggota"
        binding.header.txtJudul.text = "Pengaturan"
        binding.header.imgFoto.setImageResource(R.drawable.foto_sawit_udara)
        binding.header.btnKembali.setOnClickListener { finish() }

        db = AppDatabase.getInstance(this)
        muatAkun(savedInstanceState == null)

        binding.btnSimpan.setOnClickListener { simpan() }

        // [MATERI P10 - LISTVIEW] Panduan penggunaan ditampilkan dengan ListView
        binding.menuBantuan.setOnClickListener {
            startActivity(Intent(this, BantuanActivity::class.java))
        }
        // [MATERI P11 - ONBOARDING] buka lagi halaman pengenalan aplikasi
        binding.menuPengenalan.setOnClickListener {
            val intent = Intent(this, OnboardingActivity::class.java)
            intent.putExtra(OnboardingActivity.EXTRA_DARI_PENGATURAN, true)
            startActivity(intent)
        }
        binding.menuLogout.setOnClickListener { konfirmasiLogout() }
    }

    private fun muatAkun(isiForm: Boolean) {
        // [MATERI P6 - SHAREDPREFERENCES] akun yang sedang login
        val sharedPref = getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val idPengguna = sharedPref.getInt("penggunaId", -1)
        val usernameSesi = sharedPref.getString("username", "") ?: ""

        lifecycleScope.launch {
            // Cari berdasarkan id sesi; jika tidak ada (sesi versi lama) cari dari username
            val data = db.penggunaDao().getById(idPengguna)
                ?: db.penggunaDao().cariUsername(usernameSesi)
            if (data == null) {
                MaterialAlertDialogBuilder(this@PengaturanActivity)
                    .setTitle("Sesi login tidak ditemukan")
                    .setMessage("Silakan keluar lalu login kembali agar pengaturan akun bisa diubah.")
                    .setPositiveButton("Keluar sekarang") { _, _ -> logout() }
                    .setNegativeButton("Nanti", null)
                    .show()
                return@launch
            }
            // Simpan id agar halaman lain memakai sesi yang benar
            sharedPref.edit().putInt("penggunaId", data.id).apply()
            pengguna = data
            tampilkanAkun(data)
            if (isiForm) {
                binding.inputNama.setText(data.nama)
                binding.inputUsername.setText(data.username)
                binding.inputEmail.setText(data.email)
            }
        }
    }

    private fun tampilkanAkun(data: PenggunaEntity) {
        binding.txtNamaAkun.text = data.nama
        binding.txtInfoAkun.text = "Username: ${data.username} · ${data.role}"
        Avatar.tampilkan(binding.imgAvatar, data.nama)
    }

    private fun simpan() {
        val data = pengguna ?: return
        val nama = binding.inputNama.text?.toString().orEmpty().trim()
        val username = binding.inputUsername.text?.toString().orEmpty().trim()
        val lama = binding.inputPasswordLama.text?.toString().orEmpty()
        val baru = binding.inputPasswordBaru.text?.toString().orEmpty()
        val konfirmasi = binding.inputKonfirmasi.text?.toString().orEmpty()
        val gantiPassword = lama.isNotEmpty() || baru.isNotEmpty() || konfirmasi.isNotEmpty()

        // [MATERI P10 - TEXTINPUTLAYOUT] validasi dengan pesan error di bawah kolom
        binding.layoutNama.error = if (nama.isEmpty()) "Nama wajib diisi" else null
        binding.layoutUsername.error = when {
            username.isEmpty() -> "Username wajib diisi"
            username.any { it.isWhitespace() } -> "Username tidak boleh mengandung spasi"
            else -> null
        }
        if (gantiPassword) {
            binding.layoutPasswordLama.error = if (lama != data.password) "Password lama tidak sesuai" else null
            binding.layoutPasswordBaru.error = if (baru.length < 6) "Password baru minimal 6 karakter" else null
            binding.layoutKonfirmasi.error = if (konfirmasi != baru) "Konfirmasi password tidak sama" else null
        } else {
            binding.layoutPasswordLama.error = null
            binding.layoutPasswordBaru.error = null
            binding.layoutKonfirmasi.error = null
        }
        val adaError = listOf(
            binding.layoutNama, binding.layoutUsername, binding.layoutPasswordLama,
            binding.layoutPasswordBaru, binding.layoutKonfirmasi
        ).any { it.error != null }
        if (adaError) return

        // [MATERI P13 - ROOM] update akun memakai coroutine
        lifecycleScope.launch {
            val pemilik = db.penggunaDao().cariUsername(username)
            if (pemilik != null && pemilik.id != data.id) {
                binding.layoutUsername.error = "Username sudah dipakai akun lain"
                return@launch
            }
            val diperbarui = data.copy(
                nama = nama,
                username = username,
                password = if (gantiPassword) baru else data.password
            )
            db.penggunaDao().update(diperbarui)
            pengguna = diperbarui
            tampilkanAkun(diperbarui)

            // [MATERI P6 - SHAREDPREFERENCES] perbarui data sesi agar sapaan di Beranda ikut berubah
            getSharedPreferences("user_pref", Context.MODE_PRIVATE).edit()
                .putString("nama", nama)
                .putString("username", username)
                .apply()

            binding.inputPasswordLama.setText("")
            binding.inputPasswordBaru.setText("")
            binding.inputKonfirmasi.setText("")

            // [MATERI P4 - ALERTDIALOG] informasi akun login yang baru
            val infoPassword = if (gantiPassword) "Password: (password baru yang Anda isi)" else "Password: tidak berubah"
            MaterialAlertDialogBuilder(this@PengaturanActivity)
                .setTitle("Perubahan tersimpan")
                .setMessage("Gunakan data berikut saat login berikutnya:\n\nUsername: $username\n$infoPassword")
                .setPositiveButton("Mengerti", null)
                .show()
        }
    }

    private fun konfirmasiLogout() {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.konfirmasi))
            .setMessage(getString(R.string.logout_pesan))
            .setPositiveButton(getString(R.string.ya_keluar)) { _, _ -> logout() }
            .setNegativeButton(getString(R.string.batal), null)
            .show()
    }

    // [MATERI P6 - SHAREDPREFERENCES] Langkah 3: hapus sesi saat logout
    private fun logout() {
        getSharedPreferences("user_pref", Context.MODE_PRIVATE).edit().clear().apply()
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
