package com.lr.hand2voice

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class HomeActivity : AppCompatActivity() {

    lateinit var signBtn: LinearLayout
    lateinit var speechBtn: LinearLayout
    lateinit var voiceBtn: LinearLayout
    lateinit var logoutBtn: TextView

    lateinit var statSignsCard: LinearLayout
    lateinit var statAboutCard: LinearLayout        // ✅ TextView se LinearLayout kiya
    lateinit var statLearnCard: LinearLayout

    lateinit var navHome: ImageView
    lateinit var navSign: ImageView
    lateinit var navSpeech: ImageView
    lateinit var navClone: ImageView
    lateinit var navProfile: ImageView

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        auth = FirebaseAuth.getInstance()

        // ── Main Buttons ──────────────────────────────
        signBtn       = findViewById(R.id.signToTextBtn)
        speechBtn     = findViewById(R.id.speechToSignBtn)
        voiceBtn      = findViewById(R.id.voiceCloningBtn)
        logoutBtn     = findViewById(R.id.logoutBtn)
        statSignsCard = findViewById(R.id.statSignsCard)
        statAboutCard = findViewById(R.id.statAboutCard)   // ✅ ID updated
        statLearnCard = findViewById(R.id.statLearnCard)   // ✅ ID updated

        signBtn.setOnClickListener {
            startActivity(Intent(this, sign_to_text::class.java))
        }

        speechBtn.setOnClickListener {
            startActivity(Intent(this, SpeechStartActivity::class.java))
        }

        voiceBtn.setOnClickListener {
            startActivity(Intent(this, VoiceCloningActivity::class.java))
        }

        // ── Stats Cards ───────────────────────────────
        statSignsCard.setOnClickListener {
            startActivity(Intent(this, DictionaryActivity::class.java))
        }

        statAboutCard.setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }

        statLearnCard.setOnClickListener {
            startActivity(Intent(this, PracticeActivity::class.java)) // ✅ PracticeActivity
        }

        // ── Logout ────────────────────────────────────
        logoutBtn.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes, Logout") { _, _ ->
                    auth.signOut()
                    Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show()
                    val i = Intent(this, MainActivity::class.java)
                    i.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(i)
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // ── Bottom Nav ────────────────────────────────
        navHome    = findViewById(R.id.nav_home)
        navSign    = findViewById(R.id.nav_sign)
        navSpeech  = findViewById(R.id.nav_speech)
        navClone   = findViewById(R.id.nav_clone)
        navProfile = findViewById(R.id.nav_profile)

        navHome.setOnClickListener {
            // Already on home
        }

        navSign.setOnClickListener {
            startActivity(Intent(this, sign_to_text::class.java))
            finish()
        }

        navSpeech.setOnClickListener {
            startActivity(Intent(this, SpeechStartActivity::class.java))
            finish()
        }

        navClone.setOnClickListener {
            startActivity(Intent(this, VoiceCloningActivity::class.java))
            finish()
        }

        navProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }
}