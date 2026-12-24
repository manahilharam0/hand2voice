package com.lr.hand2voice

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileOutputStream

class WhisperEngine(private val context: Context) {

    private var isLoaded = false

    companion object {
        init {
            System.loadLibrary("whisper")
        }
    }

    // JNI functions
    private external fun loadModel(modelPath: String): Boolean
    private external fun transcribe(audioPath: String): String
    private external fun release()

    fun initialize(): Boolean {
        return try {
            val modelFile = copyModelFromAssets()
            isLoaded = loadModel(modelFile.absolutePath)
            Log.d("WhisperEngine", "Model loaded: $isLoaded")
            isLoaded
        } catch (e: Exception) {
            Log.e("WhisperEngine", "Init failed: ${e.message}")
            false
        }
    }

    private fun copyModelFromAssets(): File {
        val outFile = File(context.filesDir, "ggml-base.bin")
        if (outFile.exists()) return outFile  // Already copied

        Log.d("WhisperEngine", "Copying model from assets...")
        context.assets.open("ggml-base.bin").use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        }
        Log.d("WhisperEngine", "Model copied: ${outFile.length() / 1024 / 1024} MB")
        return outFile
    }

    fun transcribeAudio(wavFile: File): String {
        if (!isLoaded) return "Model load nahi hua"
        return transcribe(wavFile.absolutePath)
    }

    fun destroy() {
        if (isLoaded) release()
    }
}