package com.lr.hand2voice

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class SpeechStartActivity : AppCompatActivity() {

    lateinit var startBtn: Button

    // Bottom Navigation
    lateinit var navHome: ImageView
    lateinit var navSign: ImageView
    lateinit var navSpeech: ImageView
    lateinit var navClone: ImageView
    lateinit var navProfile: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_speech_start)

        // ================= BUTTON =================
        startBtn = findViewById(R.id.startListeningBtn)
        startBtn.setOnClickListener {
            val intent = Intent(this, ListeningActivity::class.java)
            startActivity(intent)
        }

        // ================= BOTTOM NAV =================
        navHome = findViewById(R.id.nav_home)
        navSign = findViewById(R.id.nav_sign)
        navSpeech = findViewById(R.id.nav_speech)
        navClone = findViewById(R.id.nav_clone)
        navProfile = findViewById(R.id.nav_profile)

        navHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }

        navSign.setOnClickListener {
            startActivity(Intent(this, sign_to_text::class.java))
            finish()
        }

        navSpeech.setOnClickListener {
            // already here (optional refresh)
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