package com.lr.hand2voice

import android.content.Intent
import android.content.Context
import android.media.MediaRecorder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.view.animation.AlphaAnimation
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ListeningActivity : AppCompatActivity() {

    // ============ Views ============
    private lateinit var resultText: TextView
    private lateinit var spokenText: TextView
    private lateinit var signImage: ImageView
    private lateinit var stopBtn: Button
    private lateinit var listenCard: LinearLayout
    private lateinit var resultCard: LinearLayout
    private lateinit var statusText: TextView

    // ============ Navigation ============
    private lateinit var navHome: ImageView
    private lateinit var navSign: ImageView
    private lateinit var navSpeech: ImageView
    private lateinit var navClone: ImageView
    private lateinit var navProfile: ImageView

    // ============ Recording (Whisper offline) ============
    private var recorder: MediaRecorder? = null
    private var audioFile: File? = null
    private var isListening = false
    private val handler = Handler(Looper.getMainLooper())

    // ============ Whisper Engine ============
    private lateinit var whisperEngine: WhisperEngine
    private var isModelLoaded = false

    // ============ Android SpeechRecognizer (Online) ============
    private var speechRecognizer: SpeechRecognizer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_listening)

        // Permissions
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 1)
        }

        // Views bind
        resultText = findViewById(R.id.signResult)
        spokenText = findViewById(R.id.spokenText)
        signImage  = findViewById(R.id.signImage)
        stopBtn    = findViewById(R.id.stopListeningBtn)
        listenCard = findViewById(R.id.listenCard)
        resultCard = findViewById(R.id.resultCard)
        statusText = findViewById(R.id.statusText)

        // Navigation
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

        // Result card hide
        resultCard.alpha = 0f
        listenCard.isClickable = false

        // Tap to listen
        listenCard.setOnClickListener {
            if (!isListening) startListening() else stopListening()
        }

        // Stop button
        stopBtn.setOnClickListener {
            if (isListening) stopListening()
            finish()
        }

        // Whisper background mein load karo
        loadWhisperModel()
    }

    // ============ Internet Check ============
    private fun isInternetAvailable(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // ============ Smart Start — Online ya Offline ============
    private fun startListening() {
        if (isInternetAvailable()) {
            Log.d("STT", "Internet available — Using Google SpeechRecognizer")
            startOnlineRecognition()
        } else {
            Log.d("STT", "No internet — Using Whisper offline mode")
            startOfflineRecording()
        }
    }

    private fun stopListening() {
        if (isInternetAvailable()) {
            speechRecognizer?.stopListening()
        } else {
            stopAndTranscribe()
        }
    }

    // ============ ONLINE — Android SpeechRecognizer ============
    private fun startOnlineRecognition() {
        isListening = true
        statusText.text = "🔴 Listening... "
        spokenText.text = "..."
        resultCard.animate().alpha(0f).setDuration(200).start()

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ur-PK")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                statusText.text = "🔴  Speak..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                statusText.text = "⏳ Processing..."
                isListening = false
            }
            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Could not understand — please speak again"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error — try offline mode"
                    SpeechRecognizer.ERROR_AUDIO -> "Audio error"
                    else -> "Error: $error"
                }
                runOnUiThread {
                    statusText.text = "⚠️ $msg"
                    isListening = false
                    listenCard.isClickable = true
                }
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull() ?: ""
                Log.d("STT", "Online result: $transcript")
                runOnUiThread {
                    if (transcript.isNotEmpty()) {
                        spokenText.text = transcript
                        processTranscript(transcript)
                    } else {
                        statusText.text = "⚠️ Could not understand anything"
                    }
                    statusText.text = "Tap to speak again"
                    listenCard.isClickable = true
                    isListening = false
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        speechRecognizer?.startListening(intent)
    }

    // ============ OFFLINE — Whisper ============
    private fun loadWhisperModel() {
        statusText.text = "⏳ Loading model..."
        listenCard.isClickable = false

        Thread {
            whisperEngine = WhisperEngine(this)
            isModelLoaded = whisperEngine.initialize()

            runOnUiThread {
                if (isModelLoaded) {
                    statusText.text = "Tap to speak again"
                    listenCard.isClickable = true
                } else {
                    statusText.text = "❌  Model failed to load"
                }
            }
        }.start()
    }

    private fun startOfflineRecording() {
        audioFile = File(cacheDir, "speech_input.m4a")

        recorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(16000)
            setAudioChannels(1)
            setOutputFile(audioFile!!.absolutePath)
            prepare()
            start()
        }

        isListening = true
        statusText.text = "🔴 Listening... — Tap to stop"
        spokenText.text = "..."
        resultCard.animate().alpha(0f).setDuration(200).start()
        Log.d("STT", "Offline recording started")
    }

    private fun stopAndTranscribe() {
        stopRecording()

        val m4aFile = audioFile ?: run {
            statusText.text = "Audio file not found"
            return
        }

        statusText.text = "⏳ Transcribing..."
        listenCard.isClickable = false

        Thread {
            try {
                val wavFile = File(cacheDir, "speech_input.wav")
                convertM4aToWav(m4aFile, wavFile)

                val result = whisperEngine.transcribeAudio(wavFile)
                Log.d("STT", "Offline result: $result")

                runOnUiThread {
                    val transcript = result.trim()
                    if (transcript.isNotEmpty()) {
                        spokenText.text = transcript
                        processTranscript(transcript)
                    } else {
                        statusText.text = "⚠️ Could not understand — please speak again"
                    }
                    statusText.text = "Tap to speak again"
                    listenCard.isClickable = true
                }
            } catch (e: Exception) {
                Log.e("STT", "Transcribe error: ${e.message}")
                runOnUiThread {
                    statusText.text = "❌ Error: ${e.message}"
                    listenCard.isClickable = true
                }
            }
        }.start()
    }

    private fun stopRecording() {
        try {
            recorder?.stop()
            recorder?.release()
        } catch (e: Exception) {
            Log.e("STT", "Stop error: ${e.message}")
        }
        recorder = null
        isListening = false
    }

    // ============ M4A to WAV ============
    private fun convertM4aToWav(m4aFile: File, wavFile: File) {
        val extractor = android.media.MediaExtractor()
        extractor.setDataSource(m4aFile.absolutePath)

        var audioTrack = -1
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            if (format.getString(android.media.MediaFormat.KEY_MIME)
                    ?.startsWith("audio/") == true) {
                audioTrack = i
                break
            }
        }

        if (audioTrack < 0) throw IOException("Audio track not found")

        extractor.selectTrack(audioTrack)
        val format = extractor.getTrackFormat(audioTrack)

        val codec = android.media.MediaCodec.createDecoderByType(
            format.getString(android.media.MediaFormat.KEY_MIME)!!
        )
        codec.configure(format, null, null, 0)
        codec.start()

        val pcmData = mutableListOf<Short>()
        val bufferInfo = android.media.MediaCodec.BufferInfo()
        var isDone = false

        while (!isDone) {
            val inIndex = codec.dequeueInputBuffer(10000)
            if (inIndex >= 0) {
                val buffer = codec.getInputBuffer(inIndex)!!
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) {
                    codec.queueInputBuffer(inIndex, 0, 0, 0,
                        android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    isDone = true
                } else {
                    codec.queueInputBuffer(inIndex, 0, sampleSize,
                        extractor.sampleTime, 0)
                    extractor.advance()
                }
            }

            val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10000)
            if (outIndex >= 0) {
                val outBuffer = codec.getOutputBuffer(outIndex)!!
                outBuffer.order(ByteOrder.LITTLE_ENDIAN)
                while (outBuffer.remaining() >= 2) {
                    pcmData.add(outBuffer.short)
                }
                codec.releaseOutputBuffer(outIndex, false)
            }
        }

        codec.stop()
        codec.release()
        extractor.release()
        writeWavFile(wavFile, pcmData, 16000)
    }

    private fun writeWavFile(file: File, pcm: List<Short>, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray())
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray())
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(1)
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2)
        buffer.putShort(2)
        buffer.putShort(16)
        buffer.put("data".toByteArray())
        buffer.putInt(dataSize)
        for (s in pcm) buffer.putShort(s)
        file.writeBytes(buffer.array())
    }

    // ============ Process Transcript → Sign Image ============
    private fun processTranscript(text: String) {
        val lower = text.lowercase().trim()

        val (urduSentence, imageRes) = when {
            lower.contains("salam") || lower.contains("assalam") ||
                    lower.contains("salaam") || lower.contains("سلام") ->
                Pair("السلام علیکم", R.drawable.hand_logo)
            lower.contains("pani") || lower.contains("paani") ||
                    lower.contains("پانی") ->
                Pair("مجھے پانی چاہیے", R.drawable.pani)
            lower.contains("khana") || lower.contains("khaana") ||
                    lower.contains("کھانا") ->
                Pair("مجھے کھانا چاہیے", R.drawable.khana)
            lower.contains("madad") || lower.contains("مدد") ->
                Pair("مجھے مدد چاہیے", R.drawable.madad)
            lower.contains("chai") || lower.contains("chay") ||
                    lower.contains("چائے") ->
                Pair("مجھے چائے چاہیے", R.drawable.chai)
            lower.contains("doctor") || lower.contains("daktar") ||
                    lower.contains("ڈاکٹر") ->
                Pair("مجھے ڈاکٹر چاہیے", R.drawable.doctor)
            lower.contains("ghar") || lower.contains("گھر") ->
                Pair("گھر جانا ہے", R.drawable.ghar)
            lower.contains("theek nahi") || lower.contains("ٹھیک نہیں") ->
                Pair("یہ ٹھیک نہیں ہے", R.drawable.theek_nahi)
            lower.contains("theek ho") || lower.contains("theek hain") ||
                    lower.contains("ٹھیک ہیں") ->
                Pair("آپ ٹھیک ہیں", R.drawable.aap_theek)
            lower.contains("ruk") || lower.contains("ruko") ||
                    lower.contains("رک") ->
                Pair("تھوڑا رک جائیے", R.drawable.ruk)

            lower.contains("darwaza") || lower.contains("دروازہ") ->
                Pair("دروازہ بند کریں", R.drawable.darwaza)
            lower.contains("sona") || lower.contains("neend") ||
                    lower.contains("سونا") || lower.contains("نیند") ->
                Pair("مجھے سونا ہے", R.drawable.sona)
            lower.contains("shor") || lower.contains("شور") ->
                Pair("شور مت کریں", R.drawable.shor)
            lower.contains("sabar") || lower.contains("sabr") ||
                    lower.contains("صبر") ->
                Pair("صبر کریں", R.drawable.sabar)
            lower.contains("zaroor") || lower.contains("ضرور") ->
                Pair("ضرور مدد کروں گا", R.drawable.zaroor)
            lower.contains("kaise") || lower.contains("kaisi") ||
                    lower.contains("کیسے") ->
                Pair("آپ کیسے ہیں", R.drawable.kaise)
            lower.contains("fikar") || lower.contains("chinta") ||
                    lower.contains("فکر") ->
                Pair("فکر نہ کریں", R.drawable.fikar)
            lower.contains("qareeb") || lower.contains("قریب") ->
                Pair("قریب آئیے", R.drawable.qareeb)
            lower.contains("haal") || lower.contains("حال") ->
                Pair("کیا حال ہے", R.drawable.haal)
            lower.contains("theek hai") || lower.contains("haan theek") ||
                    lower.contains("ٹھیک ہے") ->
                Pair("ہاں ٹھیک ہے", R.drawable.theek_hai)
            lower.contains("nahi") || lower.contains("nahin") ||
                    lower.contains("نہیں") ->
                Pair("نہیں چاہیے", R.drawable.nahi)
            lower.contains("phone") || lower.contains("call") ||
                    lower.contains("فون") ->
                Pair("مجھے فون کر دینا", R.drawable.phone_kar_dena)
            lower.contains("shukriya") || lower.contains("thank") ||
                    lower.contains("شکریہ") ->
                Pair("آپ کا بہت بہت شکریہ", R.drawable.shukriya)

            lower.contains("ghusal") || lower.contains("bathroom") ||
                    lower.contains("toilet") || lower.contains("غسل") ->
                Pair("میں غسل خانے جانا چاہتا ہوں", R.drawable.ghusal_khana)
            lower.contains("pyaar") || lower.contains("mohabbat") ||
                    lower.contains("پیار") ->
                Pair("میں تم سے پیار کرتا ہوں", R.drawable.pyaar)
            lower.contains("paise") || lower.contains("paisa") ||
                    lower.contains("پیسے") ->
                Pair("مجھے پیسے چاہیے", R.drawable.paisay)
            lower.contains("sun") || lower.contains("سن") ->
                Pair("آپ سن رہے ہیں", R.drawable.sun)
            else ->
                Pair(text, R.drawable.hand_logo)
        }

        signImage.setImageResource(imageRes)
        val imgFade = AlphaAnimation(0f, 1f).apply {
            duration = 600
            fillAfter = true
        }
        signImage.startAnimation(imgFade)
        resultCard.animate().alpha(1f).setDuration(400).start()
        animateWordByWord(urduSentence)
    }

    // ============ Word by Word Animation ============
    private fun animateWordByWord(sentence: String) {
        val words = sentence.split(" ")
        resultText.text = ""
        words.forEachIndexed { index, word ->
            handler.postDelayed({
                val current = resultText.text.toString()
                resultText.text = if (current.isEmpty()) word else "$current $word"
                val fadeIn = AlphaAnimation(0f, 1f).apply {
                    duration = 500
                    fillAfter = true
                }
                resultText.startAnimation(fadeIn)
            }, index * 700L)
        }
    }

    // ============ Lifecycle ============
    override fun onDestroy() {
        super.onDestroy()
        if (isListening) stopRecording()
        speechRecognizer?.destroy()
        if (::whisperEngine.isInitialized) whisperEngine.destroy()
        handler.removeCallbacksAndMessages(null)
    }

    override fun onBackPressed() {
        if (isListening) stopListening()
        finish()
    }
}