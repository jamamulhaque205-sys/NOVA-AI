# NOVA AI — Android starter project

This is a starter Android app project, not a compiled APK. It includes a branded chat screen and an OpenAI-compatible Chat Completions connection.

## Build an APK
1. Install Android Studio on a computer.
2. Open this folder in Android Studio.
3. Let Gradle sync and install the Android SDK Platform 35 if prompted.
4. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. The debug APK will be under `app/build/outputs/apk/debug/`.

## Configure
- Install the APK and open **Settings**.
- Enter your own OpenAI API key and model name.
- API calls require internet access and may incur charges on your provider account.
- The key is stored in the app's private SharedPreferences. For a production app, use Android Keystore-backed encrypted storage and a secure backend rather than embedding secrets in a distributed client.

## Current scope
- NOVA AI branding
- Chat interface
- OpenAI-compatible chat API call
- Local preference for model and API key

## Not implemented yet
Wake-word listening, voice recognition/TTS, Maya's proprietary services, accessibility automation, notification reading/replies, calls/messages, image/video generation, and third-party integrations. These need separate implementation, user-granted Android permissions, and in some cases provider credentials or backend services.
