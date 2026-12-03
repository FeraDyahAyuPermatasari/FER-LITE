package com.example.fera_lite.sikuda.anggota.pengaturan

import android.os.Bundle
import android.widget.SimpleAdapter
import androidx.appcompat.app.AppCompatActivity
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityBantuanBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

// Panduan penggunaan untuk Admin Keanggotaan.
// [MATERI P10 - LISTVIEW] ListView + SimpleAdapter dengan layout bawaan simple_list_item_2
// (baris judul + keterangan). Klik baris -> AlertDialog berisi langkah lengkap.
class BantuanActivity : AppCompatActivity() {

    // [MATERI P3 - VIEWBINDING]
    private lateinit var binding: ActivityBantuanBinding

    // Judul, ringkasan, dan langkah lengkap setiap panduan
    private val dataPanduan = listOf(
        Triple(
            "Mendaftarkan calon anggota",
            "Menu Daftar → tombol Daftar Anggota",
            "1. Buka menu Daftar lalu tekan tombol Daftar Anggota.\n2. Isi NIK (16 angka), nama, alamat, no. telepon.\n3. Pilih tanggal daftar dari kalender.\n4. Unggah KTP, Kartu Keluarga, dan Surat Pernyataan (foto/PDF maks. 5 MB).\n5. Tekan Simpan Pendaftaran. Pengajuan masuk ke menu Verifikasi."
        ),
        Triple(
            "Memverifikasi pengajuan",
            "Menu Verifikasi → Tinjau berkas",
            "1. Buka menu Verifikasi, tab Menunggu.\n2. Tekan Tinjau berkas untuk melihat data dan membuka dokumen.\n3. Tekan Terima: calon menjadi anggota aktif dan simpanan pokok Rp100.000 tercatat otomatis.\n4. Tekan Tolak: wajib menuliskan alasan penolakan."
        ),
        Triple(
            "Mengubah data & status anggota",
            "Menu Anggota → pilih anggota → ikon pensil",
            "1. Buka menu Anggota lalu pilih nama anggota.\n2. Tekan ikon pensil di kanan atas.\n3. Ubah nama, alamat, telepon, atau status (Aktif / Pasif / Keluar).\n4. Tekan Simpan Perubahan."
        ),
        Triple(
            "Menghapus data anggota",
            "Hanya untuk anggota tanpa transaksi",
            "Anggota hanya dapat dihapus jika belum memiliki transaksi simpanan maupun penjualan TBS. Jika sudah memiliki transaksi, ubah statusnya menjadi Keluar."
        ),
        Triple(
            "Menambahkan anggota lama",
            "Menu Anggota → tombol Anggota Lama",
            "Dipakai untuk memindahkan data dari buku anggota manual. Anggota lama langsung berstatus Aktif dan berkas persyaratan boleh dikosongkan."
        ),
        Triple(
            "Mencatat simpanan",
            "Menu Simpanan → + Tambah simpanan",
            "1. Pilih anggota.\n2. Pilih jenis: Simpanan pokok, Simpanan wajib, atau Pengambilan.\n3. Isi jumlah dan tanggal.\nPengambilan hanya bisa dilakukan jika saldo anggota mencukupi. Transaksi yang salah dapat diedit dari riwayat simpanan anggota."
        ),
        Triple(
            "Melihat keaktifan anggota",
            "Menu Anggota → Tracking aktivitas",
            "Aktif: menjual TBS dalam 3 bulan terakhir.\nPasif 3 bulan: transaksi terakhir lebih dari 3 bulan lalu.\nBelum transaksi: belum pernah menjual TBS.\nGunakan hasil ini sebagai dasar mengubah status anggota."
        ),
        Triple(
            "Mengunduh laporan",
            "Beranda → Laporan → pilih format",
            "Pilih filter status, lalu tekan Unduh Laporan dan pilih format PDF, Excel, atau Word. File tersimpan di folder Download HP dan dapat langsung dibuka atau dibagikan."
        ),
        Triple(
            "Mengganti username & password",
            "Beranda → ikon pengaturan",
            "Ubah nama atau username, lalu isi password lama, password baru, dan konfirmasinya jika ingin mengganti password. Tekan Simpan Perubahan, kemudian gunakan data baru saat login berikutnya."
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBantuanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // [MATERI P5 - TOOLBAR]
        setSupportActionBar(binding.header.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.header.txtSubjudul.text = "Pengaturan"
        binding.header.txtJudul.text = "Panduan Penggunaan"
        binding.header.imgFoto.setImageResource(R.drawable.foto_jalan_sawit)
        binding.header.btnKembali.setOnClickListener { finish() }

        // [MATERI P10 - LISTVIEW] Langkah: siapkan data list -> SimpleAdapter -> pasang ke ListView
        val dataList = dataPanduan.map { mapOf("judul" to it.first, "ringkasan" to it.second) }
        val adapter = SimpleAdapter(
            this,
            dataList,
            android.R.layout.simple_list_item_2,
            arrayOf("judul", "ringkasan"),
            intArrayOf(android.R.id.text1, android.R.id.text2)
        )
        binding.listBantuan.adapter = adapter

        // [MATERI P10 - LISTVIEW] onClick pada setiap item
        binding.listBantuan.setOnItemClickListener { _, _, posisi, _ ->
            val panduan = dataPanduan[posisi]
            MaterialAlertDialogBuilder(this)
                .setTitle(panduan.first)
                .setMessage(panduan.third)
                .setPositiveButton("Tutup", null)
                .show()
        }
    }
}
