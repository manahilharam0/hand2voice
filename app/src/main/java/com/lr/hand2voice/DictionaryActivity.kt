package com.lr.hand2voice

import android.graphics.BitmapFactory
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class DictionaryActivity : AppCompatActivity() {

    // ── Sare 39 signs ki list ─────────────────────────
    private val allSigns = listOf(
        SignItem("ا", "Alif",     "alif"),
        SignItem("ب", "Bay",      "bay"),
        SignItem("پ", "Pay",      "pay"),
        SignItem("ت", "Tay",      "tay"),
        SignItem("ٹ", "Tuey",     "tuey"),
        SignItem("ث", "Say",      "say"),
        SignItem("چ", "Chay",     "chay"),
        SignItem("ح", "Hay",      "1-hay"),
        SignItem("خ", "Khay",     "khay"),
        SignItem("د", "Daal",     "daal"),
        SignItem("ڈ", "Dal",      "dal"),
        SignItem("ذ", "Zaal",     "zaal"),
        SignItem("ر", "Ray",      "ray"),
        SignItem("ز", "Zaey",     "zaey"),
        SignItem("ژ", "Zay",      "zay"),
        SignItem("س", "Seen",     "seen"),
        SignItem("ش", "Sheen",    "sheen"),
        SignItem("ص", "Suad",     "suad"),
        SignItem("ض", "Zuad",     "zuad"),
        SignItem("ط", "Taay",     "taay"),
        SignItem("ظ", "Zuey",     "zuey"),
        SignItem("ع", "Ain",      "ain"),
        SignItem("غ", "Ghain",    "ghain"),
        SignItem("ف", "Fay",      "fay"),
        SignItem("ک", "Kaf",      "kaf"),
        SignItem("گ", "Gaaf",     "gaaf"),
        SignItem("ل", "Lam",      "lam"),
        SignItem("م", "Meem",     "meem"),
        SignItem("ن", "Nuun",     "nuun"),
        SignItem("ں", "Nuungh",   "nuungh"),
        SignItem("و", "Wao",      "wao"),
        SignItem("ہ", "Dochahay", "dochahay"),
        SignItem("ء", "Hamza",    "hamza"),
        SignItem("ی", "Cyeh",     "cyeh"),
        SignItem("ے", "Byeh",     "byeh"),
        SignItem("ک", "Kiaf",     "kiaf")
    )

    private lateinit var adapter: SignAdapter
    private var selectedFilter = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dictionary)

        val backBtn      = findViewById<ImageView>(R.id.backBtn)
        val searchBar    = findViewById<EditText>(R.id.searchBar)
        val recyclerView = findViewById<RecyclerView>(R.id.dictionaryGrid)
        val filterLayout = findViewById<LinearLayout>(R.id.filterLayout)

        // ── Grid setup ────────────────────────────────
        adapter = SignAdapter(this, allSigns) { sign -> showSignDetail(sign) }
        recyclerView.layoutManager = GridLayoutManager(this, 2)
        recyclerView.adapter = adapter

        // ── Filter tabs ───────────────────────────────
        val filters = listOf("All", "ا-د", "ذ-ف", "ق-ی")
        filters.forEach { label -> addFilterTab(filterLayout, label, searchBar) }

        // ── Search ────────────────────────────────────
        searchBar.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                filterList(s.toString(), selectedFilter)
            }
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        })

        backBtn.setOnClickListener { finish() }
    }

    private fun addFilterTab(layout: LinearLayout, label: String, searchBar: EditText) {
        val btn = TextView(this).apply {
            text    = label
            textSize = 13f
            setPadding(28, 14, 28, 14)
            gravity = Gravity.CENTER
            setTextColor(if (label == "All") 0xFF031E33.toInt() else 0xFF1DB4D6.toInt())
            background = if (label == "All") {
                getSelectedTabBg()
            } else {
                getUnselectedTabBg()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = 10 }
        }

        btn.setOnClickListener {
            selectedFilter = label
            // Sab tabs reset karo
            for (i in 0 until layout.childCount) {
                val child = layout.getChildAt(i) as TextView
                child.background = getUnselectedTabBg()
                child.setTextColor(0xFF1DB4D6.toInt())
            }
            btn.background = getSelectedTabBg()
            btn.setTextColor(0xFF031E33.toInt())
            filterList(searchBar.text.toString(), label)
        }

        layout.addView(btn)
    }

    private fun getSelectedTabBg() = android.graphics.drawable.GradientDrawable().apply {
        setColor(0xFF1DB4D6.toInt())
        cornerRadius = 50f
    }

    private fun getUnselectedTabBg() = android.graphics.drawable.GradientDrawable().apply {
        setColor(0xFF0B2A40.toInt())
        cornerRadius = 50f
        setStroke(1, 0xFF1DB4D6.toInt())
    }

    private fun filterList(query: String, filter: String) {
        var filtered = allSigns

        // Filter tab
        filtered = when (filter) {
            "ا-د"  -> filtered.filter { "ابپتٹثجچحخدڈ".contains(it.urduName) }
            "ذ-ف"  -> filtered.filter { "ذرزژسشصضطظعغف".contains(it.urduName) }
            "ق-ی"  -> filtered.filter { "قکگلمنںوہھءیے".contains(it.urduName) }
            else   -> filtered
        }

        // Search query
        if (query.isNotEmpty()) {
            filtered = filtered.filter {
                it.romanName.contains(query, ignoreCase = true) ||
                        it.urduName.contains(query)
            }
        }

        adapter.updateList(filtered)
    }

    // ── Full screen detail dialog ─────────────────────
    private fun showSignDetail(sign: SignItem) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_sign_detail, null)

        val detailImage  = dialogView.findViewById<ImageView>(R.id.detailImage)
        val detailUrdu   = dialogView.findViewById<TextView>(R.id.detailUrdu)
        val detailRoman  = dialogView.findViewById<TextView>(R.id.detailRoman)
        val closeBtn     = dialogView.findViewById<ImageView>(R.id.closeBtn)

        detailUrdu.text  = sign.urduName
        detailRoman.text = sign.romanName.uppercase()

        try {
            val stream = assets.open("dictionary/${sign.assetFileName}.png")
            detailImage.setImageBitmap(BitmapFactory.decodeStream(stream))
            stream.close()
        } catch (e: Exception) {
            detailImage.setImageResource(R.drawable.hand_logo)
        }

        val dialog = AlertDialog.Builder(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        closeBtn.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }
}