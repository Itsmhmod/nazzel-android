<div align="center">

# Nazzel Mobile (نزّل) — Android

**Fast, Calm, Open-Source Media Downloader & Offline Video Studio for Android**  
Native Kotlin + Jetpack Compose companion to **[Nazzel Desktop](https://github.com/Itsmhmod/nazzel)**.

[![Latest Release](https://img.shields.io/github/v/release/Itsmhmod/nazzel-android?style=for-the-badge&color=38BDF8)](https://github.com/Itsmhmod/nazzel-android/releases/latest)
[![Build Status](https://img.shields.io/github/actions/workflow/status/Itsmhmod/nazzel-android/build-apk.yml?style=for-the-badge)](https://github.com/Itsmhmod/nazzel-android/actions)
[![Android](https://img.shields.io/badge/Android-7.0%20--%2015-22C55E?style=for-the-badge)](https://github.com/Itsmhmod/nazzel-android/releases/latest)

</div>

---

## Which APK Should I Download?

Head to the **[Releases Page](https://github.com/Itsmhmod/nazzel-android/releases/latest)** and pick the build for your phone:

| APK File | Best For | Size |
| :--- | :--- | :---: |
| **`Nazzel-Mobile-v*-arm64-v8a.apk`** | **Recommended** — 95% of modern phones (Samsung Galaxy A/S/Z, Xiaomi, Oppo, Realme, Pixel, OnePlus) | ~65 MB |
| **`Nazzel-Mobile-v*-armeabi-v7a.apk`** | Older or budget 32-bit Android phones | ~59 MB |
| **`Nazzel-Mobile-v*-universal.apk`** | Works on any Android device, tablet, or emulator if unsure | ~204 MB |

> All official releases (`v4.1.0+`) are signed with the same permanent `Nazzel Mobile` release certificate, so future updates install seamlessly right over your existing app.

---

## Key Features

- **1,000+ Supported Sites:** Download 4K / 2K / 1080p / 720p video or MP3 / M4A / FLAC / Opus / WAV audio from YouTube, TikTok (no watermark), Instagram, Facebook, X, SoundCloud, Vimeo, and more.
- **Floating Quick Share Overlay:** Tap **Share → Nazzel** inside YouTube, TikTok, Instagram, or X to pick quality or trim a clip in a translucent bottom sheet without leaving your app.
- **WhatsApp & Instagram Compatibility (H.264 MP4):** Enabled by default so downloaded videos play and share smoothly everywhere without black screens.
- **Batch Multi-URL Paste & Parallel Queue:** Paste multiple links at once and download up to **2 files simultaneously** in the background with live progress, speed, ETA, and auto-resume.
- **Custom Filename & 1-Tap `#Hashtag` Cleaner:** Rename messy social media captions before saving straight to `Movies/Nazzel` and `Music/Nazzel` (visible immediately in Gallery & WhatsApp).
- **Online Clip Trim & Playlist Manager:** Download only a specific `start → end` segment, or manage full playlists with range selection, search, reverse order, and numbered folders.
- **6 Built-in Offline Studio Tools:**
  1. **Video Converter & Compressor** (Exact Target MB for WhatsApp/Discord, MP3, Smart Compress, MP4, GIF, Mute, 1.5x/2x Speed, Trim) — runs in the background with live progress & cancel support.
  2. **Lossless Video Merger** — join 2+ clips into one MP4 with automatic compatibility fallback.
  3. **Playlist Calculator** — total watch time at `1x–2x` + daily study finish date.
  4. **Transcript Extractor** — clean copy-ready text + `.TXT` / `.SRT` export.
  5. **HD Cover Grabber** — preview and save highest-resolution thumbnails.
  6. **Media File Details** — inspect resolution, codecs, container, and bitrate 100% offline.
- **120Hz Apple/Linear Craft:** 3 smoothly cross-fading themes (**Obsidian Dark**, **Midnight Slate**, **Snow Light**), bundled **Cairo (Arabic RTL)** & **Inter (English LTR)** fonts, Material You Monochrome icon, Dynamic-Island-style floating notifications, and adaptive tablet/landscape `NavigationRail`.
- **Zero Ads, Zero Tracking, Zero Social Login:** Self-healing background updates keep extractors fresh automatically without bothering the user.

---

## العربية — نزّل موبايل

تطبيق **نزّل** مفتوح المصدر لتحميل الفيديوهات والصوتيات بأعلى جودة مع استوديو مونتاج وضغط أوفلاين بالكامل على موبايلك — **بدون إعلانات، بدون تتبع، وبدون تسجيل دخول**:

- **مشاركة سريعة من جوا التطبيقات:** اعمل **مشاركة ← نزّل** من يوتيوب أو تيك توك (بدون علامة مائية) أو إنستجرام وحمّل فورًا في الخلفية.
- **توافق واتساب وإنستجرام (H.264):** شغّال افتراضيًا عشان كل الفيديوهات تشتغل وتتبعت فورًا في المعرض وواتساب.
- **تحميل جماعي وسريع:** الصق أكتر من رابط مع بعض وحمّل فيديوهين في نفس الوقت مع دعم استكمال التحميل.
- **استوديو أوفلاين متكامل (6 أدوات):** ضغط الفيديو لحجم محدد (16MB واتساب / 8MB ديسكورد)، استخراج MP3، دمج الفيديوهات، قص، تسريع، إنشاء GIF، وحاسبة قوائم التشغيل.
- **مناسب لكل أجهزة أندرويد (من أندرويد 7 لحد أندرويد 15):** اختار نسخة `arm64-v8a` لمعظم الموبايلات الحديثة من [صفحة الإصدارات](https://github.com/Itsmhmod/nazzel-android/releases/latest).

---

## Build From Source

```bash
./gradlew testReleaseUnitTest assembleRelease --no-daemon
```

Signed multi-ABI APKs are generated under `app/build/outputs/apk/release/`.
