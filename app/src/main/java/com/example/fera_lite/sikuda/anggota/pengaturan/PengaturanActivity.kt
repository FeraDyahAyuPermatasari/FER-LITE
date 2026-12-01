package com.example.fera_lite.sikuda.anggota.pengaturan

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityPengaturanBinding
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.PenggunaEntity
import com.example.fera_lite.sikuda.util.Format
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

// Pengaturan Akun Admin Keanggotaan (SKPL UC14)
// S.1 Ubah profil: nama & username (username tidak boleh sama dengan akun lain)
// S.2 Ubah password: cek password lama, password baru, dan konfirmasi
class PengaturanActivity : AppCompatActivity() {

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

        // [MATERI P6 - SHAREDPREFERENCES] id akun yang sedang login
        val sharedPref = getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val idPengguna = sharedPref.getInt("penggunaId", -1)

        lifecycleScope.launch {
            val data = db.penggunaDao().getById(idPengguna)
            if (data == null) {
                Snackbar.make(binding.root, "Akun tidak ditemukan, silakan login ulang", Snackbar.LENGTH_LONG).show()
                return@launch
            }
            pengguna = data
            tampilkanAkun(data)
            if (savedInstanceState == null) {
                binding.inputNama.setText(data.nama)
                binding.inputUsername.setText(data.username)
            }
        }

        binding.btnSimpanProfil.setOnClickListener { simpanProfil() }
        binding.btnSimpanPassword.setOnClickListener { simpanPassword() }
    }

    private fun tampilkanAkun(data: PenggunaEntity) {
        binding.txtInisial.text = Format.inisial(data.nama)
        binding.txtNamaAkun.text = data.nama
        binding.txtInfoAkun.text = "${data.username} · ${data.role}"
    }

    private fun simpanProfil() {
        val data = pengguna ?: return
        val nama = binding.inputNama.text?.toString().orEmpty().trim()
        val username = binding.inputUsername.text?.toString().orEmpty().trim()

        // [MATERI P10 - TEXTINPUTLAYOUT] validasi
        binding.layoutNama.error = if (nama.isEmpty()) "Nama wajib diisi" else null
        binding.layoutUsername.error = when {
            username.isEmpty() -> "Username wajib diisi"
            username.any { it.isWhitespace() } -> "Username tidak boleh mengandung spasi"
            else -> null
        }
        if (binding.layoutNama.error != null || binding.layoutUsername.error != null) return

        // [MATERI P13 - ROOM]
        lifecycleScope.launch {
            val pemilik = db.penggunaDao().cariUsername(username)
            if (pemilik != null && pemilik.id != data.id) {
                binding.layoutUsername.error = "Username sudah dipakai akun lain"
                return@launch
            }
            val baru = data.copy(nama = nama, username = username)
            db.penggunaDao().update(baru)
            pengguna = baru
            tampilkanAkun(baru)

            // [MATERI P6 - SHAREDPREFERENCES] perbarui data sesi agar sapaan di Beranda ikut berubah
            getSharedPreferences("user_pref", Context.MODE_PRIVATE).edit()
                .putString("nama", nama)
                .putString("username", username)
                .apply()
            Snackbar.make(binding.root, "Profil berhasil diperbarui.", Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun simpanPassword() {
        val data = pengguna ?: return
        val lama = binding.inputPasswordLama.text?.toString().orEmpty()
        val baru = binding.inputPasswordBaru.text?.toString().orEmpty()
        val konfirmasi = binding.inputKonfirmasi.text?.toString().orEmpty()

        binding.layoutPasswordLama.error = if (lama != data.password) "Password lama tidak sesuai" else null
        binding.layoutPasswordBaru.error = if (baru.length < 6) "Password baru minimal 6 karakter" else null
        binding.layoutKonfirmasi.error = if (konfirmasi != baru) "Konfirmasi password tidak sama" else null
        if (binding.layoutPasswordLama.error != null || binding.layoutPasswordBaru.error != null ||
            binding.layoutKonfirmasi.error != null
        ) return

        lifecycleScope.launch {
            val diperbarui = data.copy(password = baru)
            db.penggunaDao().update(diperbarui)
            pengguna = diperbarui
            binding.inputPasswordLama.setText("")
            binding.inputPasswordBaru.setText("")
            binding.inputKonfirmasi.setText("")
            Snackbar.make(binding.root, "Password berhasil diubah. Gunakan password baru saat login berikutnya.", Snackbar.LENGTH_LONG).show()
        }
    }
}
