package com.example.fera_lite.sikuda.anggota.simpanan

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityFormSimpananBinding
import com.example.fera_lite.sikuda.data.AksiAnggota
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AktivitasEntity
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.data.entity.SimpananEntity
import com.example.fera_lite.sikuda.util.Format
import kotlinx.coroutines.launch
import java.util.Calendar

// Form Transaksi Simpanan (SKPL UC05)
// - Tambah transaksi: pokok / wajib menambah saldo, pengambilan mengurangi saldo
// - Pengambilan dicek dulu: saldo anggota harus mencukupi
// - Edit transaksi (EXTRA_SIMPANAN_ID) jika terjadi salah input
class FormSimpananActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ANGGOTA_ID = "anggotaId"
        const val EXTRA_SIMPANAN_ID = "simpananId"
    }

    // [MATERI P3 - VIEWBINDING] akses komponen layout tanpa findViewById
    private lateinit var binding: ActivityFormSimpananBinding
    private lateinit var db: AppDatabase

    private val anggotaList = mutableListOf<AnggotaEntity>()
    private var anggotaTerpilih: AnggotaEntity? = null
    private var transaksiLama: SimpananEntity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFormSimpananBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // [MATERI P5 - TOOLBAR]
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.btnKembali.setOnClickListener { finish() }
        binding.btnBatal.setOnClickListener { finish() }

        db = AppDatabase.getInstance(this)

        // [FITUR DATE PICKER] tanggal transaksi
        binding.inputTanggal.setText(Format.tanggal(System.currentTimeMillis()))
        binding.inputTanggal.setOnClickListener { bukaKalender() }

        // Pilih anggota dari dropdown
        binding.inputAnggota.setOnItemClickListener { _, _, posisi, _ ->
            anggotaTerpilih = anggotaList[posisi]
            binding.layoutAnggota.error = null
            tampilkanSaldo()
        }

        muatData(savedInstanceState == null)
        binding.btnSimpan.setOnClickListener { simpan() }
    }

    private fun muatData(isiForm: Boolean) {
        val idAnggota = intent.getIntExtra(EXTRA_ANGGOTA_ID, -1)
        val idSimpanan = intent.getIntExtra(EXTRA_SIMPANAN_ID, -1)

        lifecycleScope.launch {
            anggotaList.clear()
            anggotaList.addAll(db.anggotaDao().getAnggotaSimpanan())

            // [MATERI P10] ArrayAdapter untuk isi dropdown anggota
            val namaAnggota = anggotaList.map { "${it.nama} · ${Format.labelStatus(it.status)}" }
            val adapterAnggota = ArrayAdapter(this@FormSimpananActivity, android.R.layout.simple_list_item_1, namaAnggota)
            binding.inputAnggota.setAdapter(adapterAnggota)

            if (idSimpanan != -1) {
                // Mode edit transaksi
                val transaksi = db.simpananDao().getById(idSimpanan)
                if (transaksi == null) {
                    finish()
                    return@launch
                }
                transaksiLama = transaksi
                binding.txtJudulForm.text = "Edit Transaksi Simpanan"
                binding.txtSubjudulForm.text = "Perbaiki transaksi yang salah input"
                binding.btnSimpan.text = "Simpan Perubahan"
                pilihAnggota(transaksi.anggotaId, kunci = true)
                if (isiForm) {
                    binding.chipGroupJenis.check(
                        when (transaksi.jenis) {
                            SimpananEntity.JENIS_POKOK -> R.id.chipPokok
                            SimpananEntity.JENIS_PENGAMBILAN -> R.id.chipPengambilan
                            else -> R.id.chipWajib
                        }
                    )
                    binding.inputJumlah.setText(transaksi.jumlah.toString())
                    binding.inputTanggal.setText(transaksi.tanggal)
                    binding.inputKeterangan.setText(transaksi.keterangan)
                }
            } else if (idAnggota != -1) {
                // Dibuka dari riwayat simpanan anggota -> anggota sudah terpilih
                pilihAnggota(idAnggota, kunci = true)
            }
        }
    }

    private fun pilihAnggota(id: Int, kunci: Boolean) {
        val index = anggotaList.indexOfFirst { it.id == id }
        if (index == -1) return
        anggotaTerpilih = anggotaList[index]
        binding.inputAnggota.setText("${anggotaList[index].nama} · ${Format.labelStatus(anggotaList[index].status)}", false)
        binding.layoutAnggota.isEnabled = !kunci
        tampilkanSaldo()
    }

    private fun tampilkanSaldo() {
        val anggota = anggotaTerpilih ?: return
        lifecycleScope.launch {
            val saldo = AksiAnggota.saldo(db, anggota.id)
            binding.txtSaldoInfo.text = "Saldo ${anggota.nama} saat ini: ${Format.rupiah(saldo)}"
        }
    }

    private fun bukaKalender() {
        val c = Calendar.getInstance()
        Format.keMillis(binding.inputTanggal.text?.toString().orEmpty())?.let { c.timeInMillis = it }
        val dialog = DatePickerDialog(this, { _, tahun, bulan, hari ->
            binding.inputTanggal.setText("%02d/%02d/%04d".format(hari, bulan + 1, tahun))
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
        dialog.datePicker.maxDate = System.currentTimeMillis()
        dialog.show()
    }

    private fun simpan() {
        val anggota = anggotaTerpilih
        val jumlah = binding.inputJumlah.text?.toString().orEmpty().toLongOrNull() ?: 0L
        val tanggal = binding.inputTanggal.text?.toString().orEmpty()
        val keteranganInput = binding.inputKeterangan.text?.toString().orEmpty().trim()
        val jenis = when (binding.chipGroupJenis.checkedChipId) {
            R.id.chipPokok -> SimpananEntity.JENIS_POKOK
            R.id.chipPengambilan -> SimpananEntity.JENIS_PENGAMBILAN
            else -> SimpananEntity.JENIS_WAJIB
        }

        // [MATERI P10 - TEXTINPUTLAYOUT] validasi input
        binding.layoutAnggota.error = if (anggota == null) "Pilih anggota terlebih dahulu" else null
        binding.layoutJumlah.error = if (jumlah <= 0L) "Jumlah simpanan tidak boleh kosong" else null
        if (anggota == null || jumlah <= 0L) return

        val keterangan = keteranganInput.ifEmpty {
            when (jenis) {
                SimpananEntity.JENIS_POKOK -> "Simpanan pokok"
                SimpananEntity.JENIS_PENGAMBILAN -> "Pengambilan simpanan"
                else -> "Simpanan wajib"
            }
        }

        // [MATERI P13 - ROOM] Simpan memakai coroutine
        lifecycleScope.launch {
            // Khusus pengambilan: saldo harus cukup
            if (jenis == SimpananEntity.JENIS_PENGAMBILAN) {
                var saldo = AksiAnggota.saldo(db, anggota.id)
                // Saat edit, transaksi lama tidak ikut dihitung
                transaksiLama?.let { lama ->
                    saldo += if (lama.jenis == SimpananEntity.JENIS_PENGAMBILAN) lama.jumlah else -lama.jumlah
                }
                if (jumlah > saldo) {
                    binding.layoutJumlah.error = "Saldo tidak mencukupi (saldo ${Format.rupiah(saldo)})"
                    return@launch
                }
            }

            val lama = transaksiLama
            if (lama != null) {
                db.simpananDao().update(lama.copy(jenis = jenis, jumlah = jumlah, tanggal = tanggal, keterangan = keterangan))
                AksiAnggota.catatAktivitas(db, AktivitasEntity.JENIS_SIMPANAN, "Transaksi ${anggota.nama} diubah", "$keterangan ${Format.rupiah(jumlah)}")
                Toast.makeText(this@FormSimpananActivity, "Transaksi berhasil diupdate.", Toast.LENGTH_SHORT).show()
            } else {
                db.simpananDao().insert(
                    SimpananEntity(anggotaId = anggota.id, jenis = jenis, jumlah = jumlah, tanggal = tanggal, keterangan = keterangan)
                )
                AksiAnggota.catatAktivitas(db, AktivitasEntity.JENIS_SIMPANAN, "${keterangan} · ${anggota.nama}", Format.rupiah(jumlah))
                Toast.makeText(this@FormSimpananActivity, "Transaksi simpanan berhasil disimpan.", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }
}
