package com.lr.hand2voice

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class PracticeActivity : AppCompatActivity() {

    // ─── Tamam 39 PSL Signs ───────────────────────────────────────────────
    private val allSigns = listOf(
        SignItem("ا", "Alif", "alif"),
        SignItem("ب", "Bay", "bay"),
        SignItem("پ", "Pay", "pay"),
        SignItem("ت", "Tay", "tay"),
        SignItem("ٹ", "Tuey", "tuey"),
        SignItem("ث", "Say", "say"),
        SignItem("ج", "Jeem", "jeem"),
        SignItem("چ", "Chay", "chay"),
        SignItem("ح", "Hay", "1-hay"),
        SignItem("خ", "Khay", "khay"),
        SignItem("د", "Daal", "daal"),
        SignItem("ڈ", "Dal", "dal"),
        SignItem("ذ", "Zaal", "zaal"),
        SignItem("ر", "Ray", "ray"),
        SignItem("ز", "Zaey", "zaey"),
        SignItem("ژ", "Zay", "zay"),
        SignItem("س", "Seen", "seen"),
        SignItem("ش", "Sheen", "sheen"),
        SignItem("ص", "Suad", "suad"),
        SignItem("ض", "Zuad", "zuad"),
        SignItem("ط", "Taay", "taay"),
        SignItem("ظ", "Zuey", "zuey"),
        SignItem("ع", "Ain", "ain"),
        SignItem("غ", "Ghain", "ghain"),
        SignItem("ف", "Fay", "fay"),
        SignItem("ق", "Qaaf", "qaaf"),
        SignItem("ک", "Kaf", "kaf"),
        SignItem("گ", "Gaaf", "gaaf"),
        SignItem("ل", "Lam", "lam"),
        SignItem("م", "Meem", "meem"),
        SignItem("ن", "Nuun", "nuun"),
        SignItem("ں", "Nuungh", "nuungh"),
        SignItem("و", "Wao", "wao"),
        SignItem("ہ", "Dochahay", "dochahay"),
        SignItem("ھ", "Hay", "hay"),
        SignItem("ء", "Hamza", "hamza"),
        SignItem("ی", "Cyeh", "cyeh"),
        SignItem("ے", "Byeh", "byeh"),
        SignItem("ک", "Kiaf", "kiaf")
    )

    // ─── Word Practice: Common Urdu Words ────────────────────────────────
    // Har word mein letters ki list — woh letters jo allSigns mein hain
    // format: Pair(display word, list of SignItems)
    private val wordList: List<Pair<String, List<SignItem>>> by lazy {
        listOf(
            Pair("ماں", listOf(
                allSigns.first { it.assetFileName == "meem" },
                allSigns.first { it.assetFileName == "alif" },
                allSigns.first { it.assetFileName == "nuungh" }
            )),
            Pair("باپ", listOf(
                allSigns.first { it.assetFileName == "bay" },
                allSigns.first { it.assetFileName == "alif" },
                allSigns.first { it.assetFileName == "pay" }
            )),
            Pair("گھر", listOf(
                allSigns.first { it.assetFileName == "gaaf" },
                allSigns.first { it.assetFileName == "dochahay" },
                allSigns.first { it.assetFileName == "ray" }
            )),
            Pair("پانی", listOf(
                allSigns.first { it.assetFileName == "pay" },
                allSigns.first { it.assetFileName == "alif" },
                allSigns.first { it.assetFileName == "nuun" },
                allSigns.first { it.assetFileName == "cyeh" }
            )),
            Pair("کتاب", listOf(
                allSigns.first { it.assetFileName == "kaf" },
                allSigns.first { it.assetFileName == "tay" },
                allSigns.first { it.assetFileName == "alif" },
                allSigns.first { it.assetFileName == "bay" }
            )),
            Pair("دل", listOf(
                allSigns.first { it.assetFileName == "daal" },
                allSigns.first { it.assetFileName == "lam" }
            )),
            Pair("رات", listOf(
                allSigns.first { it.assetFileName == "ray" },
                allSigns.first { it.assetFileName == "alif" },
                allSigns.first { it.assetFileName == "tay" }
            )),
            Pair("لال", listOf(
                allSigns.first { it.assetFileName == "lam" },
                allSigns.first { it.assetFileName == "alif" },
                allSigns.first { it.assetFileName == "lam" }
            )),
            Pair("نام", listOf(
                allSigns.first { it.assetFileName == "nuun" },
                allSigns.first { it.assetFileName == "alif" },
                allSigns.first { it.assetFileName == "meem" }
            )),
            Pair("سلام", listOf(
                allSigns.first { it.assetFileName == "seen" },
                allSigns.first { it.assetFileName == "lam" },
                allSigns.first { it.assetFileName == "alif" },
                allSigns.first { it.assetFileName == "meem" }
            ))
        )
    }

    // ─── Flashcard State ──────────────────────────────────────────────────
    private var currentIndex = 0
    private var score = 0
    private var shuffled = listOf<SignItem>()

    // ─── Word Practice State ──────────────────────────────────────────────
    private var currentWordIndex = 0
    private var currentLetterIndex = 0

    // ─── Views ────────────────────────────────────────────────────────────
    private lateinit var flashcardLayout: LinearLayout
    private lateinit var wordBuilderLayout: LinearLayout
    private lateinit var tabFlashcard: TextView
    private lateinit var tabWordBuilder: TextView
    private lateinit var scoreText: TextView

    // Flashcard views
    private lateinit var progressText: TextView
    private lateinit var flashSignImage: ImageView
    private lateinit var option1: Button
    private lateinit var option2: Button
    private lateinit var option3: Button
    private lateinit var option4: Button

    // Word Practice views
    private lateinit var wordProgressText: TextView
    private lateinit var wordDisplay: TextView
    private lateinit var currentLetterText: TextView
    private lateinit var wordSignImage: ImageView
    private lateinit var nextLetterBtn: Button

    // ─────────────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_practice)

        // ── Views bind ────────────────────────────────────────────────────
        flashcardLayout  = findViewById(R.id.flashcardLayout)
        wordBuilderLayout = findViewById(R.id.wordBuilderLayout)
        tabFlashcard     = findViewById(R.id.tabFlashcard)
        tabWordBuilder   = findViewById(R.id.tabWordBuilder)
        scoreText        = findViewById(R.id.scoreText)

        // Flashcard
        progressText   = findViewById(R.id.progressText)
        flashSignImage = findViewById(R.id.flashSignImage)
        option1        = findViewById(R.id.option1)
        option2        = findViewById(R.id.option2)
        option3        = findViewById(R.id.option3)
        option4        = findViewById(R.id.option4)

        // Word Practice
        wordProgressText  = findViewById(R.id.wordProgressText)
        wordDisplay       = findViewById(R.id.wordDisplay)
        currentLetterText = findViewById(R.id.currentLetterText)
        wordSignImage     = findViewById(R.id.wordSignImage)
        nextLetterBtn     = findViewById(R.id.nextLetterBtn)

        // ── Back button ───────────────────────────────────────────────────
        findViewById<ImageView>(R.id.backBtn).setOnClickListener { finish() }

        // ── Tabs ──────────────────────────────────────────────────────────
        tabFlashcard.setOnClickListener  { showFlashcard() }
        tabWordBuilder.setOnClickListener { showWordPractice() }

        // ── Start with Flashcard ──────────────────────────────────────────
        shuffled = allSigns.shuffled()
        showFlashcard()
        loadFlashcard()

        // ── Next Letter button ────────────────────────────────────────────
        nextLetterBtn.setOnClickListener { onNextLetterClicked() }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // TAB SWITCHING
    // ═══════════════════════════════════════════════════════════════════════

    private fun showFlashcard() {
        flashcardLayout.visibility  = View.VISIBLE
        wordBuilderLayout.visibility = View.GONE

        tabFlashcard.setBackgroundColor(Color.parseColor("#1DB4D6"))
        tabFlashcard.setTextColor(Color.parseColor("#031E33"))
        tabWordBuilder.setBackgroundColor(Color.parseColor("#0B2A40"))
        tabWordBuilder.setTextColor(Color.parseColor("#1DB4D6"))
    }

    private fun showWordPractice() {
        flashcardLayout.visibility  = View.GONE
        wordBuilderLayout.visibility = View.VISIBLE

        tabWordBuilder.setBackgroundColor(Color.parseColor("#1DB4D6"))
        tabWordBuilder.setTextColor(Color.parseColor("#031E33"))
        tabFlashcard.setBackgroundColor(Color.parseColor("#0B2A40"))
        tabFlashcard.setTextColor(Color.parseColor("#1DB4D6"))

        // Jab bhi Word Practice tab khule, fresh start
        currentWordIndex  = 0
        currentLetterIndex = 0
        loadWordLetter()
    }

    // ═══════════════════════════════════════════════════════════════════════
    // FLASHCARD LOGIC — bilkul same, kuch nahi badla
    // ═══════════════════════════════════════════════════════════════════════

    private fun loadFlashcard() {
        if (currentIndex >= shuffled.size) {
            currentIndex = 0
            shuffled = allSigns.shuffled()
        }

        val current = shuffled[currentIndex]
        progressText.text = "${currentIndex + 1} / ${shuffled.size}"
        loadImage(flashSignImage, current.assetFileName)

        val wrong = allSigns
            .filter { it.urduName != current.urduName }
            .shuffled()
            .take(3)

        val options = (wrong + current).shuffled()
        val btns = listOf(option1, option2, option3, option4)

        btns.forEachIndexed { i, btn ->
            btn.text = options[i].urduName
            btn.backgroundTintList = android.content.res.ColorStateList.valueOf(
                Color.parseColor("#0B2A40")
            )
            btn.setOnClickListener {
                checkAnswer(btn, options[i].urduName, current.urduName, btns)
            }
        }
    }

    private fun checkAnswer(
        clicked: Button,
        selected: String,
        correct: String,
        btns: List<Button>
    ) {
        btns.forEach { it.isEnabled = false }

        if (selected == correct) {
            clicked.backgroundTintList = android.content.res.ColorStateList.valueOf(
                Color.parseColor("#4CAF50")
            )
            score++
            scoreText.text = "Score: $score"
        } else {
            clicked.backgroundTintList = android.content.res.ColorStateList.valueOf(
                Color.parseColor("#FF6B6B")
            )
            btns.find { it.text == correct }?.backgroundTintList =
                android.content.res.ColorStateList.valueOf(Color.parseColor("#4CAF50"))
        }

        Handler(Looper.getMainLooper()).postDelayed({
            btns.forEach { it.isEnabled = true }
            currentIndex++
            loadFlashcard()
        }, 1200)
    }

    // ═══════════════════════════════════════════════════════════════════════
    // WORD PRACTICE LOGIC — naya
    // ═══════════════════════════════════════════════════════════════════════

    private fun loadWordLetter() {
        val word    = wordList[currentWordIndex]
        val letters = word.second
        val letter  = letters[currentLetterIndex]

        // Progress text: "Word 1/10  •  Letter 2/4"
        wordProgressText.text =
            "Word ${currentWordIndex + 1}/${wordList.size}  •  " +
                    "Letter ${currentLetterIndex + 1}/${letters.size}"

        // Word display
        wordDisplay.text = word.first

        // Current letter label
        currentLetterText.text = "${letter.urduName}  کا sign:"

        // Sign image
        loadImage(wordSignImage, letter.assetFileName)

        // Button text — CHANGED: Urdu → English
        if (currentLetterIndex == letters.size - 1 && currentWordIndex == wordList.size - 1) {
            nextLetterBtn.text = "✅ Congratulations! Start Again"
        } else if (currentLetterIndex == letters.size - 1) {
            nextLetterBtn.text = "Next Word ▶"
        } else {
            nextLetterBtn.text = "Next Letter ▶"
        }
    }

    private fun onNextLetterClicked() {
        val letters = wordList[currentWordIndex].second

        if (currentLetterIndex < letters.size - 1) {
            // Isi word ka agla letter
            currentLetterIndex++
        } else {
            // Word complete — agla word
            if (currentWordIndex < wordList.size - 1) {
                currentWordIndex++
                currentLetterIndex = 0
                score++
                scoreText.text = "Score: $score"
                // CHANGED: Urdu → English
                Toast.makeText(this, "✅ Word Complete!", Toast.LENGTH_SHORT).show()
            } else {
                // Sab words khatam — reset
                currentWordIndex  = 0
                currentLetterIndex = 0
                // CHANGED: Urdu → English
                Toast.makeText(this, "🎉 All words complete! Starting again!", Toast.LENGTH_LONG).show()
            }
        }

        loadWordLetter()
    }

    // ═══════════════════════════════════════════════════════════════════════
    // IMAGE LOADER — same as before
    // ═══════════════════════════════════════════════════════════════════════

    private fun loadImage(view: ImageView, fileName: String) {
        try {
            val stream = assets.open("dictionary/$fileName.png")
            view.setImageBitmap(BitmapFactory.decodeStream(stream))
            stream.close()
        } catch (e: Exception) {
            view.setImageResource(R.drawable.hand_logo)
        }
    }
}