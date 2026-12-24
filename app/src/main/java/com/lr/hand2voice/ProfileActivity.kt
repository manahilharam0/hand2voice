package com.lr.hand2voice

import android.accounts.AccountManager
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

class ProfileActivity : AppCompatActivity() {

    lateinit var navHome: ImageView
    lateinit var navSign: ImageView
    lateinit var navSpeech: ImageView
    lateinit var navClone: ImageView
    lateinit var navProfile: ImageView

    private val dbExecutor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val avatarText       = findViewById<TextView>(R.id.avatarText)
        val userNameText     = findViewById<TextView>(R.id.userName)
        val userEmailText    = findViewById<TextView>(R.id.userEmail)
        val memberSinceValue = findViewById<TextView>(R.id.memberSinceValue)
        val translationValue = findViewById<TextView>(R.id.translationValue)
        val voiceProfileText = findViewById<TextView>(R.id.voiceProfileValue)

        // ── Member Since — pehli baar app open ki date ────────────────────
        val appPrefs = getSharedPreferences("AppPrefs", MODE_PRIVATE)
        val firstOpen = appPrefs.getLong("first_open", 0L)
        if (firstOpen == 0L) {
            appPrefs.edit().putLong("first_open", System.currentTimeMillis()).apply()
        }
        val dateToShow = if (firstOpen == 0L) System.currentTimeMillis() else firstOpen
        val sdf = SimpleDateFormat("MMMM d, yyyy", Locale.ENGLISH)
        memberSinceValue.text = sdf.format(Date(dateToShow))

        // ── User Name & Email — Google account se ─────────────────────────
        var userName  = "Laiba Rao"
        var userEmail = "Laibarao449@gmail.com"
        try {
            val accounts = AccountManager.get(this).accounts
            val googleAcc = accounts.firstOrNull { it.type == "com.google" }
            if (googleAcc != null) {
                userEmail = googleAcc.name
                userName  = googleAcc.name.substringBefore("@")
                    .replaceFirstChar { it.uppercase() }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        userNameText.text  = userName
        userEmailText.text = userEmail
        avatarText.text    = userName.first().uppercase()

        // ── Translation Completed — Room DB se history count ──────────────
        val db = AppDatabase.getInstance(this)
        dbExecutor.execute {
            val count = db.historyDao().getCount()
            runOnUiThread {
                translationValue.text = count.toString()
            }
        }

        // ── Voice Profile ─────────────────────────────────────────────────
        val prefs = getSharedPreferences("VoiceProfiles", MODE_PRIVATE)
        val profileName = prefs.getString("profile_name", null)
        voiceProfileText.text = if (profileName != null) "✅ $profileName" else "None"

        // ── Bottom Nav ────────────────────────────────────────────────────
        navHome    = findViewById(R.id.nav_home)
        navSign    = findViewById(R.id.nav_sign)
        navSpeech  = findViewById(R.id.nav_speech)
        navClone   = findViewById(R.id.nav_clone)
        navProfile = findViewById(R.id.nav_profile)

        navHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java)); finish()
        }
        navSign.setOnClickListener {
            startActivity(Intent(this, sign_to_text::class.java)); finish()
        }
        navSpeech.setOnClickListener {
            startActivity(Intent(this, SpeechStartActivity::class.java)); finish()
        }
        navClone.setOnClickListener {
            startActivity(Intent(this, VoiceCloningActivity::class.java)); finish()
        }
        navProfile.setOnClickListener {
            // already here
        }
    }
}