#include <jni.h>
#include "whisper.h"
#include <string>
#include <vector>

static whisper_context* ctx = nullptr;

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_lr_hand2voice_WhisperEngine_loadModel(
        JNIEnv* env, jobject, jstring modelPath) {

    const char* path = env->GetStringUTFChars(modelPath, nullptr);
    ctx = whisper_init_from_file(path);
    env->ReleaseStringUTFChars(modelPath, path);
    return ctx != nullptr;
}

JNIEXPORT jstring JNICALL
Java_com_lr_hand2voice_WhisperEngine_transcribe(
        JNIEnv* env, jobject, jstring audioPath) {

    if (!ctx) return env->NewStringUTF("Model did not load.");

    const char* path = env->GetStringUTFChars(audioPath, nullptr);

    // Audio file read karo
    FILE* f = fopen(path, "rb");
    env->ReleaseStringUTFChars(audioPath, path);

    if (!f) return env->NewStringUTF("Audio file not found");

    fseek(f, 44, SEEK_SET); // WAV header skip
    std::vector<float> pcm;
    short sample;
    while (fread(&sample, 2, 1, f) == 1) {
        pcm.push_back(sample / 32768.0f);
    }
    fclose(f);

    // Whisper params
    whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    params.language = "ur";
    params.initial_prompt ="یہ اردو تقریر ہے۔ براہ کرم صحیح اردو الفاظ لکھیں۔";
    params.translate = false;
    params.print_progress = false;

    if (whisper_full(ctx, params, pcm.data(), pcm.size()) != 0) {
        return env->NewStringUTF("Transcription fail");
    }

    // Result collect karo
    std::string result;
    int n = whisper_full_n_segments(ctx);
    for (int i = 0; i < n; i++) {
        result += whisper_full_get_segment_text(ctx, i);
    }

    return env->NewStringUTF(result.c_str());
}

JNIEXPORT void JNICALL
Java_com_lr_hand2voice_WhisperEngine_release(
        JNIEnv* env, jobject) {
if (ctx) {
whisper_free(ctx);
ctx = nullptr;
}
}

} // extern "C"