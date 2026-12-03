package com.example.fera_lite.sikuda.anggota.simpanan

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fera_lite.R
import com.example.fera_lite.databinding.FragmentSimpananBinding
import com.example.fera_lite.sikuda.anggota.BaseActivity
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.SimpananEntity
import com.example.fera_lite.sikuda.util.Format
import kotlinx.coroutines.launch

// [MATERI P7 - FRAGMENT] A7 · Simpanan Anggota (menu Simpanan)
// Rekap saldo (pokok, wajib, pengambilan) setiap anggota aktif/pasif.
// Klik anggota -> riwayat transaksi; tombol tambah -> form transaksi simpanan.
class SimpananFragment : Fragment() {

    // [MATERI P3 - VIEWBINDING] & [MATERI P7] Langkah 5: definisikan binding di fragment
    private var _binding: FragmentSimpananBinding? = null
    private val binding get() = _binding!!

    // [MATERI P13 - ROOM] Variabel database & Adapter
    private lateinit var db: AppDatabase
    private lateinit var adapter: SaldoAdapter
    private val semuaSaldo = mutableListOf<SaldoModel>()
    private val saldoTampil = mutableListOf<SaldoModel>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSimpananBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // [MATERI P7] Langkah 6: Toolbar di setiap fragment
        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.header.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Simpanan Anggota"
            setDisplayShowTitleEnabled(false) // judul memakai TextView custom sesuai Figma
        }
        binding.header.txtJudul.text = "Simpanan Anggota"
        binding.header.imgFoto.setImageResource(R.drawable.foto_sawit_udara)
        binding.header.wadahCari.visibility = View.VISIBLE
        binding.header.inputCari.hint = "Cari nama anggota..."
        binding.header.btnAksi.visibility = View.VISIBLE
        binding.header.imgAksi.setImageResource(R.drawable.ic_plus)

        // Tombol back di header -> kembali ke menu Beranda
        binding.header.btnKembali.setOnClickListener {
            (requireActivity() as BaseActivity).bukaMenu(R.id.beranda)
        }

        // Tombol tambah -> form transaksi simpanan
        binding.header.btnAksi.setOnClickListener { bukaForm() }
        binding.btnTambahSimpanan.setOnClickListener { bukaForm() }

        // [MATERI P11 - RECYCLERVIEW] Adapter + LayoutManager
        db = AppDatabase.getInstance(requireContext())
        adapter = SaldoAdapter(saldoTampil) { item ->
            val intent = Intent(requireContext(), RiwayatSimpananActivity::class.java)
            intent.putExtra(RiwayatSimpananActivity.EXTRA_ID, item.anggota.id)
            startActivity(intent)
        }
        binding.rvSaldo.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSaldo.adapter = adapter

        binding.header.inputCari.doAfterTextChanged { terapkanCari() }
    }

    private fun bukaForm() {
        startActivity(Intent(requireContext(), FormSimpananActivity::class.java))
    }

    override fun onResume() {
        super.onResume()
        fetchSimpanan()
    }

    private fun fetchSimpanan() {
        lifecycleScope.launch {
            val simpananDao = db.simpananDao()
            val totalPokok = simpananDao.totalJenis(SimpananEntity.JENIS_POKOK) ?: 0L
            val totalWajib = simpananDao.totalJenis(SimpananEntity.JENIS_WAJIB) ?: 0L
            val totalAmbil = simpananDao.totalJenis(SimpananEntity.JENIS_PENGAMBILAN) ?: 0L

            val daftar = db.anggotaDao().getAnggotaSimpanan().map { a ->
                SaldoModel(
                    anggota = a,
                    pokok = simpananDao.totalJenisAnggota(a.id, SimpananEntity.JENIS_POKOK) ?: 0L,
                    wajib = simpananDao.totalJenisAnggota(a.id, SimpananEntity.JENIS_WAJIB) ?: 0L,
                    pengambilan = simpananDao.totalJenisAnggota(a.id, SimpananEntity.JENIS_PENGAMBILAN) ?: 0L
                )
            }
            if (_binding == null) return@launch

            binding.txtTotalSimpanan.text = Format.rupiah(totalPokok + totalWajib - totalAmbil)
            binding.txtTotalPokok.text = Format.rupiah(totalPokok)
            binding.txtTotalWajib.text = Format.rupiah(totalWajib)
            binding.txtTotalPengambilan.text = "Pengambilan simpanan: ${Format.rupiah(totalAmbil)}"

            semuaSaldo.clear()
            semuaSaldo.addAll(daftar)
            terapkanCari()
        }
    }

    private fun terapkanCari() {
        if (_binding == null) return
        val kataCari = binding.header.inputCari.text.toString().trim().lowercase()
        val hasil = semuaSaldo.filter { kataCari.isEmpty() || it.anggota.nama.lowercase().contains(kataCari) }
        saldoTampil.clear()
        saldoTampil.addAll(hasil)
        adapter.notifyDataSetChanged()
        binding.txtKosong.visibility = if (hasil.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
