package com.example.fera_lite.sikuda.anggota.detail

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityDetailAnggotaBinding
import com.example.fera_lite.sikuda.anggota.simpanan.RiwayatSimpananActivity
import com.example.fera_lite.sikuda.data.AksiAnggota
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AktivitasEntity
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.data.entity.SimpananEntity
import com.example.fera_lite.sikuda.util.Format
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

// Detail Anggota (dari menu Data Anggota)
// Menampilkan data diri, ringkasan simpanan dan aktivitas penjualan TBS.
// Admin dapat mengubah data/status atau menghapus anggota yang belum punya transaksi.
class DetailAnggotaActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "anggotaId"
    }

    // [MATERI P3 - VIEWBINDING] akses komponen layout tanpa findViewById
    private lateinit var binding: ActivityDetailAnggotaBinding
    private lateinit var db: AppDatabase
    private var anggota: AnggotaEntity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailAnggotaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // [MATERI P5 - TOOLBAR]
        setSupportActionBar(binding.header.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.header.txtSubjudul.text = "Detail Anggota"
        binding.header.imgFoto.setImageResource(R.drawable.foto_jalan_sawit)
        binding.header.btnKembali.setOnClickListener { finish() }

        // Tombol header: ubah data (pensil) dan hapus (tempat sampah)
        binding.header.btnAksi2.visibility = View.VISIBLE
        binding.header.imgAksi2.setImageResource(R.drawable.ic_edit)
        binding.header.btnAksi.visibility = View.VISIBLE
        binding.header.imgAksi.setImageResource(R.drawable.ic_trash)

        db = AppDatabase.getInstance(this)

        binding.header.btnAksi2.setOnClickListener {
            val data = anggota ?: return@setOnClickListener
            // [MATERI P4 - INTENT EXTRA] kirim id anggota ke halaman edit
            val intent = Intent(this, EditAnggotaActivity::class.java)
            intent.putExtra(EditAnggotaActivity.EXTRA_ID, data.id)
            startActivity(intent)
        }
        binding.header.btnAksi.setOnClickListener { konfirmasiHapus() }

        binding.btnRiwayat.setOnClickListener {
            val data = anggota ?: return@setOnClickListener
            val intent = Intent(this, RiwayatSimpananActivity::class.java)
            intent.putExtra(RiwayatSimpananActivity.EXTRA_ID, data.id)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        muatData()
    }

    private fun muatData() {
        val id = intent.getIntExtra(EXTRA_ID, -1)
        lifecycleScope.launch {
            val data = db.anggotaDao().getById(id)
            if (data == null) {
                finish()
                return@launch
            }
            anggota = data

            // Ringkasan simpanan
            val simpananDao = db.simpananDao()
            val pokok = simpananDao.totalJenisAnggota(id, SimpananEntity.JENIS_POKOK) ?: 0L
            val wajib = simpananDao.totalJenisAnggota(id, SimpananEntity.JENIS_WAJIB) ?: 0L
            val ambil = simpananDao.totalJenisAnggota(id, SimpananEntity.JENIS_PENGAMBILAN) ?: 0L

            // Aktivitas penjualan TBS
            val tbsDao = db.penjualanTbsDao()
            val totalTbs = tbsDao.totalBerat(id) ?: 0.0
            val jumlahTbs = tbsDao.jumlahTransaksi(id)
            val terakhir = tbsDao.transaksiTerakhir(id)

            binding.header.txtJudul.text = data.nama
            binding.txtInisial.text = Format.inisial(data.nama)
            binding.txtNama.text = data.nama
            binding.txtSejak.text = "Anggota sejak ${Format.tanggalPendek(data.tanggalDaftar)}"
            Format.pasangBadge(binding.txtStatus, data.status)
            binding.txtNik.text = Format.nik(data.nik)
            binding.txtTelepon.text = data.telepon
            binding.txtAlamat.text = data.alamat
            binding.txtNoSurat.text = data.noSurat

            binding.txtSaldo.text = Format.rupiah(pokok + wajib - ambil)
            binding.txtPokok.text = Format.rupiah(pokok)
            binding.txtWajib.text = Format.rupiah(wajib)
            binding.txtPengambilan.text = Format.rupiah(ambil)

            binding.txtTotalTbs.text = Format.kg(totalTbs)
            binding.txtJumlahTbs.text = "$jumlahTbs kali"
            binding.txtTerakhirTbs.text = if (terakhir != null) Format.tanggalPendek(terakhir) else "-"
            Format.pasangBadgeEvaluasi(binding.txtEvaluasi, AksiAnggota.evaluasiKeaktifan(terakhir))

            // Simpanan hanya untuk anggota aktif / pasif
            binding.btnRiwayat.visibility =
                if (data.status == AnggotaEntity.STATUS_KELUAR) View.GONE else View.VISIBLE
        }
    }

    // [MATERI P13 - ROOM] Hapus data dengan konfirmasi MaterialAlertDialog
    private fun konfirmasiHapus() {
        val data = anggota ?: return
        lifecycleScope.launch {
            if (!AksiAnggota.bisaDihapus(db, data.id)) {
                MaterialAlertDialogBuilder(this@DetailAnggotaActivity)
                    .setTitle("Tidak dapat dihapus")
                    .setMessage("${data.nama} masih memiliki transaksi simpanan atau penjualan TBS. Ubah statusnya menjadi Keluar jika sudah tidak menjadi anggota.")
                    .setPositiveButton("Mengerti") { dialog, _ -> dialog.dismiss() }
                    .show()
                return@launch
            }
            MaterialAlertDialogBuilder(this@DetailAnggotaActivity)
                .setTitle("Hapus anggota?")
                .setMessage("Data ${data.nama} akan dihapus permanen dan tidak dapat dikembalikan.")
                .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
                .setPositiveButton("Hapus") { dialog, _ ->
                    dialog.dismiss()
                    lifecycleScope.launch {
                        db.anggotaDao().delete(data)
                        AksiAnggota.catatAktivitas(db, AktivitasEntity.JENIS_UPDATE, "Data ${data.nama} dihapus", "Anggota tanpa transaksi")
                        Toast.makeText(this@DetailAnggotaActivity, "Data anggota berhasil dihapus.", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
                .show()
        }
    }
}
