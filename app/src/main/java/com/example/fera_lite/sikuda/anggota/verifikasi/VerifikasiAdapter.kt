package com.example.fera_lite.sikuda.anggota.verifikasi

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ItemVerifikasiBinding
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.util.Format

// [MATERI P11 - RECYCLERVIEW] Adapter kartu pengajuan pada Antrian Verifikasi.
// Dua aksi dikirim dari fragment: onTinjau (buka detail) dan onTolak (dialog alasan).
class VerifikasiAdapter(
    private val pengajuanList: List<AnggotaEntity>,
    private val onTinjau: (AnggotaEntity) -> Unit,
    private val onTolak: (AnggotaEntity) -> Unit
) : RecyclerView.Adapter<VerifikasiAdapter.VerifikasiViewHolder>() {

    // [MATERI P3 - VIEWBINDING] akses view item tanpa findViewById
    inner class VerifikasiViewHolder(val binding: ItemVerifikasiBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VerifikasiViewHolder {
        val binding = ItemVerifikasiBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VerifikasiViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VerifikasiViewHolder, position: Int) {
        val item = pengajuanList[position]
        with(holder.binding) {
            txtInisial.text = Format.inisial(item.nama)
            txtNama.text = item.nama
            Format.pasangBadge(txtStatus, item.status)

            val menunggu = item.status == AnggotaEntity.STATUS_MENUNGGU
            txtTanggal.text = if (menunggu || item.tanggalVerifikasi == 0L) {
                "Diajukan ${Format.tanggalPendek(item.tanggalDaftar)}"
            } else {
                "Diverifikasi ${Format.tanggalPendek(item.tanggalVerifikasi)}"
            }

            tandaiBerkas(txtBerkasKtp, "KTP", item.ktpUri)
            tandaiBerkas(txtBerkasKk, "KK", item.kkUri)
            tandaiBerkas(txtBerkasSurat, "Surat", item.suratUri)

            if (item.status == AnggotaEntity.STATUS_DITOLAK && item.alasanTolak.isNotEmpty()) {
                txtAlasan.visibility = View.VISIBLE
                txtAlasan.text = "Alasan: ${item.alasanTolak}"
            } else {
                txtAlasan.visibility = View.GONE
            }

            wadahTombol.visibility = if (menunggu) View.VISIBLE else View.GONE
            btnTinjau.setOnClickListener { onTinjau(item) }
            btnTolak.setOnClickListener { onTolak(item) }
            root.setOnClickListener { onTinjau(item) }
        }
    }

    // Berkas ada -> badge hijau "✓", berkas kosong -> badge merah "✕"
    private fun tandaiBerkas(view: TextView, label: String, uri: String) {
        val konteks = view.context
        if (uri.isNotEmpty()) {
            view.text = "✓ $label"
            view.setBackgroundResource(R.drawable.bg_badge_hijau)
            view.setTextColor(ContextCompat.getColor(konteks, R.color.hijau_sawit))
        } else {
            view.text = "✕ $label"
            view.setBackgroundResource(R.drawable.bg_badge_merah)
            view.setTextColor(ContextCompat.getColor(konteks, R.color.bahaya))
        }
    }

    override fun getItemCount(): Int = pengajuanList.size
}
