# Nazzel Mobile (Android)

Native Android edition of **[Nazzel](https://github.com/Itsmhmod/nazzel)** — Precision Open-Source Media Downloader & Offline FFmpeg Studio, built with **Kotlin + Jetpack Compose** and powered locally by **`yt-dlp`**, **`FFmpeg 7.1`**, **`FFprobe`**, and **`aria2c`** (via `youtubedl-android`).

## Features
- **1,000+ Supported Sites:** Download 4K / 2K / 1080p / 720p video or MP3 / M4A / FLAC / Opus / WAV audio with real detected file sizes.
- **Share Sheet Integration:** Tap **Share → Nazzel** from YouTube, TikTok, Instagram, X, Facebook, or Chrome to analyze & download immediately.
- **Power-User Playlist Manager:** Range selector (`From → To`), title search, invert & reverse order, numbered folders (`Downloads/Nazzel/<Playlist>/01 - ...`), and FIFO background queue.
- **Offline FFmpeg Media Tools Studio (6 Tools):**
  1. **Offline FFmpeg Converter:** Exact Target MB (`8 MB Discord`, `16 MB WhatsApp`, `25 MB Email`, or custom MB), MP3 extract, smart compress, MP4 convert, GIF, mute, 1.5x/2x speed, and start/end trimming.
  2. **Lossless Video Merger:** Join 2+ videos into a single MP4 with zero re-encoding (`-c copy`).
  3. **Playlist Calculator:** Total duration across `1x`, `1.25x`, `1.5x`, `1.75x`, and `2x` + daily study finish estimate.
  4. **Transcript Extractor:** Clean AI-ready text + downloadable `.TXT` & `.SRT` files.
  5. **HD Cover Grabber:** Preview & save highest-resolution video thumbnail.
  6. **FFprobe Media Inspector:** Inspect codecs, resolution, container, and bitrate 100% offline.
- **3 Harmonized Themes & Arabic RTL:** Obsidian Dark, Midnight Slate, and Snow Light + instant Arabic RTL / English LTR switching.
- **Self-Healing Engine:** 1-click in-app `yt-dlp` update directly inside Settings.

## Build Locally
```bash
./gradlew assembleRelease
```
Output APK: `app/build/outputs/apk/release/app-release.apk` (`arm64-v8a`, compatible with Samsung Galaxy A35 5G and all modern 64-bit Android phones).
