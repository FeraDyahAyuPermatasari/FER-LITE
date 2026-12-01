package com.example.fera_lite.sikuda.data

import com.example.fera_lite.sikuda.data.entity.AktivitasEntity
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.data.entity.PenggunaEntity
import com.example.fera_lite.sikuda.data.entity.PenjualanTbsEntity
import com.example.fera_lite.sikuda.data.entity.SimpananEntity
import com.example.fera_lite.sikuda.util.Format
import java.util.Calendar

// Data awal saat aplikasi pertama kali dipasang:
// - 1 akun Admin Keanggotaan bawaan (admin / 123)
// - beberapa anggota lama hasil pindahan dari buku manual KUD
// - contoh riwayat penjualan TBS (input dari bagian keuangan) untuk menu Tracking
// Dipanggil sekali dari SplashScreenActivity.
object DataAwal {

    suspend fun isiJikaKosong(db: AppDatabase) {
        if (db.penggunaDao().jumlah() > 0) return

        db.penggunaDao().insert(
            PenggunaEntity(
                nama = "Siti Rahma",
                email = "admin.sikuda@gmail.com",
                username = "admin",
                password = "123"
            )
        )

        // nama, nik, alamat, telepon, bulanLalu (kapan bergabung), status
        val daftar = listOf(
            Contoh("Sri Wahyuni", "1406043372000004", "Jorong Lubuk Karya", "081277880011", 11, AnggotaEntity.STATUS_AKTIF),
            Contoh("Budi Santoso", "1406043378050015", "Jorong Koto Baru", "081277880012", 10, AnggotaEntity.STATUS_AKTIF),
            Contoh("Dewi Lestari", "1406045203020006", "Jorong Lubuk Karya", "081277880013", 8, AnggotaEntity.STATUS_AKTIF),
            Contoh("Fitri Handayani", "1406045505010001", "Jorong Sungai Kambut", "081277880014", 6, AnggotaEntity.STATUS_AKTIF),
            Contoh("Rudi Hartono", "1406041708870005", "Jorong Koto Baru", "081277880015", 4, AnggotaEntity.STATUS_AKTIF),
            Contoh("Joko Susilo", "1406040909800002", "Jorong Sungai Kambut", "081277880016", 2, AnggotaEntity.STATUS_AKTIF),
            Contoh("Nurhayati", "1406044401900002", "Jorong Lubuk Karya", "081277880017", 9, AnggotaEntity.STATUS_PASIF),
            Contoh("Hendra Gunawan", "1406041212850008", "Jorong Koto Baru", "081277880018", 11, AnggotaEntity.STATUS_KELUAR)
        )

        val idAnggota = mutableMapOf<String, Int>()
        daftar.forEachIndexed { i, c ->
            val bergabung = bulanLalu(c.bulanLalu)
            val id = db.anggotaDao().insert(
                AnggotaEntity(
                    nik = c.nik,
                    nama = c.nama,
                    alamat = c.alamat,
                    telepon = c.telepon,
                    tanggalDaftar = Format.tanggal(bergabung),
                    noSurat = "%03d/KUD-LK/LAMA".format(i + 1),
                    status = c.status,
                    tanggalVerifikasi = bergabung,
                    createdAt = bergabung
                )
            ).toInt()
            idAnggota[c.nama] = id

            // Simpanan pokok saat bergabung + simpanan wajib Rp50.000 per bulan
            db.simpananDao().insert(
                SimpananEntity(
                    anggotaId = id, jenis = SimpananEntity.JENIS_POKOK,
                    jumlah = AksiAnggota.SIMPANAN_POKOK_AWAL, tanggal = Format.tanggal(bergabung),
                    keterangan = "Simpanan pokok (data lama)", createdAt = bergabung
                )
            )
            for (b in (c.bulanLalu - 1) downTo 1) {
                if (c.status != AnggotaEntity.STATUS_AKTIF && b < c.bulanLalu - 3) break
                val waktu = bulanLalu(b)
                db.simpananDao().insert(
                    SimpananEntity(
                        anggotaId = id, jenis = SimpananEntity.JENIS_WAJIB,
                        jumlah = 50_000L, tanggal = Format.tanggal(waktu),
                        keterangan = "Simpanan wajib bulanan", createdAt = waktu
                    )
                )
            }
        }

        // Contoh penjualan TBS (beratKg, berapa hari yang lalu)
        val tbs = mapOf(
            "Sri Wahyuni" to listOf(560.5 to 5, 560.47 to 35),
            "Budi Santoso" to listOf(640.2 to 9, 610.0 to 40, 633.31 to 70),
            "Dewi Lestari" to listOf(520.15 to 120, 519.2 to 150),
            "Rudi Hartono" to listOf(480.0 to 14),
            "Nurhayati" to listOf(300.0 to 200)
        )
        tbs.forEach { (nama, riwayat) ->
            val id = idAnggota[nama] ?: return@forEach
            riwayat.forEach { (berat, hari) ->
                db.penjualanTbsDao().insert(
                    PenjualanTbsEntity(anggotaId = id, beratKg = berat, tanggal = hariLalu(hari))
                )
            }
        }

        // Calon anggota yang masih menunggu verifikasi
        val calon = listOf(
            Contoh("Ahmad Fauzi", "1406041288010003", "Jorong Lubuk Karya", "081277886410", 0, AnggotaEntity.STATUS_MENUNGGU),
            Contoh("Siti Aminah", "1406045803000001", "Jorong Koto Baru", "081266551234", 0, AnggotaEntity.STATUS_MENUNGGU)
        )
        calon.forEachIndexed { i, c ->
            val waktu = hariLalu(2 - i)
            db.anggotaDao().insert(
                AnggotaEntity(
                    nik = c.nik, nama = c.nama, alamat = c.alamat, telepon = c.telepon,
                    tanggalDaftar = Format.tanggal(waktu),
                    noSurat = AksiAnggota.nomorSuratBaru(db),
                    createdAt = waktu
                )
            )
            AksiAnggota.catatAktivitas(
                db, AktivitasEntity.JENIS_PENDAFTARAN,
                "Pendaftaran ${c.nama}", "Menunggu verifikasi berkas"
            )
        }
    }

    private data class Contoh(
        val nama: String,
        val nik: String,
        val alamat: String,
        val telepon: String,
        val bulanLalu: Int,
        val status: String
    )

    private fun bulanLalu(jumlah: Int): Long {
        val c = Calendar.getInstance()
        c.add(Calendar.MONTH, -jumlah)
        return c.timeInMillis
    }

    private fun hariLalu(jumlah: Int): Long {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -jumlah)
        return c.timeInMillis
    }
}
