package com.example.fera_lite.sikuda.anggota.data

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.fera_lite.databinding.ItemAnggotaBinding
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.util.Format

// [MATERI P11 - RECYCLERVIEW] Adapter + ViewHolder dengan ViewBinding.
// onItemClick dikirim dari Fragment/Activity agar aksi klik bisa berbeda di tiap halaman.
// teksTanggal menentukan tanggal yang tampil (tanggal daftar / tanggal diterima).
class AnggotaAdapter(
    private val anggotaList: List<AnggotaEntity>,
    private val teksTanggal: (AnggotaEntity) -> String,
    private val onItemClick: (AnggotaEntity) -> Unit
) : RecyclerView.Adapter<AnggotaAdapter.AnggotaViewHolder>() {

    // [MATERI P3 - VIEWBINDING] akses view item tanpa findViewById
    inner class AnggotaViewHolder(val binding: ItemAnggotaBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AnggotaViewHolder {
        val binding = ItemAnggotaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AnggotaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AnggotaViewHolder, position: Int) {
        val item = anggotaList[position]
        with(holder.binding) {
            txtInisial.text = Format.inisial(item.nama)
            txtNama.text = item.nama
            txtNik.text = "NIK ${Format.nik(item.nik)}"
            Format.pasangBadge(txtStatus, item.status)
            txtTanggal.text = teksTanggal(item)

            root.setOnClickListener {
                onItemClick(item)
            }
        }
    }

    override fun getItemCount(): Int = anggotaList.size
}
