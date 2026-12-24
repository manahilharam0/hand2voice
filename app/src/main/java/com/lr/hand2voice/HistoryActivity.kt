package com.lr.hand2voice

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

class HistoryActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase
    private lateinit var historyDao: HistoryDao
    private lateinit var container: LinearLayout
    private lateinit var emptyView: LinearLayout
    private lateinit var deleteAllBtn: ImageButton
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        db         = AppDatabase.getInstance(this)
        historyDao = db.historyDao()

        container     = findViewById(R.id.historyContainer)
        emptyView     = findViewById(R.id.emptyView)
        deleteAllBtn  = findViewById(R.id.deleteAllBtn)

        // Back button
        findViewById<ImageButton>(R.id.backBtn).setOnClickListener { finish() }

        // Delete all
        deleteAllBtn.setOnClickListener { confirmDeleteAll() }

        loadHistory()
    }

    // ============================================================
    //  LOAD HISTORY
    // ============================================================
    private fun loadHistory() {
        executor.execute {
            val entries = historyDao.getAll()
            runOnUiThread {
                container.removeAllViews()

                if (entries.isEmpty()) {
                    emptyView.visibility = View.VISIBLE
                    container.visibility = View.GONE
                    deleteAllBtn.visibility = View.GONE
                    return@runOnUiThread
                }

                emptyView.visibility    = View.GONE
                container.visibility    = View.VISIBLE
                deleteAllBtn.visibility = View.VISIBLE

                // Group by date
                var lastDate = ""
                for (entry in entries) {
                    val date = entry.formattedDate()
                    if (date != lastDate) {
                        container.addView(makeDateHeader(date))
                        lastDate = date
                    }
                    container.addView(makeHistoryCard(entry))
                }
            }
        }
    }

    // ============================================================
    //  DATE HEADER
    // ============================================================
    private fun makeDateHeader(date: String): TextView {
        return TextView(this).apply {
            text      = date
            textSize  = 12f
            setTextColor(0xFF10BBD6.toInt())
            typeface  = android.graphics.Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin    = dpToPx(18)
                bottomMargin = dpToPx(6)
                leftMargin   = dpToPx(4)
            }
        }
    }

    // ============================================================
    //  HISTORY CARD
    // ============================================================
    private fun makeHistoryCard(entry: HistoryEntity): View {
        // Card wrapper
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity     = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(10) }

            val bg = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF0D3B55.toInt())
                cornerRadius = dpToPx(14).toFloat()
            }
            background = bg
            setPadding(dpToPx(16), dpToPx(14), dpToPx(12), dpToPx(14))
        }

        // Left: icon circle
        val iconCircle = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            val bg = android.graphics.drawable.GradientDrawable().apply {
                shape        = android.graphics.drawable.GradientDrawable.OVAL
                setColor(0xFF10BBD6.toInt())
            }
            background   = bg
            layoutParams = LinearLayout.LayoutParams(dpToPx(38), dpToPx(38)).apply {
                marginEnd = dpToPx(12)
            }
        }
        val iconTv = TextView(this).apply {
            text     = "💬"
            textSize = 16f
            gravity  = Gravity.CENTER
        }
        iconCircle.addView(iconTv)

        // Middle: sentence + time
        val textBlock = LinearLayout(this).apply {
            orientation  = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val sentenceTv = TextView(this).apply {
            text      = entry.sentence
            textSize  = 17f
            setTextColor(0xFFFFFFFF.toInt())
            typeface  = android.graphics.Typeface.DEFAULT_BOLD
            // Urdu RTL
            textDirection = View.TEXT_DIRECTION_RTL
        }

        val timeTv = TextView(this).apply {
            text     = entry.formattedTime()
            textSize = 11f
            setTextColor(0xFF8BAFC7.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dpToPx(3) }
        }

        textBlock.addView(sentenceTv)
        textBlock.addView(timeTv)

        // Card click — sentence CameraActivity mein bhejo
        card.setOnClickListener {
            val intent = Intent(this, CameraActivity::class.java).apply {
                putExtra("HISTORY_SENTENCE", entry.sentence)
            }
            startActivity(intent)
        }

        // Right: delete button
        val deleteBtn = ImageButton(this).apply {
            setImageDrawable(
                ContextCompat.getDrawable(this@HistoryActivity, android.R.drawable.ic_menu_delete)
            )
            setColorFilter(0xFFE57373.toInt())
            background  = null
            layoutParams = LinearLayout.LayoutParams(dpToPx(36), dpToPx(36)).apply {
                marginStart = dpToPx(8)
            }
            setOnClickListener { confirmDeleteSingle(entry) }
        }

        card.addView(iconCircle)
        card.addView(textBlock)
        card.addView(deleteBtn)
        return card
    }

    // ============================================================
    //  CONFIRM DELETE SINGLE
    // ============================================================
    private fun confirmDeleteSingle(entry: HistoryEntity) {
        AlertDialog.Builder(this)
            .setTitle("Delete Entry")
            .setMessage("Are you sure you want to delete this entry?")
            .setPositiveButton("Delete") { _, _ ->
                executor.execute {
                    historyDao.delete(entry)
                    runOnUiThread { loadHistory() }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ============================================================
    //  CONFIRM DELETE ALL
    // ============================================================
    private fun confirmDeleteAll() {
        AlertDialog.Builder(this)
            .setTitle("Delete All History?")
            .setMessage("All entries will be permanently deleted.")
            .setPositiveButton("Delete All") { _, _ ->
                executor.execute {
                    historyDao.deleteAll()
                    runOnUiThread { loadHistory() }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun dpToPx(dp: Int): Int =
        (dp * resources.displayMetrics.density).toInt()
}