package com.lr.hand2voice

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class VoiceCloningActivity : AppCompatActivity() {

    private lateinit var voiceName: EditText
    private lateinit var uploadOption: LinearLayout

    private lateinit var navHome: ImageView
    private lateinit var navSign: ImageView
    private lateinit var navSpeech: ImageView
    private lateinit var navClone: ImageView
    private lateinit var navProfile: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_voice_cloning)

        voiceName = findViewById(R.id.voiceName)
        uploadOption = findViewById(R.id.uploadOption)

        // ✅ ONLY upload option (record removed)
        uploadOption.setOnClickListener {

            val name = voiceName.text.toString().trim()

            if (name.isEmpty()) {
                Toast.makeText(this, "Please enter Voice Profile Name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "audio/*"
            startActivityForResult(intent, REQUEST_PICK_AUDIO)
        }

        // ── Bottom Navigation ──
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
            startActivity(Intent(this, SpeechStartActivity::class.java))
            finish()
        }

        navClone.setOnClickListener {
            // already here
        }

        navProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_PICK_AUDIO && resultCode == RESULT_OK) {

            val uri = data?.data ?: return
            val name = voiceName.text.toString().trim()

            val prefs = getSharedPreferences("VoiceProfiles", MODE_PRIVATE)
            prefs.edit()
                .putString("profile_name", name)
                .putString("profile_uri", uri.toString())
                .apply()

            Toast.makeText(this, "Voice '$name' uploaded!", Toast.LENGTH_LONG).show()

            val i = Intent(this, SaveVoiceActivity::class.java)
            i.putExtra("voiceName", name)
            i.putExtra("filePath", uri.toString())
            startActivity(i)
        }
    }

    companion object {
        const val REQUEST_PICK_AUDIO = 101
    }
}