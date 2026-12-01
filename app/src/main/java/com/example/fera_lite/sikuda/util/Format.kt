package com.example.fera_lite.sikuda.util

import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.fera_lite.R
import com.example.fera_lite.sikuda.data.AksiAnggota
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Kumpulan fungsi bantu format tampilan (rupiah, tanggal, inisial, badge status)
// supaya penulisan di Activity / Fragment / Adapter tetap seragam.
object Format {

    private val lokal = Locale.forLanguageTag("id-ID")

    // 1300000 -> "Rp 1.300.000"
    fun rupiah(nilai: Long): String {
        val angka = NumberFormat.getNumberInstance(lokal).format(nilai)
        return "Rp $angka"
    }

    // 1250 -> "1.250"
    fun angka(nilai: Int): String = NumberFormat.getNumberInstance(lokal).format(nilai)

    // 1120.5 -> "1.120,5 kg"
    fun kg(nilai: Double): String {
        val format = NumberFormat.getNumberInstance(lokal)
        format.maximumFractionDigits = 2
        return "${format.format(nilai)} kg"
    }

    // millis -> "01/12/2026" (format yang sama dengan DatePicker)
    fun tanggal(millis: Long): String =
        SimpleDateFormat("dd/MM/yyyy", lokal).format(Date(millis))

    // millis -> "1 Des 2026"
    fun tanggalPendek(millis: Long): String =
        SimpleDateFormat("d MMM yyyy", lokal).format(Date(millis))

    // "01/12/2026" -> "1 Des 2026" (jika gagal dibaca, teks asli dikembalikan)
    fun tanggalPendek(teks: String): String {
        val millis = keMillis(teks) ?: return teks
        return tanggalPendek(millis)
    }

    // "01/12/2026" -> millis
    fun keMillis(teks: String): Long? = try {
        SimpleDateFormat("dd/MM/yyyy", lokal).parse(teks)?.time
    } catch (e: Exception) {
        null
    }

    // millis -> "Selasa, 1 Des 2026"
    fun hariTanggal(millis: Long): String =
        SimpleDateFormat("EEEE, d MMM yyyy", lokal).format(Date(millis))

    // "Ahmad Fauzi" -> "AF"
    fun inisial(nama: String): String {
        val kata = nama.trim().split(" ").filter { it.isNotBlank() }
        return when {
            kata.isEmpty() -> "?"
            kata.size == 1 -> kata[0].take(2).uppercase()
            else -> (kata[0].take(1) + kata[1].take(1)).uppercase()
        }
    }

    // "1406041288010003" -> "1406 0412 8801 0003"
    fun nik(nik: String): String = nik.chunked(4).joinToString(" ")

    // Awal hari ini (00:00) dalam millis
    fun awalHariIni(): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    // Awal bulan ini (tanggal 1, 00:00) dalam millis
    fun awalBulanIni(): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = awalHariIni()
        c.set(Calendar.DAY_OF_MONTH, 1)
        return c.timeInMillis
    }

    // Label status yang ditampilkan ke pengguna
    fun labelStatus(status: String): String = when (status) {
        AnggotaEntity.STATUS_MENUNGGU -> "Menunggu"
        AnggotaEntity.STATUS_AKTIF -> "Aktif"
        AnggotaEntity.STATUS_PASIF -> "Pasif"
        AnggotaEntity.STATUS_KELUAR -> "Keluar"
        AnggotaEntity.STATUS_DITOLAK -> "Ditolak"
        else -> status
    }

    // [MATERI P3 - colors.xml] Badge status memakai warna dari colors.xml dan drawable badge
    fun pasangBadge(view: TextView, status: String) {
        val konteks = view.context
        view.text = labelStatus(status)
        when (status) {
            AnggotaEntity.STATUS_AKTIF -> {
                view.setBackgroundResource(R.drawable.bg_badge_hijau)
                view.setTextColor(ContextCompat.getColor(konteks, R.color.hijau_sawit))
            }
            AnggotaEntity.STATUS_MENUNGGU, AnggotaEntity.STATUS_PASIF -> {
                view.setBackgroundResource(R.drawable.bg_badge_kuning)
                view.setTextColor(ContextCompat.getColor(konteks, R.color.emas_minyak))
            }
            else -> {
                view.setBackgroundResource(R.drawable.bg_badge_merah)
                view.setTextColor(ContextCompat.getColor(konteks, R.color.bahaya))
            }
        }
    }

    // Badge hasil evaluasi keaktifan TBS: hijau (aktif), kuning (pasif), merah (belum transaksi)
    fun pasangBadgeEvaluasi(view: TextView, evaluasi: String) {
        val konteks = view.context
        when (evaluasi) {
            AksiAnggota.EVAL_AKTIF -> {
                view.text = "Aktif"
                view.setBackgroundResource(R.drawable.bg_badge_hijau)
                view.setTextColor(ContextCompat.getColor(konteks, R.color.hijau_sawit))
            }
            AksiAnggota.EVAL_PASIF -> {
                view.text = "Pasif 3 bln"
                view.setBackgroundResource(R.drawable.bg_badge_kuning)
                view.setTextColor(ContextCompat.getColor(konteks, R.color.emas_minyak))
            }
            else -> {
                view.text = "Belum transaksi"
                view.setBackgroundResource(R.drawable.bg_badge_merah)
                view.setTextColor(ContextCompat.getColor(konteks, R.color.bahaya))
            }
        }
    }
}
