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
import com.example.fera_lite.sikuda.guest.beranda.MainActivity
import com.example.fera_lite.sikuda.profil.ProfilDeveloperActivity
import com.example.fera_lite.sikuda.util.Format
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// [MATERI P7 - FRAGMENT] A1 · Dashboard Admin Keanggotaan (menu Beranda)
// Ringkasan: total anggota (aktif/pasif/keluar), anggota baru bulan ini, menunggu verifikasi,
// grafik pertumbuhan 12 bulan dan 5 aktivitas terbaru. Semua data dari Room.
class BerandaFragment : Fragment() {

    // [MATERI P7] Langkah 5: definisikan binding di fragment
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
        binding.txtSapaan.text = getString(R.string.sapaan, sharedPref.getString("nama", "Admin") ?: "Admin")
        muatRingkasan()
    }

    private fun muatRingkasan() {
        lifecycleScope.launch {
            val dao = db.anggotaDao()
            val aktif = dao.hitungStatus(AnggotaEntity.STATUS_AKTIF)
            val pasif = dao.hitungStatus(AnggotaEntity.STATUS_PASIF)
            val keluar = dao.hitungStatus(AnggotaEntity.STATUS_KELUAR)
            val menunggu = dao.hitungStatus(AnggotaEntity.STATUS_MENUNGGU)
            val baru = dao.hitungAnggotaBaruSejak(Format.awalBulanIni())
            val anggotaResmi = dao.getAnggotaResmi()
            val aktivitas = db.aktivitasDao().terbaru(5)

            if (_binding == null) return@launch

            binding.txtTotalAnggota.text = Format.angka(aktif + pasif + keluar)
            binding.txtKomposisi.text = "● Aktif $aktif    ● Pasif $pasif · Keluar $keluar"
            binding.txtAnggotaBaru.text = baru.toString()
            binding.txtMenunggu.text = menunggu.toString()
            aturBobot(binding.barAktif, aktif)
            aturBobot(binding.barPasif, pasif)
            aturBobot(binding.barKeluar, keluar)

            gambarGrafik(anggotaResmi)

            aktivitasList.clear()
            aktivitasList.addAll(aktivitas)
            adapter.notifyDataSetChanged()
            binding.txtAktivitasKosong.visibility = if (aktivitas.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    // Lebar batang komposisi sebanding dengan jumlah anggota
    private fun aturBobot(view: View, nilai: Int) {
        val params = view.layoutParams as LinearLayout.LayoutParams
        params.weight = nilai.toFloat()
        view.layoutParams = params
    }

    // Grafik batang jumlah anggota (kumulatif) pada akhir setiap bulan, 12 bulan terakhir
    private fun gambarGrafik(anggotaResmi: List<AnggotaEntity>) {
        val wadah = binding.wadahGrafik
        val wadahLabel = binding.wadahLabelBulan
        wadah.removeAllViews()
        wadahLabel.removeAllViews()

        val formatBulan = SimpleDateFormat("MMM", Locale.forLanguageTag("id-ID"))
        val akhirBulan = mutableListOf<Long>()
        val labelBulan = mutableListOf<String>()
        for (i in 11 downTo 0) {
            val c = Calendar.getInstance()
            c.add(Calendar.MONTH, -i)
            labelBulan.add(formatBulan.format(c.time))
            c.set(Calendar.DAY_OF_MONTH, c.getActualMaximum(Calendar.DAY_OF_MONTH))
            c.set(Calendar.HOUR_OF_DAY, 23)
            c.set(Calendar.MINUTE, 59)
            akhirBulan.add(c.timeInMillis)
        }
        val jumlahPerBulan = akhirBulan.map { batas ->
            anggotaResmi.count { a ->
                val bergabung = if (a.tanggalVerifikasi > 0) a.tanggalVerifikasi else a.createdAt
                bergabung <= batas
            }
        }
        val maksimum = (jumlahPerBulan.maxOrNull() ?: 0).coerceAtLeast(1)
        val tinggiMaks = dp(84)

        jumlahPerBulan.forEachIndexed { i, jumlah ->
            val batang = View(requireContext())
            val tinggi = if (jumlah == 0) dp(4) else (tinggiMaks * jumlah / maksimum).coerceAtLeast(dp(6))
            val params = LinearLayout.LayoutParams(0, tinggi, 1f)
            params.marginStart = dp(3)
            params.marginEnd = dp(3)
            batang.layoutParams = params
            batang.setBackgroundResource(if (i == 11) R.drawable.bg_bar_oranye else R.drawable.bg_bar_hijau)
            batang.contentDescription = "${labelBulan[i]}: $jumlah anggota"
            wadah.addView(batang)

            val label = TextView(requireContext())
            label.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            label.gravity = Gravity.CENTER
            label.text = if (i % 2 == 1) labelBulan[i] else ""
            label.textSize = 9f
            label.typeface = ResourcesCompat.getFont(requireContext(), R.font.poppins_regular)
            label.setTextColor(ContextCompat.getColor(requireContext(), R.color.teks_muted))
            wadahLabel.addView(label)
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
