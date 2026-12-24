package com.lr.hand2voice

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class SaveVoiceActivity : AppCompatActivity() {

    private lateinit var voiceNameDisplay: TextView
    private lateinit var previewBtn: Button
    private lateinit var reRecordBtn: Button
    private lateinit var saveBtn: Button

    private var mediaPlayer: MediaPlayer? = null
    private var filePath: String = ""
    private var voiceName: String = ""

    private lateinit var fishAudio: FishAudioManager       // ← ElevenLabsManager → FishAudioManager
    private lateinit var cacheManager: AudioCacheManager

    lateinit var navHome: ImageView
    lateinit var navSign: ImageView
    lateinit var navSpeech: ImageView
    lateinit var navClone: ImageView
    lateinit var navProfile: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_save_voice)

        voiceName = intent.getStringExtra("voiceName") ?: "My Voice"
        filePath  = intent.getStringExtra("filePath") ?: ""

        voiceNameDisplay = findViewById(R.id.voiceNameDisplay)
        previewBtn       = findViewById(R.id.previewBtn)
        reRecordBtn      = findViewById(R.id.reRecordBtn)
        saveBtn          = findViewById(R.id.saveBtn)

        voiceNameDisplay.text = voiceName

        fishAudio    = FishAudioManager(this)       // ← yeh badla
        cacheManager = AudioCacheManager(this)

        // ── Preview ───────────────────────────────────────────────────────
        previewBtn.setOnClickListener {
            val f = if (filePath.startsWith("content://")) {
                File(filesDir, "${voiceName}_voice.m4a")
            } else {
                File(filePath)
            }
            if (!f.exists()) {
                Toast.makeText(this, "Recording file not found", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(f.absolutePath)
                prepare()
                start()
            }
        }

        // ── Re-record ─────────────────────────────────────────────────────
        reRecordBtn.setOnClickListener {
            mediaPlayer?.release()
            val intent = Intent(this, RecordingActivity::class.java)
            intent.putExtra("voiceName", voiceName)
            startActivity(intent)
            finish()
        }

        // ── Save → Fish Audio clone + cache words ─────────────────────────
        saveBtn.setOnClickListener {
            if (filePath.isEmpty()) {
                Toast.makeText(this, "No file found", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // URI ya file path dono handle karo
            val actualFile = if (filePath.startsWith("content://")) {
                copyUriToFile(filePath)
            } else {
                File(filePath)
            }

            if (actualFile == null || !actualFile.exists()) {
                Toast.makeText(this, "Recording file not found", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // UI lock karo
            saveBtn.isEnabled     = false
            reRecordBtn.isEnabled = false
            saveBtn.text          = "⏳ Cloning voice..."

            // Step 1 — Fish Audio pe voice clone karo
            fishAudio.cloneVoice(           // ← yeh badla
                audioFile = actualFile,
                voiceName = voiceName,
                onSuccess = { voiceId ->
                    runOnUiThread {
                        saveBtn.text = "⏳ Caching words..."
                    }
                    cacheCommonWords(voiceId)
                },
                onError = { error ->
                    runOnUiThread {
                        saveBtn.isEnabled     = true
                        reRecordBtn.isEnabled = true
                        saveBtn.text          = "💾  Save"
                        Toast.makeText(this, "Error: $error", Toast.LENGTH_LONG).show()
                    }
                }
            )
        }

        // ── Bottom Navigation ─────────────────────────────────────────────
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
            startActivity(Intent(this, ProfileActivity::class.java)); finish()
        }
    }

    // ── URI se file copy karo ─────────────────────────────────────────────
    private fun copyUriToFile(uriString: String): File? {
        return try {
            val uri = Uri.parse(uriString)
            val inputStream = contentResolver.openInputStream(uri) ?: return null
            val outFile = File(filesDir, "${voiceName}_voice.m4a")
            outFile.outputStream().use { output ->
                inputStream.copyTo(output)
            }
            inputStream.close()
            outFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ── Common words cache karo ───────────────────────────────────────────
    private fun cacheCommonWords(voiceId: String) {
        val words = AudioCacheManager.COMMON_URDU_WORDS.take(100)
        var doneCount = 0

        words.forEach { word ->
            if (cacheManager.isCached(word)) {
                doneCount++
                checkAllDone(doneCount, words.size)
                return@forEach
            }

            val outputFile = cacheManager.getCacheFile(word)
            fishAudio.textToSpeech(         // ← yeh badla
                text       = word,
                voiceId    = voiceId,
                outputFile = outputFile,
                onSuccess  = {
                    doneCount++
                    runOnUiThread {
                        saveBtn.text = "⏳ $doneCount/${words.size} words ready..."
                    }
                    checkAllDone(doneCount, words.size)
                },
                onError = {
                    doneCount++
                    checkAllDone(doneCount, words.size)
                }
            )
        }
    }

    private fun checkAllDone(done: Int, total: Int) {
        if (done >= total) {
            val prefs = getSharedPreferences("VoiceProfiles", MODE_PRIVATE)
            prefs.edit()
                .putString("profile_name", voiceName)
                .putString("profile_path", filePath)
                .apply()

            runOnUiThread {
                Toast.makeText(
                    this,
                    "✅ Voice '$voiceName' is ready! Now works offline!",
                    Toast.LENGTH_LONG
                ).show()
                startActivity(Intent(this, HomeActivity::class.java))
                finish()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
    }
}