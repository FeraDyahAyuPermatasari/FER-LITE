package com.example.fera_lite.sikuda.anggota.beranda

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ItemAktivitasBinding
import com.example.fera_lite.sikuda.data.entity.AktivitasEntity
import com.example.fera_lite.sikuda.util.Format

// [MATERI P11 - RECYCLERVIEW] Adapter "Aktivitas terbaru" di Beranda.
// Ikon dan warna disesuaikan dengan jenis aktivitas.
class AktivitasAdapter(
    private val aktivitasList: List<AktivitasEntity>
) : RecyclerView.Adapter<AktivitasAdapter.AktivitasViewHolder>() {

    // [MATERI P3 - VIEWBINDING] akses view item tanpa findViewById
    inner class AktivitasViewHolder(val binding: ItemAktivitasBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AktivitasViewHolder {
        val binding = ItemAktivitasBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AktivitasViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AktivitasViewHolder, position: Int) {
        val item = aktivitasList[position]
        val konteks = holder.itemView.context
        with(holder.binding) {
            txtJudul.text = item.judul
            txtKeterangan.text = item.keterangan
            txtWaktu.text = Format.tanggalPendek(item.createdAt)

            val (ikon, latar, warna) = when (item.jenis) {
                AktivitasEntity.JENIS_PENDAFTARAN -> Triple(R.drawable.ic_user_plus, R.drawable.bg_ikon_oranye, R.color.oranye_tandan)
                AktivitasEntity.JENIS_VERIFIKASI -> Triple(R.drawable.ic_check, R.drawable.bg_ikon_hijau, R.color.hijau_sawit)
                AktivitasEntity.JENIS_SIMPANAN -> Triple(R.drawable.ic_wallet, R.drawable.bg_ikon_emas, R.color.emas_minyak)
                else -> Triple(R.drawable.ic_edit, R.drawable.bg_ikon_hijau, R.color.hijau_sawit)
            }
            imgIkon.setImageResource(ikon)
            imgIkon.setColorFilter(ContextCompat.getColor(konteks, warna))
            wadahIkon.setBackgroundResource(latar)
        }
    }

    override fun getItemCount(): Int = aktivitasList.size
}
