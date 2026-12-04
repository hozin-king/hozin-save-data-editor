package com.hozinking.tahubulatsavetool

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * GlassToast — pengganti SEMUA Toast bawaan aplikasi (perintah Kas,
 * 3 Des 2026 21:03–21:05 WIB): banner gaya iOS, glassmorphism TANPA
 * blur (latar semi-transparan + border halus), melayang membulat,
 * animasi masuk/keluar halus, bisa dihilangkan dengan geser
 * kanan/kiri/bawah, dan sembunyi otomatis sesudah beberapa detik.
 *
 * ATURAN PERILAKU TOAST #1 (steer Kas, 3 Des 2026 23:18 WIB):
 * SELALU HANYA SATU toast yang tampil. Bila toast baru datang saat
 * satu toast sedang tampil, toast yang sedang tampil langsung hilang
 * (animasi keluar singkat) dan DIGANTIKAN toast baru; begitu
 * seterusnya — tidak pernah ada dua toast bertumpuk/berantre tampil
 * bersamaan. Aturan ini ditegakkan di komponen ini (mesin keadaan
 * di bawah), jadi situs panggil tidak perlu berubah: mereka cukup
 * memanggil [show]/[showShort]/[showLong] seperti biasa.
 *
 * Cara kerja mesin keadaan (semua di main thread):
 * - [current] = satu-satunya banner yang sedang menempel di decor
 *  view; tidak pernah ada banner kedua yang menempel bersamaan.
 * - show saat banner tampil -> banner lama masuk fase keluar
 *  (animasi singkat [EXIT_MS]), pesan baru disimpan di [pending];
 *  begitu banner lama lepas, banner baru langsung tampil.
 * - show saat fase keluar -> [pending] DIGANTI pesan terbaru
 *  (pesan perantara dibuang, tidak diantrekan).
 * - show saat tidak ada apa-apa -> banner baru langsung tampil.
 * Hasilnya: pada setiap saat paling banyak SATU banner terlihat.
 *
 * API setara Toast: [show] (durasi panjang, pengganti helper lama
 * yang selalu LENGTH_LONG), [showShort], [showLong].
 */
object GlassToast {

    /** Durasi tampil sebelum sembunyi otomatis (setara Toast). */
    private const val SHORT_MS = 2000L
    private const val LONG_MS = 3500L

    /** Animasi masuk / keluar (keluar sengaja singkat: aturan #1). */
    private const val ENTER_MS = 220L
    private const val EXIT_MS = 150L

    /** Ambang geser (dp) untuk dismiss dengan usapan. */
    private const val SWIPE_DISMISS_DP = 48f

    private val mainHandler = Handler(Looper.getMainLooper())

    /** Satu-satunya banner yang sedang menempel (atau null). */
    private var current: TextView? = null

    /** Activity pemilik [current] (untuk membersihkan bila berganti). */
    private var currentActivity: Activity? = null

    /** True selama [current] sedang animasi keluar. */
    private var exiting = false

    /** Pesan yang menunggu giliran tampil sesudah fase keluar. */
    private var pending: Pending? = null

    /** Runnable sembunyi otomatis milik banner aktif. */
    private var autoHide: Runnable? = null

    private data class Pending(val activity: Activity, val msg: String, val durationMs: Long)

    /** Tampil dengan durasi panjang (perilaku helper toast lama). */
    fun show(activity: Activity, msg: String) = showInternal(activity, msg, LONG_MS)

    fun showShort(activity: Activity, msg: String) = showInternal(activity, msg, SHORT_MS)

    fun showLong(activity: Activity, msg: String) = showInternal(activity, msg, LONG_MS)

    private fun showInternal(activity: Activity, msg: String, durationMs: Long) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            dispatch(activity, msg, durationMs)
        } else {
            mainHandler.post { dispatch(activity, msg, durationMs) }
        }
    }

    /** Inti aturan #1: putuskan ganti sekarang / tunggu keluar / langsung tampil. */
    private fun dispatch(activity: Activity, msg: String, durationMs: Long) {
        if (activity.isFinishing || activity.isDestroyed) return
        val cur = current
        when {
            cur == null -> attach(activity, msg, durationMs)
            exiting -> {
                // Fase keluar sedang berjalan: pesan terbaru MENGGANTI
                // yang menunggu — tidak ada antrean bertumpuk.
                pending = Pending(activity, msg, durationMs)
            }
            currentActivity !== activity -> {
                // Berganti layar: lepas banner lama seketika (tanpa
                // animasi) supaya tidak menggantung di activity mati,
                // lalu tampilkan yang baru di activity sekarang.
                detachNow()
                attach(activity, msg, durationMs)
            }
            else -> {
                // Banner sedang tampil -> keluar singkat, lalu diganti.
                pending = Pending(activity, msg, durationMs)
                beginExit()
            }
        }
    }

    /** Tempel banner baru ke decor view activity + animasi masuk + jadwal sembunyi. */
    private fun attach(activity: Activity, msg: String, durationMs: Long) {
        val decor = activity.window?.decorView as? ViewGroup ?: return
        val banner = buildBanner(activity, msg)
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            // Melayang di atas konten; margin bawah besar supaya tidak
            // menutupi tombol SIMPAN secara menetap (dan ia toh
            // sembunyi otomatis / tergantikan).
            bottomMargin = dp(activity, 84)
            marginStart = dp(activity, 24)
            marginEnd = dp(activity, 24)
        }
        decor.addView(banner, lp)
        current = banner
        currentActivity = activity
        exiting = false

        banner.alpha = 0f
        banner.translationY = dp(activity, 24).toFloat()
        banner.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(ENTER_MS)
            .setListener(null)
            .start()

        scheduleAutoHide(durationMs)
    }

    /** Jadwalkan sembunyi otomatis untuk banner aktif. */
    private fun scheduleAutoHide(durationMs: Long) {
        autoHide?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable { beginExit() }
        autoHide = r
        mainHandler.postDelayed(r, durationMs)
    }

    /** Mulai fase keluar banner aktif (animasi singkat), lalu tampilkan [pending] bila ada. */
    private fun beginExit() {
        val banner = current ?: return
        if (exiting) return
        exiting = true
        autoHide?.let { mainHandler.removeCallbacks(it) }
        autoHide = null
        banner.animate().cancel()
        banner.animate()
            .alpha(0f)
            .translationY(dp(banner.context, 12).toFloat())
            .setDuration(EXIT_MS)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    finishExit()
                }

                override fun onAnimationCancel(animation: Animator) {
                    finishExit()
                }
            })
            .start()
    }

    /** Lepas banner yang selesai keluar; tampilkan penggantinya (aturan #1). */
    private fun finishExit() {
        detachNow()
        val next = pending
        pending = null
        if (next != null) {
            attach(next.activity, next.msg, next.durationMs)
        }
    }

    /** Lepas banner aktif seketika dari parent-nya dan reset keadaan. */
    private fun detachNow() {
        autoHide?.let { mainHandler.removeCallbacks(it) }
        autoHide = null
        val banner = current
        if (banner != null) {
            banner.animate().cancel()
            (banner.parent as? ViewGroup)?.removeView(banner)
        }
        current = null
        currentActivity = null
        exiting = false
    }

    /** Sembunyikan toast yang sedang tampil (bila ada) — untuk kebutuhan khusus. */
    fun dismiss() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            pending = null
            beginExit()
        } else {
            mainHandler.post {
                pending = null
                beginExit()
            }
        }
    }

    /**
     * Bangun view banner: kaca tembus pandang TANPA blur — latar gelap
     * semi-transparan + border putih halus + sudut membulat, teks putih.
     * Terpasang pendengar geser: seret kanan/kiri/bawah melewati ambang
     * = dismiss; tidak sampai ambang = kembali ke tempat (snap back).
     */
    private fun buildBanner(activity: Activity, msg: String): TextView {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(activity, 18).toFloat()
            // Kaca: isi semi-transparan (bukan blur — konten di belakang
            // terlihat redup lewat transparansi saja).
            setColor(Color.argb(222, 30, 30, 34))
            setStroke(dp(activity, 1).coerceAtLeast(1), Color.argb(110, 255, 255, 255))
        }
        val tv = TextView(activity).apply {
            text = msg
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(dp(activity, 18), dp(activity, 12), dp(activity, 18), dp(activity, 12))
            background = bg
            gravity = Gravity.CENTER
            elevation = dp(activity, 6).toFloat()
            maxWidth = dp(activity, 340)
        }
        installSwipeDismiss(tv)
        return tv
    }

    /** Geser untuk menghilangkan: ikuti jari (X/Y), lepas -> dismiss atau snap back. */
    private fun installSwipeDismiss(banner: TextView) {
        var downX = 0f
        var downY = 0f
        var dragging = false
        banner.setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX
                    downY = ev.rawY
                    dragging = true
                    // Selama diseret, sembunyi otomatis ditahan.
                    autoHide?.let { mainHandler.removeCallbacks(it) }
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!dragging) return@setOnTouchListener false
                    val dx = ev.rawX - downX
                    val dy = ev.rawY - downY
                    v.translationX = dx
                    // Gerakan ke atas tidak diikuti (dismiss hanya
                    // kanan/kiri/bawah sesuai perintah).
                    v.translationY = if (dy > 0f) dy else 0f
                    val span = dp(v.context, 120).toFloat().coerceAtLeast(1f)
                    v.alpha = 1f - (abs(dx).coerceAtLeast(if (dy > 0f) dy else 0f) / span)
                        .coerceIn(0f, 0.8f)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (!dragging) return@setOnTouchListener false
                    dragging = false
                    val dx = ev.rawX - downX
                    val dy = if (ev.rawY - downY > 0f) ev.rawY - downY else 0f
                    val threshold = dp(v.context, SWIPE_DISMISS_DP.toInt()).toFloat()
                    if (abs(dx) >= threshold || dy >= threshold) {
                        // Dismiss oleh pengguna mengalahkan pesan yang
                        // mungkin menunggu: banner ini selesai di sini.
                        if (current === v) {
                            pending = null
                            exiting = true
                            v.animate().cancel()
                            v.animate()
                                .alpha(0f)
                                .translationX(if (abs(dx) >= dy) dx * 2f else 0f)
                                .translationY(if (dy > abs(dx)) dy * 2f else v.translationY)
                                .setDuration(EXIT_MS)
                                .setListener(object : AnimatorListenerAdapter() {
                                    override fun onAnimationEnd(animation: Animator) = finishExit()
                                    override fun onAnimationCancel(animation: Animator) = finishExit()
                                })
                                .start()
                        }
                    } else {
                        // Snap back + lanjutkan hitung mundur sembunyi.
                        v.animate()
                            .translationX(0f)
                            .translationY(0f)
                            .alpha(1f)
                            .setDuration(ENTER_MS)
                            .setListener(null)
                            .start()
                        if (current === v && !exiting) scheduleAutoHide(SHORT_MS)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun dp(context: android.content.Context, v: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), context.resources.displayMetrics,
        ).toInt()
}
