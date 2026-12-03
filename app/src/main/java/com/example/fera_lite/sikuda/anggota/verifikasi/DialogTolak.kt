package com.example.fera_lite.sikuda.anggota.verifikasi

import android.content.Context
import android.content.DialogInterface
import android.view.LayoutInflater
import com.example.fera_lite.databinding.DialogAlasanTolakBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

// [MATERI P4 - ALERTDIALOG] Dialog Tolak pengajuan dengan kolom alasan.
// Dipakai dari daftar verifikasi maupun halaman detail.
// Dialog tidak tertutup selama alasan masih kosong.
object DialogTolak {

    fun tampilkan(context: Context, namaPemohon: String, onSimpan: (String) -> Unit) {
        // [MATERI P3 - VIEWBINDING] akses view item tanpa findViewById
        val binding = DialogAlasanTolakBinding.inflate(LayoutInflater.from(context))

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle("Tolak pengajuan?")
            .setMessage("Pengajuan $namaPemohon akan ditolak. Tuliskan alasan penolakan.")
            .setView(binding.root)
            .setNegativeButton("Batal") { d, _ -> d.dismiss() }
            .setPositiveButton("Tolak", null)
            .show()

        // Tombol "Tolak" diatur manual agar bisa memvalidasi alasan terlebih dahulu
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val alasan = binding.inputAlasan.text?.toString().orEmpty().trim()
            if (alasan.isEmpty()) {
                binding.layoutAlasan.error = "Alasan penolakan wajib diisi"
            } else {
                onSimpan(alasan)
                dialog.dismiss()
            }
        }
    }
}
