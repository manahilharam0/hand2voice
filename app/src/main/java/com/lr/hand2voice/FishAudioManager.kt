package com.lr.hand2voice

import android.content.Context
import android.util.Log
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

class FishAudioManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val apiKey = BuildConfig.FISH_AUDIO_API_KEY

    fun cloneVoice(
        audioFile: File,
        voiceName: String,
        onSuccess: (voiceId: String) -> Unit,
        onError: (String) -> Unit
    ) {
        Log.d("FishAudio", "cloneVoice called — file: ${audioFile.absolutePath}, exists: ${audioFile.exists()}")
        Log.d("FishAudio", "API Key length: ${apiKey.length}")

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("type", "tts")
            .addFormDataPart("title", voiceName)
            .addFormDataPart("train_mode", "fast")
            .addFormDataPart("visibility", "private")
            .addFormDataPart(
                "voices",
                audioFile.name,
                audioFile.asRequestBody("audio/mpeg".toMediaType())
            )
            .build()

        val request = Request.Builder()
            .url("https://api.fish.audio/model")
            .addHeader("Authorization", "Bearer $apiKey")
            .post(requestBody)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("FishAudio", "cloneVoice FAILED: ${e.message}")
                onError("Network error: ${e.message}")
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string()
                Log.d("FishAudio", "cloneVoice response: ${response.code} | $body")
                if (response.isSuccessful && body != null) {
                    try {
                        val voiceId = JSONObject(body).getString("_id")
                        Log.d("FishAudio", "Voice ID saved: $voiceId")
                        val prefs = context.getSharedPreferences("VoiceProfiles", Context.MODE_PRIVATE)
                        prefs.edit().putString("voice_id", voiceId).apply()
                        onSuccess(voiceId)
                    } catch (e: Exception) {
                        Log.e("FishAudio", "Parse error: ${e.message}")
                        onError("Parse error: ${e.message} | Body: $body")
                    }
                } else {
                    Log.e("FishAudio", "Clone failed: ${response.code} | $body")
                    onError("Clone failed: ${response.code} | $body")
                }
            }
        })
    }

    fun textToSpeech(
        text: String,
        voiceId: String,
        outputFile: File,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        Log.d("FishAudio", "TTS called — text: $text, voiceId: $voiceId")
        Log.d("FishAudio", "API Key length: ${apiKey.length}")

        val json = JSONObject().apply {
            put("text", text)
            put("reference_id", voiceId)
            put("format", "mp3")
            put("mp3_bitrate", 128)
            put("normalize", true)
            put("latency", "normal")
        }

        Log.d("FishAudio", "Request body: ${json.toString()}")

        val requestBody = json.toString()
            .toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url("https://api.fish.audio/v1/tts")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("model", "s2-pro")
            .post(requestBody)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("FishAudio", "TTS FAILED: ${e.message}")
                onError("Network error: ${e.message}")
            }

            override fun onResponse(call: Call, response: Response) {
                Log.d("FishAudio", "TTS response code: ${response.code}")
                if (response.isSuccessful) {
                    val bytes = response.body?.bytes()
                    if (bytes != null && bytes.isNotEmpty()) {
                        Log.d("FishAudio", "TTS success — bytes: ${bytes.size}")
                        FileOutputStream(outputFile).use { it.write(bytes) }
                        onSuccess()
                    } else {
                        Log.e("FishAudio", "TTS empty response")
                        onError("Empty audio response")
                    }
                } else {
                    val errBody = response.body?.string()
                    Log.e("FishAudio", "TTS error: ${response.code} | $errBody")
                    onError("TTS failed: ${response.code} | $errBody")
                }
            }
        })
    }

    fun getSavedVoiceId(): String? {
        val prefs = context.getSharedPreferences("VoiceProfiles", Context.MODE_PRIVATE)
        val id = prefs.getString("voice_id", null)
        Log.d("FishAudio", "getSavedVoiceId: $id")
        return id
    }
}