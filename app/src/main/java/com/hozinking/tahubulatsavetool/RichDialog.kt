package com.hozinking.tahubulatsavetool

import android.content.DialogInterface
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.method.LinkMovementMethod
import android.text.util.Linkify
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

/**
 * Dialog kaya bersama (v1.64.0, perintah Kas 3 Des
 * 18:56 WIB dari screenshot dialog peringatan Cooking
 * Fever di HP-nya): presentasi pengganti untuk dialog
 * informasional/peringatan BERTULISAN PANJANG yang
 * sebelumnya memakai AlertDialog polos — teks panjang
 * memenuhi layar, tidak bisa digeser, dan URL di
 * dalamnya mati. Isi dialog ini:
 *
 * - Ikon aplikasi (ikon launcher yang terpasang di
 *  perangkat, diambil lewat PackageManager) di sisi
 *  judul.
 * - Pesan di dalam ScrollView yang tingginya dibatasi
 *  sekitar 65% tinggi layar, jadi tombol dialog selalu
 *  terlihat dan teks selebihnya bisa di-scroll.
 * - Pesan memakai Linkify.WEB_URLS +
 *  LinkMovementMethod: URL http/https di dalam teks
 *  bisa diklik dan membuka browser.
 * - Tombol positif/negatif/netral persis seperti dialog
 *  asal (label + handler yang sama); fungsi ini murni
 *  PRESENTASI — logika pemanggil tidak berubah.
 *
 * Dialog pendek (konfirmasi satu-dua kalimat), dialog
 * masukan teks, dan dialog pemilih SENGAJA tidak lewat
 * sini; mereka tetap AlertDialog biasa.
 */
object RichDialog {

    /**
     * Kunci dialog terhadap pembatalan dari luar
     * (push96, keluhan Kas 4 Des 00:26 WIB — isian
     * dialog hilang karena tersentuh area luar): dialog
     * hanya bisa ditutup lewat tombolnya. Jalur terpusat
     * untuk SEMUA dialog isian/keputusan di aplikasi.
     */
    fun lock(dialog: AlertDialog): AlertDialog {
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        return dialog
    }

    /** Varian [lock] untuk rantai Builder.show. */
    fun showLocked(builder: AlertDialog.Builder): AlertDialog {
        val dialog = builder.create()
        // Gaya tombol aksi bersama (push101): diterapkan
        // saat dialog tampil lewat onShow yang dipasang
        // di sini. Pemanggil yang memasang onShow-nya
        // sendiri sesudah ini akan menimpanya (pemanggil
        // saat ini tidak ada yang melakukannya).
        dialog.setOnShowListener {
            try {
                UiStyle.styleDialogButtons(dialog)
            } catch (e: Exception) {
                // Gaya tombol gagal tidak fatal.
            }
        }
        lock(dialog)
        dialog.show()
        return dialog
    }

    /**
     * Tampilkan dialog kaya dan kembalikan dialognya
     * (sudah dalam keadaan tampil). Label tombol yang
     * null tidak dirender; handler yang null berperilaku
     * seperti listener null AlertDialog (tombol hanya
     * menutup dialog).
     */
    fun show(
        activity: AppCompatActivity,
        title: CharSequence,
        message: CharSequence,
        positiveLabel: String? = null,
        onPositive: ((DialogInterface) -> Unit)? = null,
        negativeLabel: String? = null,
        onNegative: ((DialogInterface) -> Unit)? = null,
        neutralLabel: String? = null,
        onNeutral: ((DialogInterface) -> Unit)? = null,
        textSelectable: Boolean = false,
        pinchZoomText: Boolean = false,
    ): AlertDialog {
        fun dp(v: Int): Int = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            v.toFloat(),
            activity.resources.displayMetrics,
        ).toInt()

        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(20), dp(24), dp(4))
        }

        // Baris judul: ikon aplikasi + teks judul.
        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val appIcon: Drawable? = try {
            activity.packageManager.getApplicationIcon(activity.packageName)
        } catch (e: Exception) {
            null
        }
        if (appIcon != null) {
            val iconView = ImageView(activity)
            iconView.setImageDrawable(appIcon)
            header.addView(
                iconView,
                LinearLayout.LayoutParams(dp(40), dp(40)),
            )
        }
        val titleView = TextView(activity).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTypeface(typeface, Typeface.BOLD)
            if (appIcon != null) setPadding(dp(12), 0, 0, 0)
        }
        header.addView(
            titleView,
            LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f,
            ),
        )
        root.addView(header)

        // Pesan: bisa di-scroll + URL bisa diklik.
        // Mode textSelectable (push101, pratinjau teks
        // penampil PUBG): teks bisa dipilih + disalin
        // dengan gagang seleksi standar Android. Mode
        // ini SENGAJA tidak memasang LinkMovementMethod
        // / autoLink — movement method tautan menimpa
        // mesin seleksi TextView, jadi di mode ini URL
        // tidak bisa diklik (teks pratinjau berkas
        // memang dibaca/disalin, bukan diklik). Default
        // false: semua pemanggil lama persis seperti
        // sebelumnya.
        val messageView = TextView(activity).apply {
            if (textSelectable) {
                setTextIsSelectable(true)
            } else {
                autoLinkMask = Linkify.WEB_URLS
                movementMethod = LinkMovementMethod.getInstance()
            }
            text = message
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(0, dp(12), 0, 0)
        }
        val scroll = ScrollView(activity)
        scroll.addView(messageView)
        root.addView(scroll)
        if (pinchZoomText) {
            // Cubit dua jari mengubah ukuran huruf pesan
            // (push101, gaya MT Manager yang didemokan
            // Kas): rentang 8–32 sp dari ukuran awal
            // 15 sp. Hanya peristiwa saat cubit benar-
            // benar berjalan yang dikonsumsi listener
            // ini; sentuhan satu jari diteruskan ke
            // TextView (seleksi tetap bisa) dan ke
            // ScrollView induk (gulir tetap jalan).
            // Selama cubit, induk dilarang menyela
            // (requestDisallowInterceptTouchEvent).
            var ukuranSp = 15f
            val detektorCubit = android.view.ScaleGestureDetector(
                activity,
                object :
                    android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    override fun onScaleBegin(
                        detector: android.view.ScaleGestureDetector,
                    ): Boolean {
                        scroll.requestDisallowInterceptTouchEvent(true)
                        return true
                    }

                    override fun onScale(
                        detector: android.view.ScaleGestureDetector,
                    ): Boolean {
                        val baru = (ukuranSp * detector.scaleFactor)
                            .coerceIn(8f, 32f)
                        if (kotlin.math.abs(baru - ukuranSp) >= 0.25f) {
                            ukuranSp = baru
                            messageView.setTextSize(
                                TypedValue.COMPLEX_UNIT_SP, ukuranSp,
                            )
                        }
                        return true
                    }

                    override fun onScaleEnd(
                        detector: android.view.ScaleGestureDetector,
                    ) {
                        scroll.requestDisallowInterceptTouchEvent(false)
                    }
                },
            )
            messageView.setOnTouchListener { _, event ->
                detektorCubit.onTouchEvent(event)
                detektorCubit.isInProgress
            }
        }

        val builder = AlertDialog.Builder(activity)
            .setView(root)
        if (positiveLabel != null) {
            builder.setPositiveButton(positiveLabel) { d, _ ->
                onPositive?.invoke(d)
            }
        }
        if (negativeLabel != null) {
            builder.setNegativeButton(negativeLabel) { d, _ ->
                onNegative?.invoke(d)
            }
        }
        if (neutralLabel != null) {
            builder.setNeutralButton(neutralLabel) { d, _ ->
                onNeutral?.invoke(d)
            }
        }
        val dialog = builder.create()
        // push96: dialog peringatan/keputusan tidak
        // boleh hilang karena sentuhan di luar kotak —
        // penutupan hanya lewat tombol dialog. (Dialog
        // tanpa tombol sama sekali tidak dikunci supaya
        // tidak terkunci permanen; semua pemanggil saat
        // ini selalu memberi minimal satu tombol.)
        if (positiveLabel != null || negativeLabel != null ||
            neutralLabel != null
        ) {
            lock(dialog)
        }
        // Batasi tinggi area scroll sekitar 65% layar
        // sesudah dialog tampil (isi diukur dulu); tombol
        // dialog berada di luar tampilan kustom ini, jadi
        // selalu terlihat.
        dialog.setOnShowListener {
            // Gaya tombol bersama: putaran push94
            // (roundButton) digantikan gaya tombol aksi
            // dialog push101 — isian hijau kontras +
            // teks gelap tebal (UiStyle.styleDialogButtons)
            // untuk SEMUA dialog RichDialog.
            try {
                UiStyle.styleDialogButtons(dialog)
            } catch (e: Exception) {
                // Tombol yang tidak dirender dilewati.
            }
            val maxH =
                (activity.resources.displayMetrics.heightPixels * 0.65f).toInt()
            scroll.post {
                if (messageView.height > maxH) {
                    val lp = scroll.layoutParams
                    lp.height = maxH
                    scroll.layoutParams = lp
                }
            }
        }
        dialog.show()
        return dialog
    }
}
