package com.example.fera_lite.sikuda.anggota.simpanan

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.fera_lite.databinding.ItemSaldoSimpananBinding
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.util.Format

// [MATERI P11 - RECYCLERVIEW] Adapter saldo simpanan per anggota
class SaldoAdapter(
    private val saldoList: List<SaldoModel>,
    private val onItemClick: (SaldoModel) -> Unit
) : RecyclerView.Adapter<SaldoAdapter.SaldoViewHolder>() {

    // [MATERI P3 - VIEWBINDING] akses view item tanpa findViewById
    inner class SaldoViewHolder(val binding: ItemSaldoSimpananBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SaldoViewHolder {
        val binding = ItemSaldoSimpananBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SaldoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SaldoViewHolder, position: Int) {
        val item = saldoList[position]
        with(holder.binding) {
            txtInisial.text = Format.inisial(item.anggota.nama)
            txtNama.text = item.anggota.nama
            txtRincian.text = "Pokok ${Format.rupiah(item.pokok)} · Wajib ${Format.rupiah(item.wajib)}"
            txtSaldo.text = Format.rupiah(item.saldo)
            txtStatus.text = if (item.anggota.status == AnggotaEntity.STATUS_PASIF) "Saldo · Pasif" else "Saldo"

            root.setOnClickListener {
                onItemClick(item)
            }
        }
    }

    override fun getItemCount(): Int = saldoList.size
}
