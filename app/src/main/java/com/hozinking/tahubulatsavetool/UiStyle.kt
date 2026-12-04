package com.hozinking.tahubulatsavetool

import android.content.DialogInterface
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Gaya UI bersama (push94).
 *
 * TOMBOL MEMBULAT (perintah Kas 3 Des 19:58 WIB + keluhan
 * 21:28 "kok masih kotak tombol nya!"): SATU gaya tombol
 * untuk seluruh aplikasi — sudut agak membulat, radius
 * sedang [BUTTON_RADIUS_DP] dp. Diterapkan dengan menelusuri
 * drawable latar tombol yang SUDAH ada (bawaan tema / salinan
 * antar-tombol yang dipakai helper grup) lalu menyetel radius
 * sudut pada GradientDrawable di dalamnya (termasuk yang
 * terbungkus StateList/Ripple/Inset/Layer), jadi WARNA dan
 * keadaan tekan tombol tidak berubah — hanya sudutnya.
 * Drawable yang tidak memuat GradientDrawable (mis. warna
 * polos ColorDrawable) dibungkus GradientDrawable berwarna
 * sama. Pemanggil: [applyRoundedButtons] atas pohon view
 * activity sesudah semua tombol dibangun, [roundButton]
 * untuk tombol yang dibuat belakangan (baris RecyclerView,
 * tombol dialog).
 *
 * [replaceWithRecyclerView]: daftar lama (ListView di
 * MainActivity, ScrollView+LinearLayout di DetailActivity)
 * diganti RecyclerView saat runtime TANPA mengubah layout
 * XML — view lama dilepas dari induknya dan RecyclerView
 * menempati posisi + LayoutParams + id yang sama.
 *
 * TOMBOL AKSI DIALOG (push101): [styleDialogButtons] —
 * isian hijau identitas + teks gelap tebal untuk tombol
 * aksi popup, menggantikan teks hijau-gelap borderless
 * bawaan tema yang susah dibaca di atas latar gelap.
 */
object UiStyle {

    /** Radius sudut tombol bersama (dp). */
    const val BUTTON_RADIUS_DP = 12

    private fun dp(view: View, v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(),
        view.resources.displayMetrics,
    ).toInt()

    /** Bulatkan sudut satu tombol (aman dipanggil berulang). */
    fun roundButton(button: Button) {
        val radius = dp(button, BUTTON_RADIUS_DP).toFloat()
        val bg = button.background ?: return
        button.background = roundDrawable(bg.mutate(), radius)
    }

    /** Bulatkan sudut SEMUA tombol di bawah [root]. */
    fun applyRoundedButtons(root: View) {
        if (root is Button) roundButton(root)
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                applyRoundedButtons(root.getChildAt(i))
            }
        }
    }

    // ===== Tombol aksi dialog (push101) =====
    //
    // Perintah Kas 4 Des 13:13 WIB (tangkapan layar
    // beranotasi): tombol aksi popup — mis. "EKSTRAK
    // SEMUA" / "TUTUP" di dialog daftar entri PUBG —
    // tampil sebagai teks hijau GELAP di atas latar
    // dialog gelap (gaya borderless bawaan tema untuk
    // tombol dialog), kontrasnya rendah dan susah
    // dibaca. Perbaikannya SATU gaya bersama di sini:
    // tombol aksi dialog diisi hijau identitas aplikasi
    // dengan teks nyaris hitam tebal — pasangan yang
    // sama persis dengan tombol layar utama (isian
    // hijau terang + teks gelap), jadi jelas terbaca
    // dan konsisten "untuk semuanya".

    /** Teks tombol dialog: nyaris hitam, seperti teks tombol layar utama. */
    private val DIALOG_TEXT = Color.rgb(0xFF, 0xFF, 0xFF)

    /** Teks tombol dialog saat nonaktif (putih redup, tetap terbaca). */
    private val DIALOG_TEXT_DISABLED = Color.rgb(0xE0, 0xE0, 0xE0)

    /** Hijau identitas aplikasi untuk isian tombol dialog. */
    private val DIALOG_GREEN_FALLBACK = Color.rgb(0x4C, 0xAF, 0x50)

    /**
     * Hijau isian tombol dialog: hijau identitas tetap,
     * BUKAN colorPrimary tema. Terbukti di perangkat Kas
     * (tangkapan layar 4 Des 15:48–15:49 WIB): colorPrimary
     * tema berjalan terpecahkan menjadi hijau sangat gelap,
     * sehingga tombol tampil nyaris hitam dan teks gelap di
     * atasnya tidak terbaca. Tombol layar utama dan chip
     * memakai hijau identitas ini, jadi dialog sekarang
     * menyamakan diri dengan mereka.
     */
    private fun dialogGreen(view: View): Int = DIALOG_GREEN_FALLBACK

    /** Gelapkan warna sebesar faktor (0..1) untuk keadaan lain. */
    private fun shade(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255),
    )

    private fun dialogFill(color: Int, radius: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(color)
        }

    /**
     * Beri gaya jelas pada SATU tombol aksi dialog:
     * isian hijau bersudut membulat (radius bersama
     * [BUTTON_RADIUS_DP]) dengan keadaan tertekan
     * lebih gelap dan keadaan nonaktif lebih redup,
     * teks putih tebal, bantalan mendatar
     * minimal 16dp. MURNI perlakuan visual — label,
     * handler, dan perilaku tombol tidak berubah.
     */
    fun styleDialogButton(button: Button) {
        val radius = dp(button, BUTTON_RADIUS_DP).toFloat()
        val base = dialogGreen(button)
        val bg = StateListDrawable()
        bg.addState(
            intArrayOf(android.R.attr.state_pressed),
            dialogFill(shade(base, 0.76f), radius),
        )
        bg.addState(
            intArrayOf(-android.R.attr.state_enabled),
            dialogFill(shade(base, 0.55f), radius),
        )
        bg.addState(intArrayOf(), dialogFill(base, radius))
        button.background = bg
        button.setTextColor(
            ColorStateList(
                arrayOf(
                    intArrayOf(-android.R.attr.state_enabled),
                    intArrayOf(),
                ),
                intArrayOf(DIALOG_TEXT_DISABLED, DIALOG_TEXT),
            ),
        )
        button.setTypeface(button.typeface, Typeface.BOLD)
        val minPadH = dp(button, 16)
        if (button.paddingLeft < minPadH || button.paddingRight < minPadH) {
            button.setPadding(
                maxOf(button.paddingLeft, minPadH),
                button.paddingTop,
                maxOf(button.paddingRight, minPadH),
                button.paddingBottom,
            )
        }
    }

    /**
     * Terapkan [styleDialogButton] ke semua tombol
     * aksi (positif/negatif/netral) yang dimiliki
     * dialog ini. Panggil SESUDAH dialog tampil —
     * tombol dialog baru ada saat itu. Aman untuk
     * dialog tanpa tombol dan aman dipanggil ulang.
     */
    fun styleDialogButtons(dialog: AlertDialog) {
        for (which in intArrayOf(
            DialogInterface.BUTTON_POSITIVE,
            DialogInterface.BUTTON_NEGATIVE,
            DialogInterface.BUTTON_NEUTRAL,
        )) {
            try {
                dialog.getButton(which)?.let { styleDialogButton(it) }
            } catch (e: Exception) {
                // Tombol yang tidak dirender dilewati.
            }
        }
    }

    private fun roundDrawable(d: Drawable, radius: Float): Drawable {
        when (d) {
            is GradientDrawable -> d.cornerRadius = radius
            is ColorDrawable -> {
                return GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radius
                    setColor(d.color)
                }
            }
            is StateListDrawable -> {
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    for (i in 0 until d.stateCount) {
                        d.getStateDrawable(i)?.let {
                            roundDrawable(it, radius)
                        }
                    }
                } else {
                    // API < 29 tidak membuka daftar state ke
                    // publik: bulatkan drawable keadaan aktif
                    // saja (usaha terbaik; warna/keadaan lain
                    // tidak berubah).
                    (d.current as? GradientDrawable)?.cornerRadius =
                        radius
                }
            }
            is RippleDrawable -> {
                for (i in 0 until d.numberOfLayers) {
                    d.getDrawable(i)?.let { roundDrawable(it, radius) }
                }
            }
            is InsetDrawable -> {
                d.drawable?.let { roundDrawable(it, radius) }
            }
            is LayerDrawable -> {
                for (i in 0 until d.numberOfLayers) {
                    d.getDrawable(i)?.let { roundDrawable(it, radius) }
                }
            }
            else -> Unit
        }
        return d
    }

    /**
     * Ganti [old] (ListView/ScrollView dari layout XML) dengan
     * RecyclerView ber-LinearLayoutManager vertikal pada posisi
     * yang sama di induknya, mewarisi LayoutParams dan id.
     * Mengembalikan RecyclerView baru; [old] sendiri bila induk
     * tidak ditemukan (tidak pernah terjadi untuk layout app).
     */
    fun replaceWithRecyclerView(old: View): RecyclerView {
        val parent = old.parent as? ViewGroup ?: run {
            val rv = RecyclerView(old.context)
            rv.layoutManager = LinearLayoutManager(old.context)
            return rv
        }
        val index = parent.indexOfChild(old)
        val lp = old.layoutParams
        parent.removeView(old)
        val rv = RecyclerView(old.context)
        rv.id = old.id
        rv.layoutParams = lp
        rv.layoutManager = LinearLayoutManager(old.context)
        rv.isVerticalScrollBarEnabled = true
        parent.addView(rv, index)
        return rv
    }
}
