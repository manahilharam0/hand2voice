package com.lr.hand2voice

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class sign_to_text : AppCompatActivity() {

    lateinit var startCameraBtn: LinearLayout

    // Bottom navigation
    lateinit var navHome: ImageView
    lateinit var navSign: ImageView
    lateinit var navSpeech: ImageView
    lateinit var navClone: ImageView
    lateinit var navProfile: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_sign_to_text)

        startCameraBtn = findViewById(R.id.startCameraBtn)

        startCameraBtn.setOnClickListener {

            val intent = Intent(this, CameraActivity::class.java)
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
        }  // do nothing OR refresh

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

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->

            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }
    }
}