package com.hozinking.tahubulatsavetool

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity

/**
 * Layar Changelog: daftar versi (dari assets/changelog.txt).
 * Ketuk satu versi untuk membuka log lengkapnya di
 * [ChangelogDetailActivity] — bukan lagi dump teks mentah
 * semua versi sekaligus (permintaan user).
 *
 * Aksi "Cek Update" (push84): kembali ke MainActivity
 * dengan extra EXTRA_CHECK_UPDATE — seluruh alur cek /
 * dialog / unduh / pasang tetap hidup di MainActivity,
 * layar ini hanya menyediakan pintu manual kedua.
 */
class ChangelogActivity : AppCompatActivity() {

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(0, MENU_CHECK_UPDATE, 0, "Cek Update")
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == MENU_CHECK_UPDATE) {
            val intent = Intent(this, MainActivity::class.java)
            intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
            intent.putExtra(MainActivity.EXTRA_CHECK_UPDATE, true)
            startActivity(intent)
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private companion object {
        const val MENU_CHECK_UPDATE = 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_changelog)
        // Gaya tombol bersama (push94): sudut agak membulat.
        UiStyle.applyRoundedButtons(
            findViewById<android.view.ViewGroup>(android.R.id.content),
        )
        val list = findViewById<ListView>(R.id.changelogList)
        // Scrollbar cepat yang bisa ditarik (push82):
        // daftar versi panjang bisa dilompati dengan
        // menyeret thumb fast-scroll, pola daftar lain
        // di aplikasi.
        list.isFastScrollEnabled = true
        val text = try {
            assets.open("changelog.txt").bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (e: Exception) {
            ""
        }
        val sections = if (text.isNotEmpty()) {
            Changelog.parseSections(text)
        } else {
            listOf(Changelog.Section("Changelog", "Changelog tidak tersedia di build ini."))
        }
        list.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            sections.map { "Save Data Editor ${it.title}" },
        )
        list.setOnItemClickListener { _, _, position, _ ->
            val section = sections[position]
            val intent = Intent(this, ChangelogDetailActivity::class.java)
            intent.putExtra(ChangelogDetailActivity.EXTRA_TITLE, "Save Data Editor ${section.title}")
            intent.putExtra(ChangelogDetailActivity.EXTRA_BODY, section.body)
            startActivity(intent)
        }
    }
}
