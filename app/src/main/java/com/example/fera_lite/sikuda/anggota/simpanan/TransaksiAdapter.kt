package com.example.fera_lite.sikuda.anggota.simpanan

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ItemTransaksiSimpananBinding
import com.example.fera_lite.sikuda.data.entity.SimpananEntity
import com.example.fera_lite.sikuda.util.Format

// [MATERI P11 - RECYCLERVIEW] Adapter riwayat transaksi simpanan.
// Setoran (pokok/wajib) tampil hijau dengan tanda +, pengambilan tampil merah dengan tanda -.
class TransaksiAdapter(
    private val transaksiList: List<SimpananEntity>,
    private val onItemClick: (SimpananEntity) -> Unit
) : RecyclerView.Adapter<TransaksiAdapter.TransaksiViewHolder>() {

    // [MATERI P3 - VIEWBINDING] akses view item tanpa findViewById
    inner class TransaksiViewHolder(val binding: ItemTransaksiSimpananBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransaksiViewHolder {
        val binding = ItemTransaksiSimpananBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TransaksiViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TransaksiViewHolder, position: Int) {
        val item = transaksiList[position]
        val konteks = holder.itemView.context
        with(holder.binding) {
            val ambil = item.jenis == SimpananEntity.JENIS_PENGAMBILAN
            val labelJenis = when (item.jenis) {
                SimpananEntity.JENIS_POKOK -> "Pokok"
                SimpananEntity.JENIS_WAJIB -> "Wajib"
                else -> "Pengambilan"
            }
            txtKeterangan.text = item.keterangan
            txtTanggal.text = "$labelJenis · ${Format.tanggalPendek(item.tanggal)}"

            val warna = ContextCompat.getColor(konteks, if (ambil) R.color.bahaya else R.color.hijau_sawit)
            txtJumlah.text = (if (ambil) "-" else "+") + Format.rupiah(item.jumlah)
            txtJumlah.setTextColor(warna)
            imgIkon.setImageResource(if (ambil) R.drawable.ic_arrow_up else R.drawable.ic_arrow_down)
            imgIkon.setColorFilter(warna)
            wadahIkon.setBackgroundResource(if (ambil) R.drawable.bg_ikon_merah else R.drawable.bg_ikon_hijau)

            root.setOnClickListener {
                onItemClick(item)
            }
        }
    }

    override fun getItemCount(): Int = transaksiList.size
}
