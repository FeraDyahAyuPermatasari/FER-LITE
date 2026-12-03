package com.example.fera_lite.sikuda.anggota.pendaftaran

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityFormPendaftaranBinding
import com.example.fera_lite.sikuda.data.AksiAnggota
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AktivitasEntity
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.util.Format
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.util.Calendar

// A3 · Form Pendaftaran Anggota
// Satu form untuk tiga keperluan:
// 1. Input calon anggota baru  -> status MENUNGGU, masuk ke antrian Verifikasi
// 2. Edit pengajuan (EXTRA_ID)  -> memperbaiki data pengajuan yang masih menunggu
// 3. Input anggota lama (EXTRA_ANGGOTA_LAMA) -> data dari buku manual, langsung AKTIF
class FormPendaftaranActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "anggotaId"
        const val EXTRA_ANGGOTA_LAMA = "anggotaLama"
        private const val BATAS_UKURAN = 5L * 1024 * 1024 // 5 MB per berkas (sesuai SKPL)
    }

    // [MATERI P3 - VIEWBINDING] akses komponen layout tanpa findViewById
    private lateinit var binding: ActivityFormPendaftaranBinding
    private lateinit var db: AppDatabase

    private var idEdit = -1
    private var modeAnggotaLama = false
    private var dataLama: AnggotaEntity? = null

    // URI 3 berkas persyaratan
    private var ktpUri = ""
    private var kkUri = ""
    private var suratUri = ""
    private var jenisBerkas = ""

    // ===== [FITUR OPENDOCUMENT] Memilih foto atau dokumen PDF dari HP =====
    // Referensi: https://developer.android.com/reference/androidx/activity/result/contract/ActivityResultContracts.OpenDocument
    private val pilihBerkas = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult

        // Batas ukuran 5 MB
        val ukuran = ukuranBerkas(uri)
        if (ukuran > BATAS_UKURAN) {
            Snackbar.make(binding.root, "Ukuran berkas melebihi 5 MB, pilih berkas lain", Snackbar.LENGTH_LONG).show()
            return@registerForActivityResult
        }

        try {
            // ===== [FITUR STORAGE ACCESS FRAMEWORK] izin baca permanen =====
            // Referensi: https://developer.android.com/training/data-storage/shared/documents-files
            // agar berkas tetap bisa dibuka nanti dari halaman Detail Verifikasi
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            when (jenisBerkas) {
                "ktp" -> ktpUri = uri.toString()
                "kk" -> kkUri = uri.toString()
                "surat" -> suratUri = uri.toString()
            }
            tandaiBerkas()
        } catch (e: SecurityException) {
            Snackbar.make(binding.root, "Gagal mengakses berkas: ${e.message}", Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFormPendaftaranBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // [MATERI P5 - TOOLBAR]
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.btnKembali.setOnClickListener { finish() }
        binding.btnBatal.setOnClickListener { finish() }

        // [MATERI P13 - ROOM] Inisialisasi DB
        db = AppDatabase.getInstance(this)

        // [MATERI P4 - INTENT EXTRA] mode form dikirim dari halaman sebelumnya
        idEdit = intent.getIntExtra(EXTRA_ID, -1)
        modeAnggotaLama = intent.getBooleanExtra(EXTRA_ANGGOTA_LAMA, false)
        aturTampilanMode()

        // ===== [FITUR DATE PICKER] Tap kolom tanggal untuk membuka kalender =====
        // Referensi: https://developer.android.com/develop/ui/views/components/pickers
        binding.inputTanggal.setOnClickListener { bukaKalender() }

        // Ketuk kartu berkas untuk memilih KTP, KK, dan Surat Pernyataan
        binding.berkasKtp.setOnClickListener { bukaDokumen("ktp") }
        binding.berkasKk.setOnClickListener { bukaDokumen("kk") }
        binding.berkasSurat.setOnClickListener { bukaDokumen("surat") }

        // Saat layar diputar, isian EditText dipulihkan otomatis; berkas dipulihkan dari Bundle
        if (savedInstanceState != null) {
            ktpUri = savedInstanceState.getString("ktpUri", "")
            kkUri = savedInstanceState.getString("kkUri", "")
            suratUri = savedInstanceState.getString("suratUri", "")
            tandaiBerkas()
        }
        muatDataAwal(isiForm = savedInstanceState == null)

        binding.btnSimpan.setOnClickListener { simpan() }
    }

    private fun aturTampilanMode() {
        when {
            idEdit != -1 -> {
                binding.txtJudulForm.text = "Edit Pengajuan"
                binding.txtSubjudulForm.text = "Perbarui data & berkas calon anggota"
                binding.btnSimpan.text = "Simpan Perubahan"
            }
            modeAnggotaLama -> {
                binding.txtJudulForm.text = "Tambah Anggota Lama"
                binding.txtSubjudulForm.text = "Pindahkan data dari buku anggota manual"
                binding.layoutTanggal.hint = "Tanggal bergabung"
                binding.txtInfoBerkas.text = "Berkas opsional untuk anggota lama · JPG, PNG, PDF maks. 5 MB"
                binding.btnSimpan.text = "Simpan Anggota"
            }
        }
    }

    private fun muatDataAwal(isiForm: Boolean) {
        lifecycleScope.launch {
            if (idEdit != -1) {
                val anggota = db.anggotaDao().getById(idEdit)
                if (anggota == null) {
                    Toast.makeText(this@FormPendaftaranActivity, "Data tidak ditemukan", Toast.LENGTH_SHORT).show()
                    finish()
                    return@launch
                }
                dataLama = anggota
                if (!isiForm) return@launch
                binding.inputNik.setText(anggota.nik)
                binding.inputNama.setText(anggota.nama)
                binding.inputAlamat.setText(anggota.alamat)
                binding.inputTelepon.setText(anggota.telepon)
                binding.inputTanggal.setText(anggota.tanggalDaftar)
                binding.inputNoSurat.setText(anggota.noSurat)
                ktpUri = anggota.ktpUri
                kkUri = anggota.kkUri
                suratUri = anggota.suratUri
                tandaiBerkas()
            } else if (isiForm) {
                // Nomor surat dan tanggal hari ini terisi otomatis
                binding.inputNoSurat.setText(AksiAnggota.nomorSuratBaru(db))
                binding.inputTanggal.setText(Format.tanggal(System.currentTimeMillis()))
            }
        }
    }

    private fun bukaKalender() {
        val c = Calendar.getInstance()
        // Jika kolom sudah terisi, kalender dibuka pada tanggal tersebut
        Format.keMillis(binding.inputTanggal.text?.toString().orEmpty())?.let { c.timeInMillis = it }
        val dialog = DatePickerDialog(this, { _, tahun, bulan, hari ->
            binding.inputTanggal.setText("%02d/%02d/%04d".format(hari, bulan + 1, tahun))
            binding.layoutTanggal.error = null
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
        dialog.datePicker.maxDate = System.currentTimeMillis() // tidak boleh tanggal setelah hari ini
        dialog.show()
    }

    private fun bukaDokumen(jenis: String) {
        jenisBerkas = jenis
        pilihBerkas.launch(arrayOf("application/pdf", "image/*"))
    }

    private fun simpan() {
        val nik = binding.inputNik.text?.toString().orEmpty().trim()
        val nama = binding.inputNama.text?.toString().orEmpty().trim()
        val alamat = binding.inputAlamat.text?.toString().orEmpty().trim()
        val telepon = binding.inputTelepon.text?.toString().orEmpty().trim()
        val tanggal = binding.inputTanggal.text?.toString().orEmpty().trim()
        val noSurat = binding.inputNoSurat.text?.toString().orEmpty().trim()

        // [MATERI P10 - TEXTINPUTLAYOUT] pesan error tampil langsung di bawah kolom
        binding.layoutNik.error = if (!nik.matches(Regex("[0-9]{16}"))) "NIK harus 16 angka" else null
        binding.layoutNama.error = if (nama.isBlank()) "Nama lengkap wajib diisi" else null
        binding.layoutAlamat.error = if (alamat.isBlank()) "Alamat wajib diisi" else null
        binding.layoutTelepon.error = if (telepon.length < 10) "No. telepon tidak valid" else null
        binding.layoutTanggal.error = if (tanggal.isBlank()) "Pilih tanggal" else null

        val adaError = listOf(
            binding.layoutNik, binding.layoutNama, binding.layoutAlamat,
            binding.layoutTelepon, binding.layoutTanggal
        ).any { it.error != null }
        if (adaError) return

        if (!modeAnggotaLama && (ktpUri.isBlank() || kkUri.isBlank() || suratUri.isBlank())) {
            Snackbar.make(binding.root, "Lengkapi berkas KTP, KK, dan Surat Pernyataan", Snackbar.LENGTH_LONG).show()
            return
        }

        binding.btnSimpan.isEnabled = false
        // [MATERI P13 - ROOM] Penggunaan Coroutine dalam menyimpan data
        lifecycleScope.launch {
            val pemilikNik = db.anggotaDao().cariNik(nik)
            if (pemilikNik != null && pemilikNik.id != idEdit) {
                binding.layoutNik.error = "NIK sudah terdaftar atas nama ${pemilikNik.nama}"
                binding.btnSimpan.isEnabled = true
                return@launch
            }

            val lama = dataLama
            if (lama != null) {
                // Edit pengajuan
                db.anggotaDao().update(
                    lama.copy(
                        nik = nik, nama = nama, alamat = alamat, telepon = telepon,
                        tanggalDaftar = tanggal, ktpUri = ktpUri, kkUri = kkUri, suratUri = suratUri
                    )
                )
                AksiAnggota.catatAktivitas(db, AktivitasEntity.JENIS_UPDATE, "Pengajuan $nama diperbarui", "Data pendaftaran diubah")
                Toast.makeText(this@FormPendaftaranActivity, "Data pendaftaran berhasil diperbarui.", Toast.LENGTH_SHORT).show()
            } else if (modeAnggotaLama) {
                // Anggota lama langsung berstatus AKTIF sejak tanggal bergabung
                val bergabung = Format.keMillis(tanggal) ?: System.currentTimeMillis()
                db.anggotaDao().insert(
                    AnggotaEntity(
                        nik = nik, nama = nama, alamat = alamat, telepon = telepon,
                        tanggalDaftar = tanggal, noSurat = noSurat,
                        status = AnggotaEntity.STATUS_AKTIF, tanggalVerifikasi = bergabung,
                        ktpUri = ktpUri, kkUri = kkUri, suratUri = suratUri
                    )
                )
                AksiAnggota.catatAktivitas(db, AktivitasEntity.JENIS_UPDATE, "Anggota lama $nama ditambahkan", "Data dipindahkan dari buku manual")
                Toast.makeText(this@FormPendaftaranActivity, "Anggota lama berhasil ditambahkan.", Toast.LENGTH_SHORT).show()
            } else {
                // Calon anggota baru -> status "Menunggu Verifikasi"
                db.anggotaDao().insert(
                    AnggotaEntity(
                        nik = nik, nama = nama, alamat = alamat, telepon = telepon,
                        tanggalDaftar = tanggal, noSurat = noSurat,
                        ktpUri = ktpUri, kkUri = kkUri, suratUri = suratUri
                    )
                )
                AksiAnggota.catatAktivitas(db, AktivitasEntity.JENIS_PENDAFTARAN, "Pendaftaran $nama", "Menunggu verifikasi berkas")
                Toast.makeText(this@FormPendaftaranActivity, "Pendaftaran tersimpan. Lanjutkan di menu Verifikasi.", Toast.LENGTH_LONG).show()
            }
            finish()
        }
    }

    // Ukuran berkas (byte) dari kolom OpenableColumns.SIZE
    private fun ukuranBerkas(uri: Uri): Long {
        return try {
            contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else 0L
            } ?: 0L
        } catch (e: Exception) {
            0L
        }
    }

    // Nama berkas dari kolom OpenableColumns.DISPLAY_NAME
    private fun namaBerkas(uriTeks: String): String {
        return try {
            val uri = Uri.parse(uriTeks)
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "Terunggah"
        } catch (e: Exception) {
            "Terunggah"
        }
    }

    // Kartu berkas berubah hijau + ikon centang + nama berkas jika sudah dipilih
    private fun tandaiBerkas() {
        tandai(binding.berkasKtp, binding.wadahIkonKtp, binding.imgKtp, binding.txtStatusKtp, ktpUri)
        tandai(binding.berkasKk, binding.wadahIkonKk, binding.imgKk, binding.txtStatusKk, kkUri)
        tandai(binding.berkasSurat, binding.wadahIkonSurat, binding.imgSurat, binding.txtStatusSurat, suratUri)
    }

    private fun tandai(kartu: LinearLayout, wadah: FrameLayout, ikon: ImageView, status: TextView, uri: String) {
        if (uri.isNotEmpty()) {
            kartu.setBackgroundResource(R.drawable.bg_berkas_ok)
            wadah.setBackgroundResource(R.drawable.bg_avatar_hijau)
            ikon.setImageResource(R.drawable.ic_check)
            ikon.setColorFilter(ContextCompat.getColor(this, R.color.hijau_sawit))
            status.text = namaBerkas(uri)
        } else {
            kartu.setBackgroundResource(R.drawable.bg_unggah)
            wadah.setBackgroundResource(R.drawable.bg_segmen_aktif)
            ikon.setImageResource(R.drawable.ic_upload)
            ikon.setColorFilter(ContextCompat.getColor(this, R.color.teks_muted))
            status.text = "Unggah"
        }
        status.visibility = View.VISIBLE
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("ktpUri", ktpUri)
        outState.putString("kkUri", kkUri)
        outState.putString("suratUri", suratUri)
        super.onSaveInstanceState(outState)
    }
}
