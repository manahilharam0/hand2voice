package com.lr.hand2voice

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.util.Log
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import org.tensorflow.lite.Interpreter
import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.util.*
import java.util.concurrent.Executors

class CameraActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var previewView: PreviewView
    private lateinit var resultText: TextView
    private lateinit var wordText: TextView
    private lateinit var sentenceText: TextView
    private lateinit var stopBtn: Button
    private lateinit var spaceBtn: Button
    private lateinit var clearBtn: Button
    private lateinit var speakBtn: Button
    private lateinit var backspaceBtn: Button
    private lateinit var saveBtn: Button
    private lateinit var speakToggleArrow: TextView
    private lateinit var textToSpeech: TextToSpeech
    private val handler = Handler(Looper.getMainLooper())

    private var isClonedMode = false
    private lateinit var cacheManager: AudioCacheManager

    private lateinit var suggestionLayout: LinearLayout
    private val suggestionButtons = mutableListOf<Button>()
    private lateinit var suggestionHelper: WordSuggestionHelper

    private lateinit var db: AppDatabase
    private lateinit var historyDao: HistoryDao
    private val dbExecutor = Executors.newSingleThreadExecutor()

    private val CAMERA_PERMISSION = 101
    private var cameraProvider: ProcessCameraProvider? = null
    private var lastInference = 0L
    private val INFERENCE_INTERVAL = 2000L

    private lateinit var tflite: Interpreter
    private lateinit var labels: List<String>
    private var handLandmarker: HandLandmarker? = null

    private val currentWordUrdu  = StringBuilder()
    private val fullSentenceUrdu = StringBuilder()
    private var lastDetected     = ""
    private var sameLetterCount  = 0
    private val SAME_LETTER_THRESHOLD = 2

    lateinit var navHome: ImageView
    lateinit var navSign: ImageView
    lateinit var navSpeech: ImageView
    lateinit var navClone: ImageView
    lateinit var navProfile: ImageView
    lateinit var navHistory: ImageView

    private val romanToUrdu: Map<String, String> = mapOf(
        "1-hay"    to "ح", "ain"      to "ع", "alif"     to "ا",
        "bay"      to "ب", "byeh"     to "ے", "chay"     to "چ",
        "cyeh"     to "ی", "daal"     to "د", "dal"      to "ڈ",
        "dochahay" to "ھ", "fay"      to "ف", "gaaf"     to "گ",
        "ghain"    to "غ", "hamza"    to "ء", "kaf"      to "ک",
        "khay"     to "خ", "kiaf"     to "ک", "lam"      to "ل",
        "meem"     to "م", "nuun"     to "ن", "nuungh"   to "ں",
        "pay"      to "پ", "ray"      to "ر", "say"      to "ث",
        "seen"     to "س", "sheen"    to "ش", "suad"     to "ص",
        "taay"     to "ط", "tay"      to "ت", "tuey"     to "ٹ",
        "wao"      to "و", "zaal"     to "ذ", "zaey"     to "ز",
        "zay"      to "ز", "zuad"     to "ض", "zuey"     to "ظ"
    )

    private fun toUrdu(romanLabel: String): String {
        val key = romanLabel.lowercase().trim()
        return romanToUrdu[key] ?: run {
            Log.w("LABEL_MAP", "No Urdu mapping for: '$romanLabel'")
            romanLabel
        }
    }

    // ── Saari assets/voice_cache files ki exact list ──────────────────────
    private val assetFiles = listOf(
        "ایا",
        "ابھی",
        "ابو",
        "اچھا",
        "اچھی",
        "امی",
        "بات",
        "بارش",
        "باپ",
        "پاکستان",
        "پانی چاہیے",
        "پانی",
        "چائے",
        "دروازہ",
        "دل",
        "دیکھنا",
        "سلام",
        "سوچنا",
        "فکر",
        "فون",
        "کھانا",
        "گھر جانا ہے",
        "گھر",
        "لڑکی",
        "مدد",
        "مسجد",
        "اچھی بات ہے",
        "نام"

    )

    // ── Text se best matching asset file dhundho ──────────────────────────
    private fun findBestMatch(text: String): String? {
        val t = text.trim()

        // Step 1: Exact match
        if (assetFiles.contains(t)) return t

        // Step 2: Asset file jo text mein ho ya text asset mein ho
        assetFiles.forEach { asset ->
            if (t.contains(asset) || asset.contains(t)) return asset
        }

        // Step 3: Koi ek word match karo
        assetFiles.forEach { asset ->
            val assetWords = asset.split(" ")
            val textWords  = t.split(" ")
            if (assetWords.any { aw -> textWords.any { tw -> tw == aw } }) return asset
        }

        return null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        previewView      = findViewById(R.id.cameraPreview)
        resultText       = findViewById(R.id.resultText)
        wordText         = findViewById(R.id.wordText)
        sentenceText     = findViewById(R.id.sentenceText)
        stopBtn          = findViewById(R.id.stopCameraBtn)
        spaceBtn         = findViewById(R.id.spaceBtn)
        clearBtn         = findViewById(R.id.clearBtn)
        speakBtn         = findViewById(R.id.speakBtn)
        backspaceBtn     = findViewById(R.id.backspaceBtn)
        saveBtn          = findViewById(R.id.saveBtn)
        speakToggleArrow = findViewById(R.id.speakToggleArrow)
        suggestionLayout = findViewById(R.id.suggestionLayout)

        textToSpeech     = TextToSpeech(this, this)
        tflite           = Interpreter(loadModelFile())
        labels           = loadLabels()
        suggestionHelper = WordSuggestionHelper(this)
        db               = AppDatabase.getInstance(this)
        historyDao       = db.historyDao()
        cacheManager     = AudioCacheManager(this)

        setupHandLandmarker()
        setupSuggestionButtons()
        checkCameraPermission()

        intent.getStringExtra("HISTORY_SENTENCE")?.let { historySentence ->
            fullSentenceUrdu.clear()
            fullSentenceUrdu.append(historySentence)
            sentenceText.text = historySentence
            android.widget.Toast.makeText(
                this, "Sentence loaded from History ✓",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }

        stopBtn.setOnClickListener {
            cameraProvider?.unbindAll()
            resultText.text = "Camera stopped"
        }

        spaceBtn.setOnClickListener {
            if (currentWordUrdu.isNotEmpty()) {
                fullSentenceUrdu.append(currentWordUrdu.toString()).append(" ")
                sentenceText.text = fullSentenceUrdu.toString().trim()
                currentWordUrdu.clear()
                wordText.text   = ""
                lastDetected    = ""
                sameLetterCount = 0
                updateSuggestions()
            }
        }

        backspaceBtn.setOnClickListener {
            if (currentWordUrdu.isNotEmpty()) {
                val lastCP    = currentWordUrdu.codePointBefore(currentWordUrdu.length)
                val charCount = Character.charCount(lastCP)
                currentWordUrdu.delete(currentWordUrdu.length - charCount, currentWordUrdu.length)
                wordText.text = currentWordUrdu.toString()
                updateSuggestions()
            } else if (fullSentenceUrdu.isNotEmpty()) {
                val trimmed   = fullSentenceUrdu.toString().trimEnd()
                val lastSpace = trimmed.lastIndexOf(' ')
                val lastWord  = if (lastSpace >= 0) trimmed.substring(lastSpace + 1) else trimmed
                fullSentenceUrdu.clear()
                if (lastSpace > 0) fullSentenceUrdu.append(trimmed.substring(0, lastSpace)).append(" ")
                currentWordUrdu.append(lastWord)
                wordText.text     = currentWordUrdu.toString()
                sentenceText.text = fullSentenceUrdu.toString().trim()
                updateSuggestions()
            }
        }

        clearBtn.setOnClickListener {
            currentWordUrdu.clear()
            fullSentenceUrdu.clear()
            wordText.text     = ""
            sentenceText.text = ""
            resultText.text   = "Show Sign..."
            lastDetected      = ""
            sameLetterCount   = 0
            updateSuggestions()
        }

        speakToggleArrow.setOnClickListener {
            isClonedMode = !isClonedMode
            if (isClonedMode) {
                speakBtn.text = "🎙️ Cloned Speak"
                speakBtn.backgroundTintList =
                    android.content.res.ColorStateList.valueOf(0xFF7B1FA2.toInt())
                speakToggleArrow.text = "▼"
                speakToggleArrow.setBackgroundColor(0xFF4A0080.toInt())
            } else {
                speakBtn.text = "🔊 Speak"
                speakBtn.backgroundTintList =
                    android.content.res.ColorStateList.valueOf(0xFF2E7D32.toInt())
                speakToggleArrow.text = "▲"
                speakToggleArrow.setBackgroundColor(0xFF1A5C1A.toInt())
            }
        }

        speakBtn.setOnClickListener {
            val toSpeak = (fullSentenceUrdu.toString() + currentWordUrdu.toString()).trim()
            if (toSpeak.isEmpty()) {
                android.widget.Toast.makeText(
                    this, "Please perform some signs first!",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (isClonedMode) {
                val prefs   = getSharedPreferences("VoiceProfiles", MODE_PRIVATE)
                val voiceId = prefs.getString("voice_id", null)

                if (voiceId == null) {
                    android.widget.Toast.makeText(
                        this, "Please set up Voice Clone first!",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                    return@setOnClickListener
                }

                // Step 1: Exact match
                if (cacheManager.isCached(toSpeak)) {
                    cacheManager.playAudio(toSpeak)
                    return@setOnClickListener
                }

                // Step 2: Best matching asset file
                val matched = findBestMatch(toSpeak)
                if (matched != null && cacheManager.isCached(matched)) {
                    cacheManager.playAudio(matched)
                    return@setOnClickListener
                }

                // Step 3: Koi match nahi — normal TTS
                speak(toSpeak)

            } else {
                speak(toSpeak)
            }
        }

        saveBtn.setOnClickListener {
            val toSave = (fullSentenceUrdu.toString() + currentWordUrdu.toString()).trim()
            if (toSave.isNotEmpty()) {
                dbExecutor.execute {
                    historyDao.insert(HistoryEntity(sentence = toSave))
                    runOnUiThread {
                        android.widget.Toast.makeText(
                            this, "✓ Saved to History!",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } else {
                android.widget.Toast.makeText(
                    this, "Please perform a sign first!",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }

        navHome    = findViewById(R.id.nav_home)
        navSign    = findViewById(R.id.nav_sign)
        navSpeech  = findViewById(R.id.nav_speech)
        navClone   = findViewById(R.id.nav_clone)
        navProfile = findViewById(R.id.nav_profile)
        navHistory = findViewById(R.id.nav_history)

        navHome.setOnClickListener    { startActivity(Intent(this, HomeActivity::class.java)); finish() }
        navSign.setOnClickListener    { startActivity(Intent(this, sign_to_text::class.java)); finish() }
        navSpeech.setOnClickListener  { startActivity(Intent(this, SpeechStartActivity::class.java)); finish() }
        navClone.setOnClickListener   { startActivity(Intent(this, VoiceCloningActivity::class.java)); finish() }
        navProfile.setOnClickListener { startActivity(Intent(this, ProfileActivity::class.java)); finish() }
        navHistory.setOnClickListener { startActivity(Intent(this, HistoryActivity::class.java)) }
    }

    private fun setupSuggestionButtons() {
        for (i in 0 until 4) {
            val btn = Button(this).apply {
                text      = ""
                textSize  = 15f
                setTextColor(resources.getColor(android.R.color.white, theme))
                val bg = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFF0D3B55.toInt())
                    cornerRadius = 24f
                    setStroke(2, 0xFF10BBD6.toInt())
                }
                background   = bg
                visibility   = android.view.View.GONE
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = if (i < 3) 8 else 0
                }
                setPadding(8, 12, 8, 12)
                gravity = Gravity.CENTER
            }
            btn.setOnClickListener {
                val selectedWord = btn.text.toString()
                if (selectedWord.isNotEmpty()) {
                    currentWordUrdu.clear()
                    currentWordUrdu.append(selectedWord)
                    wordText.text = currentWordUrdu.toString()
                    updateSuggestions()
                }
            }
            suggestionButtons.add(btn)
            suggestionLayout.addView(btn)
        }
    }

    private fun updateSuggestions() {
        val current     = currentWordUrdu.toString()
        val suggestions = if (current.isNotEmpty()) suggestionHelper.getSuggestions(current, 4) else emptyList()
        for (i in 0 until 4) {
            val btn = suggestionButtons[i]
            if (i < suggestions.size) {
                btn.text       = suggestions[i]
                btn.visibility = android.view.View.VISIBLE
            } else {
                btn.text       = ""
                btn.visibility = android.view.View.GONE
            }
        }
    }

    private fun setupHandLandmarker() {
        try {
            val baseOptions = BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build()
            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions).setNumHands(1)
                .setMinHandDetectionConfidence(0.5f)
                .setMinHandPresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f).build()
            handLandmarker = HandLandmarker.createFromOptions(this, options)
        } catch (e: Exception) { Log.e("MEDIAPIPE", "Setup failed: ${e.message}") }
    }

    private fun loadModelFile(): MappedByteBuffer {
        val fd = assets.openFd("psl_vit_float32.tflite")
        return FileInputStream(fd.fileDescriptor).channel.map(
            FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength
        )
    }

    private fun loadLabels(): List<String> =
        assets.open("labels.txt").bufferedReader().readLines().filter { it.isNotEmpty() }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) startCamera()
        else ActivityCompat.requestPermissions(
            this, arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) startCamera()
    }

    private fun startCamera() {
        ProcessCameraProvider.getInstance(this).addListener({
            cameraProvider = ProcessCameraProvider.getInstance(this).get()
            val preview = Preview.Builder().build()
                .also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
            analyzer.setAnalyzer(ContextCompat.getMainExecutor(this)) { processImage(it) }
            cameraProvider?.unbindAll()
            cameraProvider?.bindToLifecycle(
                this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analyzer
            )
            resultText.text = "Show Signs..."
        }, ContextCompat.getMainExecutor(this))
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Int): Bitmap {
        val m = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }

    private fun processImage(imageProxy: ImageProxy) {
        val bitmap = imageProxyToBitmap(imageProxy)
        if (bitmap != null) {
            val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees)
            if (System.currentTimeMillis() - lastInference > INFERENCE_INTERVAL) {
                val hand = cropHandRegion(rotated)
                if (hand != null) runTFLite(hand)
                else runOnUiThread { resultText.text = "Show Signs..." }
                lastInference = System.currentTimeMillis()
            }
        }
        imageProxy.close()
    }

    private fun cropHandRegion(bitmap: Bitmap): Bitmap? {
        return try {
            val lm = handLandmarker ?: return fallbackCrop(bitmap)
            val result = lm.detect(BitmapImageBuilder(bitmap).build())
            if (result.landmarks().isEmpty()) return null
            val landmarks = result.landmarks()[0]
            val iw = bitmap.width.toFloat(); val ih = bitmap.height.toFloat()
            var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE
            var maxX = Float.MIN_VALUE; var maxY = Float.MIN_VALUE
            for (l in landmarks) {
                val x = l.x() * iw; val y = l.y() * ih
                if (x < minX) minX = x; if (y < minY) minY = y
                if (x > maxX) maxX = x; if (y > maxY) maxY = y
            }
            val p = 40f
            val left   = (minX - p).coerceAtLeast(0f).toInt()
            val top    = (minY - p).coerceAtLeast(0f).toInt()
            val right  = (maxX + p).coerceAtMost(iw).toInt()
            val bottom = (maxY + p).coerceAtMost(ih).toInt()
            val w = right - left; val h = bottom - top
            if (w <= 0 || h <= 0) return null
            val cropped = Bitmap.createBitmap(bitmap, left, top, w, h)
            val sq = maxOf(w, h)
            val square = Bitmap.createBitmap(sq, sq, Bitmap.Config.ARGB_8888)
            Canvas(square).apply {
                drawColor(Color.WHITE)
                drawBitmap(cropped, ((sq - w) / 2).toFloat(), ((sq - h) / 2).toFloat(), null)
            }
            Bitmap.createScaledBitmap(square, 224, 224, true)
        } catch (e: Exception) { fallbackCrop(bitmap) }
    }

    private fun fallbackCrop(bitmap: Bitmap): Bitmap {
        val size = minOf(bitmap.width, bitmap.height)
        return Bitmap.createScaledBitmap(
            Bitmap.createBitmap(
                bitmap,
                (bitmap.width - size) / 2,
                (bitmap.height - size) / 2,
                size, size
            ), 224, 224, true
        )
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
        val yb = image.planes[0].buffer
        val ub = image.planes[1].buffer
        val vb = image.planes[2].buffer
        val ys = yb.remaining(); val us = ub.remaining(); val vs = vb.remaining()
        val nv21 = ByteArray(ys + us + vs)
        yb.get(nv21, 0, ys); vb.get(nv21, ys, vs); ub.get(nv21, ys + vs, us)
        val yuv = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
        val out = ByteArrayOutputStream()
        yuv.compressToJpeg(Rect(0, 0, image.width, image.height), 80, out)
        return BitmapFactory.decodeByteArray(out.toByteArray(), 0, out.toByteArray().size)
    }

    private fun runTFLite(bitmap: Bitmap) {
        val buf = ByteBuffer.allocateDirect(4 * 224 * 224 * 3)
            .apply { order(ByteOrder.nativeOrder()) }
        val mean = floatArrayOf(0.5f, 0.5f, 0.5f)
        val std  = floatArrayOf(0.5f, 0.5f, 0.5f)
        for (y in 0 until 224) for (x in 0 until 224) {
            val p = bitmap.getPixel(x, y)
            buf.putFloat(((p shr 16 and 0xFF) / 255f - mean[0]) / std[0])
            buf.putFloat(((p shr 8  and 0xFF) / 255f - mean[1]) / std[1])
            buf.putFloat(((p        and 0xFF) / 255f - mean[2]) / std[2])
        }
        val output = Array(1) { FloatArray(labels.size) }
        tflite.run(buf, output)
        val scores = output[0]; val maxS = scores.max()
        val exp    = scores.map { Math.exp((it - maxS).toDouble()).toFloat() }
        val sumE   = exp.sum()
        val softmax = exp.map { it / sumE }
        val idx  = softmax.indices.maxByOrNull { softmax[it] } ?: 0
        val conf = softmax[idx]; val roman = labels[idx]; val urdu = toUrdu(roman)

        runOnUiThread {
            if (conf > 0.6f) {
                resultText.text = "$urdu  ($roman)  ${(conf * 100).toInt()}%"
                if (roman == lastDetected) {
                    sameLetterCount++
                    if (sameLetterCount == SAME_LETTER_THRESHOLD) {
                        currentWordUrdu.append(urdu)
                        wordText.text   = currentWordUrdu.toString()
                        sameLetterCount = 0
                        updateSuggestions()
                    }
                } else {
                    currentWordUrdu.append(urdu)
                    wordText.text   = currentWordUrdu.toString()
                    lastDetected    = roman
                    sameLetterCount = 1
                    updateSuggestions()
                }
            } else resultText.text = "Show Signs..."
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val urdu = Locale("ur")
            val res  = textToSpeech.isLanguageAvailable(urdu)
            if (res == TextToSpeech.LANG_AVAILABLE || res == TextToSpeech.LANG_COUNTRY_AVAILABLE)
                textToSpeech.setLanguage(urdu)
            else textToSpeech.setLanguage(Locale.ENGLISH)
            textToSpeech.setPitch(1.0f)
            textToSpeech.setSpeechRate(0.9f)
        }
    }

    private fun speak(text: String) {
        if (text.isNotEmpty()) textToSpeech.speak(
            text, TextToSpeech.QUEUE_FLUSH, null, "tts_${System.currentTimeMillis()}"
        )
    }

    override fun onDestroy() {
        textToSpeech.stop(); textToSpeech.shutdown()
        tflite.close(); handLandmarker?.close()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}