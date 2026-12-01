package com.example.fera_lite.sikuda.anggota.laporan

import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityLaporanAnggotaBinding
import com.example.fera_lite.sikuda.anggota.data.AnggotaAdapter
import com.example.fera_lite.sikuda.anggota.detail.DetailAnggotaActivity
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.util.Format
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

// Laporan Data Anggota (pengganti "Cetak laporan" pada Beranda)
// Menampilkan rekap anggota per status dan daftar anggota sesuai filter,
// lalu dapat diunduh sebagai berkas PDF ke penyimpanan HP.
class LaporanAnggotaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLaporanAnggotaBinding
    private lateinit var db: AppDatabase
    private lateinit var adapter: AnggotaAdapter
    private val semuaData = mutableListOf<AnggotaEntity>()
    private val dataTampil = mutableListOf<AnggotaEntity>()

    // [FITUR STORAGE ACCESS FRAMEWORK] CreateDocument: admin memilih lokasi simpan PDF
    // Referensi: https://developer.android.com/training/data-storage/shared/documents-files
    private val simpanPdf = registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri != null) tulisPdf(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLaporanAnggotaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // [MATERI P5 - TOOLBAR]
        setSupportActionBar(binding.header.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.header.txtSubjudul.text = "Laporan Keanggotaan"
        binding.header.txtJudul.text = "Laporan Data Anggota"
        binding.header.imgFoto.setImageResource(R.drawable.foto_jalan_sawit)
        binding.header.btnKembali.setOnClickListener { finish() }

        db = AppDatabase.getInstance(this)

        // [MATERI P11 - RECYCLERVIEW]
        adapter = AnggotaAdapter(
            dataTampil,
            teksTanggal = { "Sejak ${Format.tanggalPendek(it.tanggalDaftar)}" }
        ) { anggota ->
            val intent = Intent(this, DetailAnggotaActivity::class.java)
            intent.putExtra(DetailAnggotaActivity.EXTRA_ID, anggota.id)
            startActivity(intent)
        }
        binding.rvLaporan.layoutManager = LinearLayoutManager(this)
        binding.rvLaporan.adapter = adapter

        binding.chipGroupStatus.setOnCheckedStateChangeListener { _, _ -> terapkanFilter() }

        binding.btnUnduhPdf.setOnClickListener {
            if (dataTampil.isEmpty()) {
                Snackbar.make(binding.root, "Tidak ada data untuk diunduh", Snackbar.LENGTH_SHORT).show()
            } else {
                val tanggal = Format.tanggal(System.currentTimeMillis()).replace("/", "-")
                simpanPdf.launch("Laporan_Anggota_SIKUDA_$tanggal.pdf")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            val data = db.anggotaDao().getAnggotaResmi()
            semuaData.clear()
            semuaData.addAll(data)
            binding.txtTotal.text = data.size.toString()
            binding.txtAktif.text = data.count { it.status == AnggotaEntity.STATUS_AKTIF }.toString()
            binding.txtPasif.text = data.count { it.status == AnggotaEntity.STATUS_PASIF }.toString()
            binding.txtKeluar.text = data.count { it.status == AnggotaEntity.STATUS_KELUAR }.toString()
            terapkanFilter()
        }
    }

    private fun filterTerpilih(): String? = when (binding.chipGroupStatus.checkedChipId) {
        R.id.chipAktif -> AnggotaEntity.STATUS_AKTIF
        R.id.chipPasif -> AnggotaEntity.STATUS_PASIF
        R.id.chipKeluar -> AnggotaEntity.STATUS_KELUAR
        else -> null
    }

    private fun terapkanFilter() {
        val status = filterTerpilih()
        val hasil = semuaData.filter { status == null || it.status == status }
        dataTampil.clear()
        dataTampil.addAll(hasil)
        adapter.notifyDataSetChanged()
        binding.txtKosong.visibility = if (hasil.isEmpty()) View.VISIBLE else View.GONE
    }

    // Membuat PDF A4 sederhana: judul, rekap, lalu tabel anggota (otomatis pindah halaman)
    private fun tulisPdf(uri: Uri) {
        val dokumen = PdfDocument()
        val lebar = 595
        val tinggi = 842
        val kiri = 40f

        val judul = Paint().apply { textSize = 16f; typeface = Typeface.DEFAULT_BOLD; color = Color.rgb(18, 61, 36) }
        val teks = Paint().apply { textSize = 10f; color = Color.rgb(18, 61, 36) }
        val tebal = Paint().apply { textSize = 10f; typeface = Typeface.DEFAULT_BOLD; color = Color.rgb(18, 61, 36) }
        val garis = Paint().apply { color = Color.rgb(200, 210, 200); strokeWidth = 1f }

        // posisi x setiap kolom
        val kolom = floatArrayOf(kiri, 70f, 210f, 330f, 430f, 490f)
        val kepala = listOf("No", "Nama", "NIK", "No. HP", "Status", "Sejak")

        var nomorHalaman = 1
        var halaman = dokumen.startPage(PdfDocument.PageInfo.Builder(lebar, tinggi, nomorHalaman).create())
        var kanvas = halaman.canvas
        var y = 50f

        kanvas.drawText("Laporan Data Anggota KUD Lubuk Karya", kiri, y, judul)
        y += 18f
        val filter = filterTerpilih()?.let { Format.labelStatus(it) } ?: "Semua status"
        kanvas.drawText("Dicetak: ${Format.hariTanggal(System.currentTimeMillis())} · Filter: $filter", kiri, y, teks)
        y += 16f
        kanvas.drawText(
            "Total ${semuaData.size} anggota · Aktif ${binding.txtAktif.text} · Pasif ${binding.txtPasif.text} · Keluar ${binding.txtKeluar.text}",
            kiri, y, teks
        )
        y += 24f

        fun tulisKepala() {
            kepala.forEachIndexed { i, k -> kanvas.drawText(k, kolom[i], y, tebal) }
            y += 6f
            kanvas.drawLine(kiri, y, (lebar - 40).toFloat(), y, garis)
            y += 14f
        }
        tulisKepala()

        dataTampil.forEachIndexed { i, a ->
            if (y > tinggi - 50) {
                dokumen.finishPage(halaman)
                nomorHalaman++
                halaman = dokumen.startPage(PdfDocument.PageInfo.Builder(lebar, tinggi, nomorHalaman).create())
                kanvas = halaman.canvas
                y = 50f
                tulisKepala()
            }
            kanvas.drawText("${i + 1}", kolom[0], y, teks)
            kanvas.drawText(a.nama.take(24), kolom[1], y, teks)
            kanvas.drawText(a.nik, kolom[2], y, teks)
            kanvas.drawText(a.telepon, kolom[3], y, teks)
            kanvas.drawText(Format.labelStatus(a.status), kolom[4], y, teks)
            kanvas.drawText(a.tanggalDaftar, kolom[5], y, teks)
            y += 18f
        }
        dokumen.finishPage(halaman)

        try {
            contentResolver.openOutputStream(uri)?.use { keluaran -> dokumen.writeTo(keluaran) }
            Snackbar.make(binding.root, "Laporan PDF berhasil disimpan", Snackbar.LENGTH_LONG).show()
        } catch (e: Exception) {
            Snackbar.make(binding.root, "Gagal menyimpan PDF: ${e.message}", Snackbar.LENGTH_LONG).show()
        } finally {
            dokumen.close()
        }
    }
}
