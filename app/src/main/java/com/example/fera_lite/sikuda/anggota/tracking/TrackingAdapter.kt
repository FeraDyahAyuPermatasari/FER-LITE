package com.example.fera_lite.sikuda.anggota.tracking

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.fera_lite.databinding.ItemTrackingBinding
import com.example.fera_lite.sikuda.util.Format

// [MATERI P11 - RECYCLERVIEW] Adapter evaluasi keaktifan anggota
class TrackingAdapter(
    private val trackingList: List<TrackingModel>,
    private val onItemClick: (TrackingModel) -> Unit
) : RecyclerView.Adapter<TrackingAdapter.TrackingViewHolder>() {

    // [MATERI P3 - VIEWBINDING] akses view item tanpa findViewById
    inner class TrackingViewHolder(val binding: ItemTrackingBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrackingViewHolder {
        val binding = ItemTrackingBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TrackingViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TrackingViewHolder, position: Int) {
        val item = trackingList[position]
        with(holder.binding) {
            txtInisial.text = Format.inisial(item.anggota.nama)
            txtNama.text = item.anggota.nama
            txtTerakhir.text = if (item.transaksiTerakhir != null) {
                "Terakhir ${Format.tanggalPendek(item.transaksiTerakhir)}"
            } else {
                "Belum pernah menjual TBS"
            }
            txtTotalKg.text = Format.kg(item.totalKg)
            Format.pasangBadgeEvaluasi(txtEvaluasi, item.evaluasi)

            root.setOnClickListener {
                onItemClick(item)
            }
        }
    }

    override fun getItemCount(): Int = trackingList.size
}
