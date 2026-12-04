package com.hozinking.tahubulatsavetool

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Layar log satu versi (dibuka dari daftar di [ChangelogActivity]). */
class ChangelogDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_changelog_detail)
        // Gaya tombol bersama (push94): sudut agak membulat.
        UiStyle.applyRoundedButtons(
            findViewById<android.view.ViewGroup>(android.R.id.content),
        )
        findViewById<TextView>(R.id.changelogDetailTitle).text =
            intent.getStringExtra(EXTRA_TITLE) ?: "Changelog"
        findViewById<TextView>(R.id.changelogDetailText).text =
            intent.getStringExtra(EXTRA_BODY) ?: ""
    }

    companion object {
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
    }
}
