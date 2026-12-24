package com.lr.hand2voice

import android.content.Intent
import android.media.MediaRecorder
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class RecordingActivity : AppCompatActivity() {

    private lateinit var timerText: TextView
    private lateinit var stopBtn: Button

    private var mediaRecorder: MediaRecorder? = null
    private var outputFilePath: String = ""
    private var voiceName: String = ""
    private var countDownTimer: CountDownTimer? = null

    lateinit var navHome: ImageView
    lateinit var navSign: ImageView
    lateinit var navSpeech: ImageView
    lateinit var navClone: ImageView
    lateinit var navProfile: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recording)

        voiceName = intent.getStringExtra("voiceName") ?: "MyVoice"

        timerText = findViewById(R.id.recordingTimer)
        stopBtn   = findViewById(R.id.stopBtn)

        startRecording()

        stopBtn.setOnClickListener {
            stopRecording()
        }

        navHome    = findViewById(R.id.nav_home)
        navSign    = findViewById(R.id.nav_sign)
        navSpeech  = findViewById(R.id.nav_speech)
        navClone   = findViewById(R.id.nav_clone)
        navProfile = findViewById(R.id.nav_profile)

        navHome.setOnClickListener {
            stopRecordingOnly()
            startActivity(Intent(this, HomeActivity::class.java)); finish()
        }
        navSign.setOnClickListener {
            stopRecordingOnly()
            startActivity(Intent(this, sign_to_text::class.java)); finish()
        }
        navSpeech.setOnClickListener {
            stopRecordingOnly()
            startActivity(Intent(this, SpeechStartActivity::class.java)); finish()
        }
        navClone.setOnClickListener {
            stopRecordingOnly()
            startActivity(Intent(this, VoiceCloningActivity::class.java)); finish()
        }
        navProfile.setOnClickListener {
            stopRecordingOnly()
            startActivity(Intent(this, ProfileActivity::class.java)); finish()
        }
    }

    private fun startRecording() {
        val dir = getExternalFilesDir(null) ?: filesDir
        outputFilePath = File(dir, "${voiceName}_voice.m4a").absolutePath

        mediaRecorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44100)
            setAudioEncodingBitRate(128000)
            setOutputFile(outputFilePath)
            prepare()
            start()
        }

        // ✅ 30 seconds
        countDownTimer = object : CountDownTimer(30000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsPassed = 30 - (millisUntilFinished / 1000).toInt()
                timerText.text = "Recording ${secondsPassed}s / 30s"
            }
            override fun onFinish() {
                timerText.text = "Recording Complete ✅"
                stopRecording()
            }
        }.start()
    }

    private fun stopRecording() {
        countDownTimer?.cancel()
        stopRecordingOnly()

        val intent = Intent(this, SaveVoiceActivity::class.java)
        intent.putExtra("voiceName", voiceName)
        intent.putExtra("filePath", outputFilePath)
        startActivity(intent)
        finish()
    }

    private fun stopRecordingOnly() {
        try {
            mediaRecorder?.stop()
            mediaRecorder?.release()
            mediaRecorder = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRecordingOnly()
        countDownTimer?.cancel()
    }
}