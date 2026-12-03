package com.example.fera_lite.sikuda.anggota.detail

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityEditAnggotaBinding
import com.example.fera_lite.sikuda.data.AksiAnggota
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AktivitasEntity
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.util.Format
import kotlinx.coroutines.launch

// Edit Data Anggota (SKPL UC06)
// Admin mengubah nama, alamat, no. telepon dan status keanggotaan (aktif / pasif / keluar).
class EditAnggotaActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "anggotaId"
    }

    // [MATERI P3 - VIEWBINDING] akses komponen layout tanpa findViewById
    private lateinit var binding: ActivityEditAnggotaBinding
    private lateinit var db: AppDatabase
    private var anggota: AnggotaEntity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditAnggotaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // [MATERI P5 - TOOLBAR]
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.btnKembali.setOnClickListener { finish() }
        binding.btnBatal.setOnClickListener { finish() }

        db = AppDatabase.getInstance(this)

        lifecycleScope.launch {
            val data = db.anggotaDao().getById(intent.getIntExtra(EXTRA_ID, -1))
            if (data == null) {
                finish()
                return@launch
            }
            anggota = data
            binding.txtSubjudul.text = data.nama
            if (savedInstanceState == null) {
                binding.inputNik.setText(Format.nik(data.nik))
                binding.inputNama.setText(data.nama)
                binding.inputAlamat.setText(data.alamat)
                binding.inputTelepon.setText(data.telepon)
                binding.chipGroupStatus.check(
                    when (data.status) {
                        AnggotaEntity.STATUS_PASIF -> R.id.chipPasif
                        AnggotaEntity.STATUS_KELUAR -> R.id.chipKeluar
                        else -> R.id.chipAktif
                    }
                )
            }
        }

        binding.btnSimpan.setOnClickListener { simpan() }
    }

    private fun simpan() {
        val data = anggota ?: return
        val nama = binding.inputNama.text?.toString().orEmpty().trim()
        val alamat = binding.inputAlamat.text?.toString().orEmpty().trim()
        val telepon = binding.inputTelepon.text?.toString().orEmpty().trim()

        // [MATERI P10 - TEXTINPUTLAYOUT] validasi dengan pesan error di bawah kolom
        binding.layoutNama.error = if (nama.isBlank()) "Nama lengkap wajib diisi" else null
        binding.layoutAlamat.error = if (alamat.isBlank()) "Alamat wajib diisi" else null
        binding.layoutTelepon.error = if (telepon.length < 10) "No. telepon tidak valid" else null
        if (binding.layoutNama.error != null || binding.layoutAlamat.error != null || binding.layoutTelepon.error != null) return

        val statusBaru = when (binding.chipGroupStatus.checkedChipId) {
            R.id.chipPasif -> AnggotaEntity.STATUS_PASIF
            R.id.chipKeluar -> AnggotaEntity.STATUS_KELUAR
            else -> AnggotaEntity.STATUS_AKTIF
        }

        // [MATERI P13 - ROOM] update data memakai coroutine
        lifecycleScope.launch {
            db.anggotaDao().update(
                data.copy(nama = nama, alamat = alamat, telepon = telepon, status = statusBaru)
            )
            val keterangan = if (statusBaru != data.status) {
                "Status ${Format.labelStatus(data.status)} → ${Format.labelStatus(statusBaru)}"
            } else {
                "Data pribadi diperbarui"
            }
            AksiAnggota.catatAktivitas(db, AktivitasEntity.JENIS_UPDATE, "Data $nama diperbarui", keterangan)
            Toast.makeText(this@EditAnggotaActivity, "Data anggota berhasil diperbarui.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
