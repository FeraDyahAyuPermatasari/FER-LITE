package com.example.fera_lite.sikuda.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// Pembuat berkas Laporan Data Anggota dalam 3 format:
// - PDF  : paling rapi & siap cetak (direkomendasikan)
// - Excel: .xlsx, cocok jika data ingin diolah / dihitung lagi
// - Word : .docx, cocok jika laporan ingin diedit atau ditambah keterangan
// Berkas disimpan langsung ke folder Download HP.
object EksporLaporan {

    enum class JenisBerkas(val label: String, val ekstensi: String, val mime: String) {
        PDF("PDF", "pdf", "application/pdf"),
        EXCEL("Excel", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
        WORD("Word", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    }

    // Isi laporan yang sama untuk ketiga format
    data class IsiLaporan(
        val judul: String,
        val dicetak: String,
        val filter: String,
        val rekap: List<Pair<String, Int>>,
        val anggota: List<AnggotaEntity>
    )

    private val kepalaTabel = listOf("No", "Nama", "NIK", "No. HP", "Alamat", "Status", "Bergabung")

    private fun barisTabel(no: Int, a: AnggotaEntity) = listOf(
        no.toString(), a.nama, a.nik, a.telepon, a.alamat, Format.labelStatus(a.status), a.tanggalDaftar
    )

    // ===================== SIMPAN KE FOLDER DOWNLOAD =====================
    // Android 10 (API 29) ke atas: MediaStore.Downloads, tanpa izin tambahan
    @RequiresApi(Build.VERSION_CODES.Q)
    fun simpanKeDownload(context: Context, namaFile: String, format: JenisBerkas, isi: IsiLaporan): Uri? {
        val resolver = context.contentResolver
        val nilai = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, namaFile)
            put(MediaStore.Downloads.MIME_TYPE, format.mime)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, nilai) ?: return null
        try {
            resolver.openOutputStream(uri)?.use { tulis(it, format, isi) }
            nilai.clear()
            nilai.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, nilai, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    // Android 7-9: dipakai bersama CreateDocument (pengguna memilih lokasi simpan)
    fun simpanKeUri(context: Context, uri: Uri, format: JenisBerkas, isi: IsiLaporan) {
        context.contentResolver.openOutputStream(uri)?.use { tulis(it, format, isi) }
    }

    fun tulis(keluaran: OutputStream, format: JenisBerkas, isi: IsiLaporan) {
        when (format) {
            JenisBerkas.PDF -> tulisPdf(keluaran, isi)
            JenisBerkas.EXCEL -> tulisExcel(keluaran, isi)
            JenisBerkas.WORD -> tulisWord(keluaran, isi)
        }
    }

    // ============================== PDF ==============================
    private fun tulisPdf(keluaran: OutputStream, isi: IsiLaporan) {
        val dokumen = PdfDocument()
        val lebar = 842   // A4 mendatar (landscape) agar kolom tabel lega
        val tinggi = 595
        val kiri = 36f
        val kanan = lebar - 36f

        val hijau = Color.rgb(30, 100, 56)
        val hijauTua = Color.rgb(18, 61, 36)
        val hijauMuda = Color.rgb(237, 244, 238)
        val abu = Color.rgb(120, 130, 125)

        val pJudul = Paint().apply { isAntiAlias = true; textSize = 18f; typeface = Typeface.DEFAULT_BOLD; color = Color.WHITE }
        val pSub = Paint().apply { isAntiAlias = true; textSize = 10f; color = Color.argb(220, 255, 255, 255) }
        val pTeks = Paint().apply { isAntiAlias = true; textSize = 9.5f; color = hijauTua }
        val pTebal = Paint().apply { isAntiAlias = true; textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD; color = hijauTua }
        val pKepala = Paint().apply { isAntiAlias = true; textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD; color = Color.WHITE }
        val pKecil = Paint().apply { isAntiAlias = true; textSize = 8f; color = abu }
        val pIsi = Paint().apply { style = Paint.Style.FILL }
        val pGaris = Paint().apply { color = Color.rgb(215, 222, 216); strokeWidth = 0.8f }

        // posisi x tiap kolom: No, Nama, NIK, No. HP, Alamat, Status, Bergabung
        val kolom = floatArrayOf(kiri + 6, 70f, 220f, 335f, 430f, 640f, 715f)
        val batasKolom = intArrayOf(4, 26, 18, 15, 36, 10, 12)
        val tinggiBaris = 20f

        var nomorHalaman = 0
        lateinit var halaman: PdfDocument.Page
        var y = 0f

        fun kepalaTabelPdf() {
            val kanvas = halaman.canvas
            pIsi.color = hijau
            kanvas.drawRect(kiri, y, kanan, y + tinggiBaris, pIsi)
            kepalaTabel.forEachIndexed { i, k -> kanvas.drawText(k, kolom[i], y + 13.5f, pKepala) }
            y += tinggiBaris
        }

        fun halamanBaru() {
            if (nomorHalaman > 0) dokumen.finishPage(halaman)
            nomorHalaman++
            halaman = dokumen.startPage(PdfDocument.PageInfo.Builder(lebar, tinggi, nomorHalaman).create())
            val kanvas = halaman.canvas
            if (nomorHalaman == 1) {
                // Pita judul hijau
                pIsi.color = hijauTua
                kanvas.drawRect(0f, 0f, lebar.toFloat(), 78f, pIsi)
                kanvas.drawText(isi.judul, kiri, 34f, pJudul)
                kanvas.drawText("KUD Lubuk Karya · Bidang Organisasi Keanggotaan", kiri, 52f, pSub)
                kanvas.drawText("Dicetak: ${isi.dicetak}   ·   Filter: ${isi.filter}", kiri, 66f, pSub)
                y = 98f
                // Kotak rekap
                val lebarKotak = (kanan - kiri - 8f * (isi.rekap.size - 1)) / isi.rekap.size
                isi.rekap.forEachIndexed { i, (label, nilai) ->
                    val x = kiri + i * (lebarKotak + 8f)
                    pIsi.color = hijauMuda
                    kanvas.drawRoundRect(x, y, x + lebarKotak, y + 42f, 8f, 8f, pIsi)
                    kanvas.drawText(label, x + 10f, y + 15f, pKecil)
                    val pAngka = Paint(pTebal).apply { textSize = 15f; color = hijau }
                    kanvas.drawText(nilai.toString(), x + 10f, y + 34f, pAngka)
                }
                y += 58f
            } else {
                y = 40f
            }
            kepalaTabelPdf()
        }

        halamanBaru()
        isi.anggota.forEachIndexed { index, a ->
            if (y + tinggiBaris > tinggi - 40f) halamanBaru()
            val kanvas = halaman.canvas
            if (index % 2 == 1) {
                pIsi.color = hijauMuda
                kanvas.drawRect(kiri, y, kanan, y + tinggiBaris, pIsi)
            }
            barisTabel(index + 1, a).forEachIndexed { i, teks ->
                val potong = if (teks.length > batasKolom[i]) teks.take(batasKolom[i] - 1) + "…" else teks
                kanvas.drawText(potong, kolom[i], y + 13.5f, if (i == 1) pTebal else pTeks)
            }
            kanvas.drawLine(kiri, y + tinggiBaris, kanan, y + tinggiBaris, pGaris)
            y += tinggiBaris
        }
        if (isi.anggota.isEmpty()) {
            halaman.canvas.drawText("Tidak ada data anggota pada filter ini.", kiri + 6, y + 16f, pTeks)
        }
        dokumen.finishPage(halaman)

        dokumen.writeTo(keluaran)
        dokumen.close()
    }

    // ============================== EXCEL (.xlsx) ==============================
    // Berkas .xlsx adalah kumpulan XML yang di-zip (format Office Open XML)
    private fun tulisExcel(keluaran: OutputStream, isi: IsiLaporan) {
        val baris = StringBuilder()
        var r = 1
        fun sel(kolom: Int, teks: String, gaya: Int) =
            "<c r=\"${namaKolom(kolom)}$r\" s=\"$gaya\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${xml(teks)}</t></is></c>"
        fun angka(kolom: Int, nilai: Int, gaya: Int) =
            "<c r=\"${namaKolom(kolom)}$r\" s=\"$gaya\"><v>$nilai</v></c>"

        // Judul & informasi
        baris.append("<row r=\"$r\" ht=\"26\" customHeight=\"1\">${sel(0, isi.judul, 1)}</row>"); r++
        baris.append("<row r=\"$r\">${sel(0, "KUD Lubuk Karya · Bidang Organisasi Keanggotaan", 5)}</row>"); r++
        baris.append("<row r=\"$r\">${sel(0, "Dicetak: ${isi.dicetak}   ·   Filter: ${isi.filter}", 5)}</row>"); r += 2
        // Rekap
        val rekapSel = StringBuilder()
        isi.rekap.forEachIndexed { i, (label, _) -> rekapSel.append(sel(i, label, 2)) }
        baris.append("<row r=\"$r\">$rekapSel</row>"); r++
        val rekapNilai = StringBuilder()
        isi.rekap.forEachIndexed { i, (_, nilai) -> rekapNilai.append(angka(i, nilai, 3)) }
        baris.append("<row r=\"$r\">$rekapNilai</row>"); r += 2
        // Tabel anggota
        val kepala = StringBuilder()
        kepalaTabel.forEachIndexed { i, k -> kepala.append(sel(i, k, 2)) }
        baris.append("<row r=\"$r\" ht=\"20\" customHeight=\"1\">$kepala</row>")
        val barisKepala = r
        r++
        isi.anggota.forEachIndexed { index, a ->
            val isiBaris = StringBuilder()
            barisTabel(index + 1, a).forEachIndexed { i, teks ->
                if (i == 0) isiBaris.append(angka(i, index + 1, 4)) else isiBaris.append(sel(i, teks, 4))
            }
            baris.append("<row r=\"$r\">$isiBaris</row>")
            r++
        }

        val lebarKolom = listOf(6, 28, 20, 16, 34, 12, 14)
        val cols = lebarKolom.mapIndexed { i, w -> "<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"$w\" customWidth=\"1\"/>" }.joinToString("")
        val terakhir = r - 1
        val sheet = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheetViews><sheetView workbookViewId="0"><pane ySplit="$barisKepala" topLeftCell="A${barisKepala + 1}" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>
<cols>$cols</cols>
<sheetData>$baris</sheetData>
<autoFilter ref="A$barisKepala:G${maxOf(terakhir, barisKepala)}"/>
<mergeCells count="3"><mergeCell ref="A1:G1"/><mergeCell ref="A2:G2"/><mergeCell ref="A3:G3"/></mergeCells>
<pageSetup orientation="landscape" paperSize="9"/>
</worksheet>"""

        val styles = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<fonts count="5">
<font><sz val="11"/><name val="Calibri"/></font>
<font><b/><sz val="16"/><color rgb="FF123D24"/><name val="Calibri"/></font>
<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
<font><b/><sz val="14"/><color rgb="FF1E6438"/><name val="Calibri"/></font>
<font><sz val="10"/><color rgb="FF6B7A70"/><name val="Calibri"/></font>
</fonts>
<fills count="4">
<fill><patternFill patternType="none"/></fill>
<fill><patternFill patternType="gray125"/></fill>
<fill><patternFill patternType="solid"><fgColor rgb="FF1E6438"/><bgColor indexed="64"/></patternFill></fill>
<fill><patternFill patternType="solid"><fgColor rgb="FFEDF4EE"/><bgColor indexed="64"/></patternFill></fill>
</fills>
<borders count="2">
<border><left/><right/><top/><bottom/><diagonal/></border>
<border><left style="thin"><color rgb="FFD7DED8"/></left><right style="thin"><color rgb="FFD7DED8"/></right><top style="thin"><color rgb="FFD7DED8"/></top><bottom style="thin"><color rgb="FFD7DED8"/></bottom><diagonal/></border>
</borders>
<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
<cellXfs count="6">
<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
<xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
<xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
<xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left"/></xf>
<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
<xf numFmtId="0" fontId="4" fillId="0" borderId="0" xfId="0" applyFont="1"/>
</cellXfs>
<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
</styleSheet>"""

        ZipOutputStream(keluaran).use { zip ->
            zip.tambah("[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>""")
            zip.tambah("_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""")
            zip.tambah("xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets><sheet name="Laporan Anggota" sheetId="1" r:id="rId1"/></sheets>
<definedNames><definedName name="_xlnm._FilterDatabase" localSheetId="0" hidden="1">'Laporan Anggota'!${'$'}A${'$'}$barisKepala:${'$'}G${'$'}${maxOf(terakhir, barisKepala)}</definedName></definedNames>
</workbook>""")
            zip.tambah("xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>""")
            zip.tambah("xl/styles.xml", styles)
            zip.tambah("xl/worksheets/sheet1.xml", sheet)
        }
    }

    // ============================== WORD (.docx) ==============================
    private fun tulisWord(keluaran: OutputStream, isi: IsiLaporan) {
        fun paragraf(teks: String, ukuran: Int, tebal: Boolean, warna: String, spasiBawah: Int = 60) =
            "<w:p><w:pPr><w:spacing w:after=\"$spasiBawah\"/></w:pPr><w:r><w:rPr>${if (tebal) "<w:b/>" else ""}" +
                    "<w:color w:val=\"$warna\"/><w:sz w:val=\"$ukuran\"/></w:rPr><w:t xml:space=\"preserve\">${xml(teks)}</w:t></w:r></w:p>"

        fun selTabel(teks: String, lebar: Int, kepala: Boolean, belang: Boolean): String {
            val isiWarna = when {
                kepala -> "<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"1E6438\"/>"
                belang -> "<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"EDF4EE\"/>"
                else -> ""
            }
            val gaya = if (kepala) "<w:b/><w:color w:val=\"FFFFFF\"/>" else "<w:color w:val=\"123D24\"/>"
            return "<w:tc><w:tcPr><w:tcW w:w=\"$lebar\" w:type=\"dxa\"/>$isiWarna<w:vAlign w:val=\"center\"/></w:tcPr>" +
                    "<w:p><w:pPr><w:spacing w:before=\"40\" w:after=\"40\"/></w:pPr><w:r><w:rPr>$gaya<w:sz w:val=\"18\"/></w:rPr>" +
                    "<w:t xml:space=\"preserve\">${xml(teks)}</w:t></w:r></w:p></w:tc>"
        }

        val lebarKolom = listOf(600, 2600, 2100, 1700, 3400, 1200, 1500)   // total ±13.100 dxa (A4 landscape)
        val tabel = StringBuilder()
        tabel.append("<w:tbl><w:tblPr><w:tblW w:w=\"0\" w:type=\"auto\"/>")
        tabel.append("<w:tblBorders>")
        listOf("top", "left", "bottom", "right", "insideH", "insideV").forEach {
            tabel.append("<w:$it w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"D7DED8\"/>")
        }
        tabel.append("</w:tblBorders><w:tblCellMar><w:left w:w=\"80\" w:type=\"dxa\"/><w:right w:w=\"80\" w:type=\"dxa\"/></w:tblCellMar></w:tblPr>")
        tabel.append("<w:tblGrid>${lebarKolom.joinToString("") { "<w:gridCol w:w=\"$it\"/>" }}</w:tblGrid>")
        tabel.append("<w:tr><w:trPr><w:tblHeader/></w:trPr>")
        kepalaTabel.forEachIndexed { i, k -> tabel.append(selTabel(k, lebarKolom[i], kepala = true, belang = false)) }
        tabel.append("</w:tr>")
        isi.anggota.forEachIndexed { index, a ->
            tabel.append("<w:tr>")
            barisTabel(index + 1, a).forEachIndexed { i, teks ->
                tabel.append(selTabel(teks, lebarKolom[i], kepala = false, belang = index % 2 == 1))
            }
            tabel.append("</w:tr>")
        }
        tabel.append("</w:tbl>")

        val rekap = isi.rekap.joinToString("   ·   ") { "${it.first}: ${it.second}" }
        val dokumen = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
<w:body>
${paragraf(isi.judul, 36, true, "123D24", 40)}
${paragraf("KUD Lubuk Karya · Bidang Organisasi Keanggotaan", 20, false, "6B7A70", 20)}
${paragraf("Dicetak: ${isi.dicetak}   ·   Filter: ${isi.filter}", 20, false, "6B7A70", 160)}
${paragraf(rekap, 22, true, "1E6438", 200)}
$tabel
${paragraf(if (isi.anggota.isEmpty()) "Tidak ada data anggota pada filter ini." else "", 18, false, "6B7A70")}
<w:sectPr><w:pgSz w:w="16838" w:h="11906" w:orient="landscape"/><w:pgMar w:top="1000" w:right="1000" w:bottom="1000" w:left="1000" w:header="500" w:footer="500" w:gutter="0"/></w:sectPr>
</w:body>
</w:document>"""

        ZipOutputStream(keluaran).use { zip ->
            zip.tambah("[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>""")
            zip.tambah("_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>""")
            zip.tambah("word/document.xml", dokumen)
        }
    }

    // ============================== BANTUAN ==============================
    private fun ZipOutputStream.tambah(nama: String, isi: String) {
        putNextEntry(ZipEntry(nama))
        write(isi.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    // 0 -> A, 1 -> B, ...
    private fun namaKolom(index: Int): String = ('A' + index).toString()

    // Karakter khusus XML harus di-escape agar berkas tidak rusak
    private fun xml(teks: String): String = teks
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
