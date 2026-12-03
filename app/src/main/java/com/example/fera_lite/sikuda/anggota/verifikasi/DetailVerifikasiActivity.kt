package com.example.fera_lite.sikuda.anggota.verifikasi

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityDetailVerifikasiBinding
import com.example.fera_lite.sikuda.anggota.pendaftaran.FormPendaftaranActivity
import com.example.fera_lite.sikuda.data.AksiAnggota
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.util.Format
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

// A5 · Detail Verifikasi
// Admin memeriksa data calon anggota beserta 3 dokumen persyaratan,
// lalu memutuskan Terima (otomatis simpanan pokok Rp100.000) atau Tolak (wajib isi alasan).
class DetailVerifikasiActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "anggotaId"
    }

    // [MATERI P3 - VIEWBINDING] akses komponen layout tanpa findViewById
    private lateinit var binding: ActivityDetailVerifikasiBinding
    private lateinit var db: AppDatabase
    private var anggota: AnggotaEntity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailVerifikasiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // [MATERI P5 - TOOLBAR]
        setSupportActionBar(binding.header.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.header.txtSubjudul.text = "Verifikasi Anggota"
        binding.header.imgFoto.setImageResource(R.drawable.foto_sawit_jalan_setapak)
        binding.header.btnKembali.setOnClickListener { finish() }

        // Tombol edit di header -> ubah data pengajuan
        binding.header.imgAksi.setImageResource(R.drawable.ic_edit)
        binding.header.btnAksi.setOnClickListener {
            val data = anggota ?: return@setOnClickListener
            val intent = Intent(this, FormPendaftaranActivity::class.java)
            intent.putExtra(FormPendaftaranActivity.EXTRA_ID, data.id)
            startActivity(intent)
        }

        db = AppDatabase.getInstance(this)

        binding.btnTerima.setOnClickListener { konfirmasiTerima() }
        binding.btnTolak.setOnClickListener {
            val data = anggota ?: return@setOnClickListener
            DialogTolak.tampilkan(this, data.nama) { alasan ->
                lifecycleScope.launch {
                    AksiAnggota.tolak(db, data, alasan)
                    Toast.makeText(this@DetailVerifikasiActivity, "Anggota ditolak!", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }

    // [MATERI P13] dimuat di onResume agar data terbaru tampil setelah kembali dari form edit
    override fun onResume() {
        super.onResume()
        muatData()
    }

    private fun muatData() {
        // [MATERI P4 - INTENT EXTRA] id pengajuan dikirim dari halaman sebelumnya
        val id = intent.getIntExtra(EXTRA_ID, -1)
        lifecycleScope.launch {
            val data = db.anggotaDao().getById(id)
            if (data == null) {
                Toast.makeText(this@DetailVerifikasiActivity, "Pengajuan tidak ditemukan", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            anggota = data
            tampilkan(data)
        }
    }

    private fun tampilkan(a: AnggotaEntity) {
        val menunggu = a.status == AnggotaEntity.STATUS_MENUNGGU
        binding.header.txtJudul.text = "Pengajuan #%03d".format(a.id)
        binding.header.btnAksi.visibility = if (menunggu) View.VISIBLE else View.GONE

        binding.txtInisial.text = Format.inisial(a.nama)
        binding.txtNama.text = a.nama
        binding.txtPeran.text = when (a.status) {
            AnggotaEntity.STATUS_MENUNGGU -> "Calon anggota baru"
            AnggotaEntity.STATUS_DITOLAK -> "Pengajuan ditolak"
            else -> "Anggota KUD Lubuk Karya"
        }
        Format.pasangBadge(binding.txtStatus, a.status)

        binding.txtNik.text = Format.nik(a.nik)
        binding.txtTelepon.text = a.telepon
        binding.txtNoSurat.text = a.noSurat
        binding.txtAlamat.text = a.alamat
        binding.txtTanggalDaftar.text = Format.tanggalPendek(a.tanggalDaftar)
        if (!menunggu && a.tanggalVerifikasi > 0) {
            binding.barisTanggalVerifikasi.visibility = View.VISIBLE
            binding.txtTanggalVerifikasi.text = Format.tanggalPendek(a.tanggalVerifikasi)
        } else {
            binding.barisTanggalVerifikasi.visibility = View.GONE
        }

        if (a.status == AnggotaEntity.STATUS_DITOLAK && a.alasanTolak.isNotEmpty()) {
            binding.txtAlasan.visibility = View.VISIBLE
            binding.txtAlasan.text = "Alasan penolakan: ${a.alasanTolak}"
        } else {
            binding.txtAlasan.visibility = View.GONE
        }

        pasangBerkas(binding.wadahIkonKtp, binding.imgIkonKtp, binding.txtBerkasKtp, binding.btnLihatKtp, a.ktpUri)
        pasangBerkas(binding.wadahIkonKk, binding.imgIkonKk, binding.txtBerkasKk, binding.btnLihatKk, a.kkUri)
        pasangBerkas(binding.wadahIkonSurat, binding.imgIkonSurat, binding.txtBerkasSurat, binding.btnLihatSurat, a.suratUri)

        // Tombol Terima / Tolak hanya untuk pengajuan yang masih menunggu
        binding.barTombol.visibility = if (menunggu) View.VISIBLE else View.GONE
    }

    private fun pasangBerkas(wadah: FrameLayout, ikon: ImageView, nama: TextView, tombol: TextView, uri: String) {
        if (uri.isNotEmpty()) {
            wadah.setBackgroundResource(R.drawable.bg_ikon_hijau)
            ikon.setColorFilter(ContextCompat.getColor(this, R.color.hijau_sawit))
            nama.text = namaBerkas(uri)
            tombol.visibility = View.VISIBLE
            tombol.setOnClickListener { bukaBerkas(uri) }
        } else {
            wadah.setBackgroundResource(R.drawable.bg_ikon_merah)
            ikon.setColorFilter(ContextCompat.getColor(this, R.color.bahaya))
            nama.text = "Belum dilampirkan"
            tombol.visibility = View.GONE
        }
    }

    // [FITUR STORAGE ACCESS FRAMEWORK] membuka berkas yang dipilih saat pendaftaran
    // Referensi: https://developer.android.com/training/data-storage/shared/documents-files
    private fun bukaBerkas(uriTeks: String) {
        try {
            val uri = Uri.parse(uriTeks)
            val intentBuka = Intent(Intent.ACTION_VIEW)
            intentBuka.setDataAndType(uri, contentResolver.getType(uri) ?: "*/*")
            intentBuka.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(intentBuka)
        } catch (e: ActivityNotFoundException) {
            Snackbar.make(binding.root, "Tidak ada aplikasi untuk membuka berkas ini", Snackbar.LENGTH_LONG).show()
        } catch (e: SecurityException) {
            Snackbar.make(binding.root, "Izin berkas sudah tidak berlaku, unggah ulang berkas", Snackbar.LENGTH_LONG).show()
        }
    }

    private fun namaBerkas(uriTeks: String): String {
        return try {
            contentResolver.query(Uri.parse(uriTeks), arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "Berkas terlampir"
        } catch (e: Exception) {
            "Berkas terlampir"
        }
    }

    // [MATERI P4 - ALERTDIALOG] konfirmasi sebelum menerima anggota
    private fun konfirmasiTerima() {
        val data = anggota ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle("Terima pengajuan?")
            .setMessage("${data.nama} akan menjadi anggota aktif dan otomatis tercatat simpanan pokok Rp100.000.")
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .setPositiveButton("Terima") { dialog, _ ->
                dialog.dismiss()
                lifecycleScope.launch {
                    AksiAnggota.terima(db, data)
                    Toast.makeText(this@DetailVerifikasiActivity, "Anggota berhasil diterima!", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .show()
    }
}
