package com.example.fera_lite.sikuda.anggota.beranda

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fera_lite.R
import com.example.fera_lite.databinding.FragmentBerandaBinding
import com.example.fera_lite.sikuda.anggota.BaseActivity
import com.example.fera_lite.sikuda.anggota.laporan.LaporanAnggotaActivity
import com.example.fera_lite.sikuda.anggota.pendaftaran.FormPendaftaranActivity
import com.example.fera_lite.sikuda.anggota.pengaturan.PengaturanActivity
import com.example.fera_lite.sikuda.anggota.tracking.TrackingFragment
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AktivitasEntity
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.data.entity.SimpananEntity
import com.example.fera_lite.sikuda.guest.beranda.MainActivity
import com.example.fera_lite.sikuda.profil.ProfilDeveloperActivity
import com.example.fera_lite.sikuda.util.Avatar
import com.example.fera_lite.sikuda.util.Format
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// [MATERI P7 - FRAGMENT] A1 · Dashboard Admin Keanggotaan (menu Beranda)
// Ringkasan: total anggota (aktif/pasif/keluar), pengajuan yang menunggu verifikasi, anggota baru,
// total simpanan, grafik anggota baru per bulan (6 bulan), diagram komposisi status
// dan 5 aktivitas terbaru. Semua data dari Room.
class BerandaFragment : Fragment() {

    // [MATERI P3 - VIEWBINDING] & [MATERI P7] Langkah 5: definisikan binding di fragment
    private var _binding: FragmentBerandaBinding? = null
    private val binding get() = _binding!!

    // [MATERI P13 - ROOM] Variabel database & adapter
    private lateinit var db: AppDatabase
    private lateinit var adapter: AktivitasAdapter
    private val aktivitasList = mutableListOf<AktivitasEntity>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBerandaBinding.inflate(inflater, container, false)
        return binding.root
    }

    // [MATERI P7] Langkah 5: binding tombol dipindahkan ke onViewCreated()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // [MATERI P7] Langkah 6: Toolbar di setiap fragment
        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Beranda"
            setDisplayShowTitleEnabled(false) // judul memakai TextView custom sesuai Figma
        }

        // [MATERI P6 - SHAREDPREFERENCES] di fragment memakai requireContext()
        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val nama = sharedPref.getString("nama", "Admin") ?: "Admin"
        binding.txtSapaan.text = getString(R.string.sapaan, nama)
        binding.txtTanggalHari.text = "Admin Anggota · ${Format.hariTanggal(System.currentTimeMillis())}"

        // [MATERI P13 - ROOM] Inisialisasi AppDatabase & Adapter RecyclerView
        db = AppDatabase.getInstance(requireContext())
        adapter = AktivitasAdapter(aktivitasList)
        binding.rvAktivitas.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAktivitas.adapter = adapter

        // Menu cepat
        binding.menuInputCalon.setOnClickListener {
            // [MATERI P7] Intent di fragment: this -> requireContext()
            startActivity(Intent(requireContext(), FormPendaftaranActivity::class.java))
        }
        binding.menuVerifikasi.setOnClickListener {
            (requireActivity() as BaseActivity).bukaMenu(R.id.verifikasi)
        }
        binding.kartuMenunggu.setOnClickListener {
            (requireActivity() as BaseActivity).bukaMenu(R.id.verifikasi)
        }
        binding.menuTracking.setOnClickListener {
            // Tracking adalah sub-halaman menu Anggota
            val activity = requireActivity() as BaseActivity
            activity.bukaMenu(R.id.anggota)
            activity.replaceFragment(TrackingFragment())
        }
        binding.menuLaporan.setOnClickListener {
            startActivity(Intent(requireContext(), LaporanAnggotaActivity::class.java))
        }

        // Kartu total simpanan -> menu Simpanan
        binding.kartuSimpanan.setOnClickListener {
            (requireActivity() as BaseActivity).bukaMenu(R.id.simpanan)
        }

        // Foto profil -> Pengaturan akun
        binding.imgAvatar.setOnClickListener {
            startActivity(Intent(requireContext(), PengaturanActivity::class.java))
        }

        binding.btnPengaturan.setOnClickListener {
            startActivity(Intent(requireContext(), PengaturanActivity::class.java))
        }

        // Logo bulat -> Profil Developer (tugas P6)
        binding.btnProfil.setOnClickListener {
            startActivity(Intent(requireContext(), ProfilDeveloperActivity::class.java))
        }

        binding.btnKeluar.setOnClickListener { tampilkanDialogLogout() }
    }

    // [MATERI P13] onResume dipanggil lagi setelah kembali dari halaman lain,
    // sehingga angka di Beranda selalu terbaru
    override fun onResume() {
        super.onResume()
        // Nama bisa berubah dari menu Pengaturan
        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val namaAkun = sharedPref.getString("nama", "Admin") ?: "Admin"
        binding.txtSapaan.text = getString(R.string.sapaan, namaAkun)
        // [MATERI P10 - GLIDE] foto profil admin
        Avatar.tampilkan(binding.imgAvatar, namaAkun)
        muatRingkasan()
    }

    private fun muatRingkasan() {
        lifecycleScope.launch {
            // [MATERI P13 - ROOM] semua angka Beranda dihitung dari database
            val dao = db.anggotaDao()
            val aktif = dao.hitungStatus(AnggotaEntity.STATUS_AKTIF)
            val pasif = dao.hitungStatus(AnggotaEntity.STATUS_PASIF)
            val keluar = dao.hitungStatus(AnggotaEntity.STATUS_KELUAR)
            val menunggu = dao.hitungStatus(AnggotaEntity.STATUS_MENUNGGU)
            val baru = dao.hitungAnggotaBaruSejak(Format.awalBulanIni())
            val awalHari = Format.awalHariIni()
            val diverifikasiHariIni = dao.hitungVerifikasiSejak(AnggotaEntity.STATUS_AKTIF, awalHari) +
                dao.hitungVerifikasiSejak(AnggotaEntity.STATUS_DITOLAK, awalHari)
            val anggotaResmi = dao.getAnggotaResmi()
            val simpananDao = db.simpananDao()
            val pokok = simpananDao.totalJenis(SimpananEntity.JENIS_POKOK) ?: 0L
            val wajib = simpananDao.totalJenis(SimpananEntity.JENIS_WAJIB) ?: 0L
            val diambil = simpananDao.totalJenis(SimpananEntity.JENIS_PENGAMBILAN) ?: 0L
            val aktivitas = db.aktivitasDao().terbaru(5)

            if (_binding == null) return@launch
            val total = aktif + pasif + keluar

            // Kartu ringkasan di header
            binding.txtTotalAnggota.text = Format.angka(total)
            binding.txtKomposisi.text = "Aktif $aktif · Pasif $pasif · Keluar $keluar"
            binding.txtBadgeBaru.text = "+$baru bln ini"

            // Banner perlu tindakan
            if (menunggu > 0) {
                binding.txtJudulTindakan.text = "Perlu tindakan"
                binding.txtInfoTindakan.text = "$menunggu pengajuan menunggu verifikasi"
                binding.wadahIkonTindakan.setBackgroundResource(R.drawable.bg_ikon_oranye)
                binding.imgIkonTindakan.setImageResource(R.drawable.ic_bell)
                binding.imgIkonTindakan.setColorFilter(warna(R.color.oranye_tandan))
                binding.txtMenunggu.visibility = View.VISIBLE
            } else {
                binding.txtJudulTindakan.text = "Semua pengajuan sudah diproses"
                binding.txtInfoTindakan.text = "Tidak ada calon anggota yang menunggu"
                binding.wadahIkonTindakan.setBackgroundResource(R.drawable.bg_ikon_hijau)
                binding.imgIkonTindakan.setImageResource(R.drawable.ic_check)
                binding.imgIkonTindakan.setColorFilter(warna(R.color.hijau_sawit))
                binding.txtMenunggu.visibility = View.GONE
            }
            binding.txtMenunggu.text = menunggu.toString()

            // Statistik singkat
            binding.txtAnggotaBaru.text = baru.toString()
            binding.txtDiterimaHariIni.text = diverifikasiHariIni.toString()
            binding.txtAktifPersen.text = "${persen(aktif, total)}%"

            // Total simpanan = pokok + wajib - pengambilan
            binding.txtTotalSimpanan.text = Format.rupiah(pokok + wajib - diambil)
            binding.txtRincianSimpanan.text =
                "Pokok ${Format.rupiah(pokok)} · Wajib ${Format.rupiah(wajib)} · Diambil ${Format.rupiah(diambil)}"

            // Diagram komposisi + keterangan
            binding.diagramKomposisi.aturData(
                listOf(
                    aktif to warna(R.color.hijau_sawit),
                    pasif to warna(R.color.emas_minyak),
                    keluar to warna(R.color.bahaya)
                )
            )
            binding.txtLegendaAktif.text = "$aktif · ${persen(aktif, total)}%"
            binding.txtLegendaPasif.text = "$pasif · ${persen(pasif, total)}%"
            binding.txtLegendaKeluar.text = "$keluar · ${persen(keluar, total)}%"

            gambarGrafik(anggotaResmi)

            aktivitasList.clear()
            aktivitasList.addAll(aktivitas)
            adapter.notifyDataSetChanged()
            binding.txtAktivitasKosong.visibility = if (aktivitas.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun persen(nilai: Int, total: Int): Int =
        if (total == 0) 0 else Math.round(nilai * 100f / total)

    private fun warna(id: Int): Int = ContextCompat.getColor(requireContext(), id)

    // Grafik batang "Anggota baru per bulan": jumlah anggota yang DITERIMA pada setiap bulan
    // (6 bulan terakhir). Angka di atas batang = jumlah anggota baru bulan tersebut.
    private fun gambarGrafik(anggotaResmi: List<AnggotaEntity>) {
        val wadah = binding.wadahGrafik
        val wadahLabel = binding.wadahLabelBulan
        wadah.removeAllViews()
        wadahLabel.removeAllViews()

        val jumlahBulan = 6
        val formatBulan = SimpleDateFormat("MMM", Locale.forLanguageTag("id-ID"))
        val formatBulanPanjang = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID"))
        val labelBulan = mutableListOf<String>()
        val namaBulan = mutableListOf<String>()
        val jumlahPerBulan = mutableListOf<Int>()

        for (i in jumlahBulan - 1 downTo 0) {
            // Batas awal & akhir bulan ke-i sebelum bulan ini
            val awal = Calendar.getInstance()
            awal.add(Calendar.MONTH, -i)
            awal.set(Calendar.DAY_OF_MONTH, 1)
            awal.set(Calendar.HOUR_OF_DAY, 0)
            awal.set(Calendar.MINUTE, 0)
            awal.set(Calendar.SECOND, 0)
            awal.set(Calendar.MILLISECOND, 0)
            val akhir = awal.clone() as Calendar
            akhir.add(Calendar.MONTH, 1)

            labelBulan.add(formatBulan.format(awal.time))
            namaBulan.add(formatBulanPanjang.format(awal.time))
            jumlahPerBulan.add(anggotaResmi.count { a ->
                val diterima = if (a.tanggalVerifikasi > 0) a.tanggalVerifikasi else a.createdAt
                diterima >= awal.timeInMillis && diterima < akhir.timeInMillis
            })
        }

        val maksimum = (jumlahPerBulan.maxOrNull() ?: 0).coerceAtLeast(1)
        val tinggiMaks = dp(104)
        val fontTebal = ResourcesCompat.getFont(requireContext(), R.font.poppins_bold)
        val fontBiasa = ResourcesCompat.getFont(requireContext(), R.font.poppins_regular)

        jumlahPerBulan.forEachIndexed { i, jumlah ->
            val bulanIni = i == jumlahBulan - 1

            // Satu kolom = angka + batang
            val kolom = LinearLayout(requireContext())
            kolom.orientation = LinearLayout.VERTICAL
            kolom.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            kolom.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            kolom.contentDescription = "${namaBulan[i]}: $jumlah anggota baru"

            val angka = TextView(requireContext())
            angka.text = jumlah.toString()
            angka.textSize = 11f
            angka.typeface = fontTebal
            angka.setTextColor(warna(if (bulanIni) R.color.oranye_tandan else R.color.teks_utama))
            kolom.addView(angka)

            val batang = View(requireContext())
            val tinggi = if (jumlah == 0) dp(3) else (tinggiMaks * jumlah / maksimum).coerceAtLeast(dp(8))
            val params = LinearLayout.LayoutParams(dp(26), tinggi)
            params.topMargin = dp(4)
            batang.layoutParams = params
            batang.setBackgroundResource(if (bulanIni) R.drawable.bg_bar_oranye else R.drawable.bg_bar_hijau)
            if (jumlah == 0) batang.alpha = 0.3f
            kolom.addView(batang)
            wadah.addView(kolom)

            val label = TextView(requireContext())
            label.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            label.gravity = Gravity.CENTER
            label.text = labelBulan[i]
            label.textSize = 10f
            label.typeface = if (bulanIni) fontTebal else fontBiasa
            label.setTextColor(warna(if (bulanIni) R.color.oranye_tandan else R.color.teks_muted))
            wadahLabel.addView(label)
        }

        // Ringkasan di bawah grafik
        val totalBaru = jumlahPerBulan.sum()
        binding.txtRingkasGrafik.text = if (totalBaru == 0) {
            "Belum ada anggota baru dalam 6 bulan terakhir."
        } else {
            val tertinggi = jumlahPerBulan.indexOf(jumlahPerBulan.max())
            val rataRata = String.format(Locale.forLanguageTag("id-ID"), "%.1f", totalBaru / jumlahBulan.toFloat())
            "Total $totalBaru anggota baru dalam 6 bulan (rata-rata $rataRata/bulan). " +
                "Terbanyak pada ${namaBulan[tertinggi]} (${jumlahPerBulan[tertinggi]} anggota)."
        }
    }

    private fun dp(nilai: Int): Int = (nilai * resources.displayMetrics.density).toInt()

    // [MATERI P4 - ALERTDIALOG] konfirmasi logout
    private fun tampilkanDialogLogout() {
        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.konfirmasi))
            .setMessage(getString(R.string.logout_pesan))
            .setPositiveButton(getString(R.string.ya_keluar)) { dialog, _ ->
                // [MATERI P6 - SHAREDPREFERENCES] Langkah 3: hapus data saat logout
                val editor = sharedPref.edit()
                editor.clear()
                editor.apply()
                dialog.dismiss()

                val intent = Intent(requireContext(), MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                // [MATERI P7] finish() di fragment -> requireActivity().finish()
                requireActivity().finish()
            }
            .setNegativeButton(getString(R.string.batal)) { dialog, _ -> dialog.dismiss() }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
