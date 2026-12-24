# Hand2Voice

An Android app that recognizes Pakistani Sign Language (PSL) hand gestures and converts them
into Urdu speech, and also converts spoken Urdu into text, to help deaf and hard-of-hearing
people communicate more easily.

> Final Year Project, Department of CS & IT, University of Sargodha, 2026

## Features
- Real-time hand tracking from the camera using MediaPipe
- PSL sign recognition using a Vision Transformer model (TensorFlow Lite)
- Urdu text-to-speech using the Fish Audio API
- Offline speech-to-text using Whisper.cpp
- User login and signup with Firebase Authentication
- Local history storage using Room database

## Tech Stack
Kotlin, Android (CameraX), MediaPipe, TensorFlow Lite, Whisper.cpp (C++/JNI),
Fish Audio API, Firebase, Room, OkHttp

## Dataset
https://data.mendeley.com/datasets/3pvnnckxyb/3

## Setup
1. Clone the repository and open the `Hand2Voice2` folder in Android Studio.
2. Download the model files and place them in `app/src/main/assets/`:
   - `psl_vit_float32.tflite`: https://drive.google.com/file/d/1XWAeiGdwURHNowcelF-mHzUrCu0y1Cpp/view?usp=sharing
   - `ggml-base.bin`: https://drive.google.com/file/d/1lzBDkf7cljANfLDvEc-VQz9S0KO23x4m/view?usp=sharing
3. Add your own Firebase config as `app/google-services.json`
   (see `google-services.json.example` for the format).
4. Create a `local.properties` file in the root folder and add your Fish Audio key:
   `FISH_AUDIO_API_KEY=your_key_here`
5. Sync Gradle, then build and run on an emulator or an Android phone (arm64 recommended).

## Author
Manahil Haram
Department of CS & IT, University of Sargodha