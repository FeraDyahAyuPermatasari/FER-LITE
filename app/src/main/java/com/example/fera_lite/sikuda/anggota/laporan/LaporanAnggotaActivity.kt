package com.example.fera_lite.sikuda.anggota.laporan

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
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
import com.example.fera_lite.sikuda.util.EksporLaporan
import com.example.fera_lite.sikuda.util.Format
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Laporan Data Anggota (pengganti "Cetak laporan" pada Beranda)
// Menampilkan rekap anggota per status dan daftar anggota sesuai filter,
// lalu dapat diunduh sebagai PDF, Excel, atau Word ke folder Download HP.
class LaporanAnggotaActivity : AppCompatActivity() {

    // [MATERI P3 - VIEWBINDING]
    private lateinit var binding: ActivityLaporanAnggotaBinding
    private lateinit var db: AppDatabase
    private lateinit var adapter: AnggotaAdapter
    private val semuaData = mutableListOf<AnggotaEntity>()
    private val dataTampil = mutableListOf<AnggotaEntity>()
    private var formatDipilih = EksporLaporan.JenisBerkas.PDF

    // [FITUR STORAGE ACCESS FRAMEWORK] Android 7-9: pengguna memilih lokasi simpan (CreateDocument)
    // Referensi: https://developer.android.com/training/data-storage/shared/documents-files
    private val simpanManual = registerForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri: Uri? ->
        if (uri != null) {
            try {
                EksporLaporan.simpanKeUri(this, uri, formatDipilih, isiLaporan())
                tampilkanBerhasil(uri, namaBerkas(formatDipilih))
            } catch (e: Exception) {
                Snackbar.make(binding.root, "Gagal menyimpan laporan: ${e.message}", Snackbar.LENGTH_LONG).show()
            }
        }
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

        // Tombol unduh di bawah & di header -> pilih format laporan
        binding.btnUnduhPdf.setOnClickListener { pilihFormat() }
        binding.header.btnAksi.visibility = View.VISIBLE
        binding.header.imgAksi.setImageResource(R.drawable.ic_download)
        binding.header.btnAksi.setOnClickListener { pilihFormat() }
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

    // [MATERI P4 - ALERTDIALOG] pilihan format laporan
    private fun pilihFormat() {
        if (dataTampil.isEmpty()) {
            Snackbar.make(binding.root, "Tidak ada data untuk diunduh", Snackbar.LENGTH_SHORT).show()
            return
        }
        val pilihan = arrayOf(
            "PDF  (rekomendasi: paling rapi & siap cetak)",
            "Excel (.xlsx)  untuk diolah / dihitung lagi",
            "Word (.docx)  untuk diedit / ditambah keterangan"
        )
        MaterialAlertDialogBuilder(this)
            .setTitle("Unduh laporan sebagai")
            .setItems(pilihan) { _, posisi ->
                formatDipilih = when (posisi) {
                    1 -> EksporLaporan.JenisBerkas.EXCEL
                    2 -> EksporLaporan.JenisBerkas.WORD
                    else -> EksporLaporan.JenisBerkas.PDF
                }
                unduh(formatDipilih)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun namaBerkas(format: EksporLaporan.JenisBerkas): String {
        val waktu = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "Laporan_Anggota_SIKUDA_$waktu.${format.ekstensi}"
    }

    private fun isiLaporan(): EksporLaporan.IsiLaporan {
        val filter = filterTerpilih()?.let { Format.labelStatus(it) } ?: "Semua status"
        return EksporLaporan.IsiLaporan(
            judul = "Laporan Data Anggota",
            dicetak = Format.hariTanggal(System.currentTimeMillis()),
            filter = filter,
            rekap = listOf(
                "Total anggota" to semuaData.size,
                "Aktif" to semuaData.count { it.status == AnggotaEntity.STATUS_AKTIF },
                "Pasif" to semuaData.count { it.status == AnggotaEntity.STATUS_PASIF },
                "Keluar" to semuaData.count { it.status == AnggotaEntity.STATUS_KELUAR }
            ),
            anggota = dataTampil.toList()
        )
    }

    private fun unduh(format: EksporLaporan.JenisBerkas) {
        val nama = namaBerkas(format)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+: langsung tersimpan di folder Download
            val isi = isiLaporan()
            lifecycleScope.launch {
                try {
                    val uri = withContext(Dispatchers.IO) {
                        EksporLaporan.simpanKeDownload(this@LaporanAnggotaActivity, nama, format, isi)
                    }
                    if (uri != null) tampilkanBerhasil(uri, nama)
                    else Snackbar.make(binding.root, "Gagal membuat berkas laporan", Snackbar.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Snackbar.make(binding.root, "Gagal menyimpan laporan: ${e.message}", Snackbar.LENGTH_LONG).show()
                }
            }
        } else {
            simpanManual.launch(nama)
        }
    }

    // Setelah tersimpan: tampilkan lokasi berkas + tombol Buka dan Bagikan
    private fun tampilkanBerhasil(uri: Uri, nama: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Laporan berhasil diunduh")
            .setMessage("Berkas tersimpan di folder Download:\n$nama")
            .setPositiveButton("Buka") { _, _ -> bukaBerkas(uri) }
            .setNeutralButton("Bagikan") { _, _ -> bagikanBerkas(uri) }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun bukaBerkas(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW)
        intent.setDataAndType(uri, formatDipilih.mime)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Snackbar.make(binding.root, "Belum ada aplikasi untuk membuka ${formatDipilih.label}. Berkas tetap ada di folder Download.", Snackbar.LENGTH_LONG)
                .setAction("Bagikan") { bagikanBerkas(uri) }
                .show()
        }
    }

    private fun bagikanBerkas(uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = formatDipilih.mime
        intent.putExtra(Intent.EXTRA_STREAM, uri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(intent, "Bagikan laporan"))
    }
}
