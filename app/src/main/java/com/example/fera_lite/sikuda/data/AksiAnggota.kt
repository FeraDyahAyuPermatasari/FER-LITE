package com.example.fera_lite.sikuda.data

import com.example.fera_lite.sikuda.data.entity.AktivitasEntity
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.data.entity.SimpananEntity
import com.example.fera_lite.sikuda.util.Format
import java.util.Calendar

// Aturan kerja Admin Keanggotaan yang dipakai di beberapa halaman sekaligus
// (verifikasi, simpanan, hapus anggota, nomor surat). Semua fungsi memakai
// suspend agar dipanggil dari lifecycleScope.launch (Materi P13).
object AksiAnggota {

    const val SIMPANAN_POKOK_AWAL = 100_000L

    // Hasil evaluasi keaktifan anggota berdasarkan penjualan TBS (SKPL UC07)
    const val EVAL_AKTIF = "Aktif"
    const val EVAL_PASIF = "Pasif (3 Bulan Tidak Transaksi)"
    const val EVAL_BELUM = "Belum Ada Transaksi"

    // Aktif  : ada penjualan TBS dalam 3 bulan terakhir
    // Pasif  : pernah menjual TBS, tetapi transaksi terakhir lebih dari 3 bulan lalu
    // Belum  : belum pernah menjual TBS sama sekali
    fun evaluasiKeaktifan(transaksiTerakhir: Long?): String {
        if (transaksiTerakhir == null) return EVAL_BELUM
        val batas = Calendar.getInstance()
        batas.add(Calendar.MONTH, -3)
        return if (transaksiTerakhir >= batas.timeInMillis) EVAL_AKTIF else EVAL_PASIF
    }

    suspend fun catatAktivitas(db: AppDatabase, jenis: String, judul: String, keterangan: String) {
        db.aktivitasDao().insert(
            AktivitasEntity(jenis = jenis, judul = judul, keterangan = keterangan)
        )
    }

    // Verifikasi diterima: status -> AKTIF, catat tanggal verifikasi,
    // lalu otomatis membuat 1 transaksi Simpanan Pokok Rp100.000
    suspend fun terima(db: AppDatabase, anggota: AnggotaEntity) {
        val sekarang = System.currentTimeMillis()
        db.anggotaDao().update(
            anggota.copy(
                status = AnggotaEntity.STATUS_AKTIF,
                alasanTolak = "",
                tanggalVerifikasi = sekarang
            )
        )
        db.simpananDao().insert(
            SimpananEntity(
                anggotaId = anggota.id,
                jenis = SimpananEntity.JENIS_POKOK,
                jumlah = SIMPANAN_POKOK_AWAL,
                tanggal = Format.tanggal(sekarang),
                keterangan = "Simpanan Pokok Anggota Baru (Otomatis)"
            )
        )
        catatAktivitas(
            db, AktivitasEntity.JENIS_VERIFIKASI,
            "${anggota.nama} diterima",
            "Menjadi anggota aktif · simpanan pokok Rp100.000 tercatat"
        )
    }

    // Verifikasi ditolak: status -> DITOLAK dan alasan penolakan disimpan
    suspend fun tolak(db: AppDatabase, anggota: AnggotaEntity, alasan: String) {
        db.anggotaDao().update(
            anggota.copy(
                status = AnggotaEntity.STATUS_DITOLAK,
                alasanTolak = alasan,
                tanggalVerifikasi = System.currentTimeMillis()
            )
        )
        catatAktivitas(db, AktivitasEntity.JENIS_VERIFIKASI, "${anggota.nama} ditolak", alasan)
    }

    // Saldo = total pokok + total wajib - total pengambilan
    suspend fun saldo(db: AppDatabase, anggotaId: Int): Long {
        val dao = db.simpananDao()
        val pokok = dao.totalJenisAnggota(anggotaId, SimpananEntity.JENIS_POKOK) ?: 0L
        val wajib = dao.totalJenisAnggota(anggotaId, SimpananEntity.JENIS_WAJIB) ?: 0L
        val ambil = dao.totalJenisAnggota(anggotaId, SimpananEntity.JENIS_PENGAMBILAN) ?: 0L
        return pokok + wajib - ambil
    }

    // Anggota hanya boleh dihapus jika belum memiliki transaksi simpanan maupun penjualan TBS
    suspend fun bisaDihapus(db: AppDatabase, anggotaId: Int): Boolean {
        val simpanan = db.simpananDao().jumlahTransaksi(anggotaId)
        val tbs = db.penjualanTbsDao().jumlahTransaksi(anggotaId)
        return simpanan == 0 && tbs == 0
    }

    // Nomor surat permohonan otomatis, contoh: 007/KUD-LK/XII/2026
    suspend fun nomorSuratBaru(db: AppDatabase): String {
        val c = Calendar.getInstance()
        val awalTahun = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val urutan = db.anggotaDao().hitungPengajuanSejak(awalTahun) + 1
        val romawi = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII")
        val bulan = romawi[c.get(Calendar.MONTH)]
        return "%03d/KUD-LK/%s/%d".format(urutan, bulan, c.get(Calendar.YEAR))
    }
}
