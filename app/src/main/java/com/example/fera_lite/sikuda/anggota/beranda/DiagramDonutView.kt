package com.example.fera_lite.sikuda.anggota.beranda

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.fera_lite.R

// Diagram donat komposisi status anggota (Aktif / Pasif / Keluar).
// Digambar sendiri dengan Canvas: setiap bagian lingkaran sebanding dengan jumlah anggotanya,
// dan di tengahnya ditulis total anggota.
class DiagramDonutView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private fun sp(nilai: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, nilai, resources.displayMetrics)

    private val tebal = 16 * resources.displayMetrics.density
    private val kotak = RectF()
    private var bagian: List<Pair<Int, Int>> = emptyList()   // (jumlah, warna)
    private var total = 0

    private val catLatar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = tebal
        color = ContextCompat.getColor(context, R.color.garis)
    }
    private val catBagian = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = tebal
    }
    private val catAngka = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = sp(22f)
        color = ContextCompat.getColor(context, R.color.teks_utama)
        typeface = ResourcesCompat.getFont(context, R.font.poppins_bold)
    }
    private val catLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = sp(10f)
        color = ContextCompat.getColor(context, R.color.teks_muted)
        typeface = ResourcesCompat.getFont(context, R.font.poppins_regular)
    }

    // Dipanggil dari BerandaFragment setelah data Room dimuat
    fun aturData(data: List<Pair<Int, Int>>) {
        bagian = data
        total = data.sumOf { it.first }
        contentDescription = "Komposisi anggota, total $total"
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sisi = minOf(width, height).toFloat()
        val kiri = (width - sisi) / 2f + tebal / 2f
        val atas = (height - sisi) / 2f + tebal / 2f
        kotak.set(kiri, atas, kiri + sisi - tebal, atas + sisi - tebal)

        // Lingkaran abu-abu sebagai dasar
        canvas.drawOval(kotak, catLatar)

        // Bagian berwarna sesuai jumlah anggota tiap status
        if (total > 0) {
            var sudutMulai = -90f
            bagian.forEach { (jumlah, warna) ->
                if (jumlah > 0) {
                    val sapuan = 360f * jumlah / total
                    catBagian.color = warna
                    canvas.drawArc(kotak, sudutMulai, sapuan, false, catBagian)
                    sudutMulai += sapuan
                }
            }
        }

        // Total anggota di tengah
        val cx = width / 2f
        val cy = height / 2f
        canvas.drawText(total.toString(), cx, cy + catAngka.textSize * 0.25f, catAngka)
        canvas.drawText("anggota", cx, cy + catAngka.textSize * 0.25f + catLabel.textSize * 1.4f, catLabel)
    }
}
