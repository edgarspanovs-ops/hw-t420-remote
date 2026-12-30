# Samsung HW-T420 Bluetooth Remote (Android)

A native Android (Kotlin + Jetpack Compose) Bluetooth companion remote built specifically for the **Samsung HW-T420 / HW-T420/XU** soundbar when using a phone without a built-in IR blaster.

## Download the APK
Every push to `main` runs unit tests and builds an installable Android APK via GitHub Actions:
1. Open the **Releases** page of this repository and download **`HW-T420-Remote.apk`** (or grab the artifact from the **Actions** tab).
2. Tap the downloaded `.apk` on your Android phone (allow "Install unknown apps" for your browser if prompted).

## Features
- **Live Bluetooth A2DP Monitor & Device Picker**: Auto-detects `[AV] Samsung Soundbar T4-Series` from your paired devices and provides quick reconnect / Android Bluetooth Settings access (wakes the bar when Bluetooth Power On is enabled).
- **AVRCP-Synced Volume & Mute**: Tactile hardware-style Volume `+`/`−` rocker, precision slider, quick volume presets (`20%`, `50%`, `75%`), and real-time sync with phone volume buttons.
- **Media Playback Controls**: Play/Pause, Next, Previous, and Stop via Android media key dispatch.
- **Bluetooth Audio DSP (Sound Modes & Equalizer)**: Real-time `Standard`, `Surround`, `Game`, `Smart Vocal`, and `Night Mode` presets, Subwoofer/Bass Boost slider, Surround Width (Virtualizer), and multi-band Graphic Equalizer applied to streamed Bluetooth audio.
- **Fade-Out Sleep Timer**: Smoothly fades volume down and pauses playback so the HW-T420 enters its built-in 18-minute auto-power-off standby.
- **Built-in HW-T420/XU Cheat Sheet**: Physical top-panel button shortcuts for Bluetooth pairing (`BT PAIRING`), switching inputs (`D.IN` / `BT` / `USB`), and factory reset (`INIT`).

## Build Locally
```bash
gradle testDebugUnitTest assembleDebug
```
The compiled APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
