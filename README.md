<div align="center">
  <a href="https://github.com/Itsmhmod/nazzel-android">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/banner-dark.svg" />
      <source media="(prefers-color-scheme: light)" srcset="docs/assets/banner-light.svg" />
      <img alt="Nazzel Mobile — Native Android Media Downloader & Offline Video Studio" src="docs/assets/banner-dark.svg" width="100%" />
    </picture>
  </a>

  <br /><br />

  <p>
    <a href="https://github.com/Itsmhmod/nazzel-android/releases/latest">
      <img src="docs/assets/badge-download.svg" alt="Download Android APK" height="30" />
    </a>
    &nbsp;
    <a href="https://github.com/Itsmhmod/nazzel">
      <img src="docs/assets/badge-desktop.svg" alt="Nazzel Desktop for PC & Mac" height="30" />
    </a>
    &nbsp;
    <a href="LICENSE">
      <img src="docs/assets/badge-license.svg" alt="MIT License" height="30" />
    </a>
    &nbsp;
    <a href="https://github.com/Itsmhmod/nazzel-android/actions/workflows/build-apk.yml">
      <img src="https://github.com/Itsmhmod/nazzel-android/actions/workflows/build-apk.yml/badge.svg?branch=main" alt="Build Status" height="26" />
    </a>
  </p>

  <p>
    <a href="https://nazzel-web.vercel.app/"><strong>Website</strong></a> &nbsp;·&nbsp;
    <a href="#visual-tour"><strong>Screenshots</strong></a> &nbsp;·&nbsp;
    <a href="#why-nazzel-mobile"><strong>Why Nazzel?</strong></a> &nbsp;·&nbsp;
    <a href="#key-capabilities"><strong>Capabilities</strong></a> &nbsp;·&nbsp;
    <a href="#media-tools-studio"><strong>Media Tools Studio</strong></a> &nbsp;·&nbsp;
    <a href="#download"><strong>Download APK</strong></a> &nbsp;·&nbsp;
    <a href="https://nazzel-web.vercel.app/support"><strong>Support</strong></a> &nbsp;·&nbsp;
    <a href="#العربية"><strong>العربية</strong></a>
  </p>
</div>

---

## Visual Tour

<table>
  <tr>
    <td width="25%" align="center" valign="top">
      <strong>Obsidian Dark Home</strong><br /><br />
      <img src="docs/assets/screenshots/home-dark.jpg" alt="Nazzel Mobile Home — Obsidian Dark" width="100%" />
    </td>
    <td width="25%" align="center" valign="top">
      <strong>Floating Quick Share</strong><br /><br />
      <img src="docs/assets/screenshots/quick-share.jpg" alt="Floating Quick Share Overlay over YouTube" width="100%" />
    </td>
    <td width="25%" align="center" valign="top">
      <strong>Offline Media Studio</strong><br /><br />
      <img src="docs/assets/screenshots/studio-dark.jpg" alt="Media Tools Studio — 6 Utilities" width="100%" />
    </td>
    <td width="25%" align="center" valign="top">
      <strong>Arabic RTL + Light</strong><br /><br />
      <img src="docs/assets/screenshots/arabic-light.jpg" alt="Arabic RTL Snow Light Theme" width="100%" />
    </td>
  </tr>
</table>

---

## Why Nazzel Mobile?

Most Android video downloaders are bloated with full-screen ads, trackers, watermarks, or shady web views that break on WhatsApp and fail on Arabic titles.

**Nazzel Mobile** brings the calm, precision craft of **[Nazzel Desktop](https://github.com/Itsmhmod/nazzel)** to Android in a native **Kotlin + Jetpack Compose** app — with **zero ads, zero tracking, zero social login**, and automatic self-healing background updates.

| Capability | **Nazzel Mobile** | Ad-Filled Downloaders | Online Web Converters |
| :--- | :---: | :---: | :---: |
| **4K / 2K / 1080p & Lossless FLAC / WAV** | **Yes** | Capped / Watermarked | 720p Cap & Slow |
| **Floating Quick Share Overlay (1-Tap)** | **Yes** | Rare / Slow | No |
| **WhatsApp & Instagram H.264 Compatibility** | **Default ON** | Broken AV1/VP9 | Inconsistent |
| **Offline Video Studio (Target MB, Merge, GIF, Trim)** | **6 Built-in Tools** | Paid / Watermarked | Upload Limits & Privacy Risk |
| **Batch Multi-URL Paste & 2x Parallel Queue** | **Yes** | Rarely | No |
| **Full Arabic RTL (Cairo Font) + 3 Smooth Themes** | **Yes** | Broken RTL | No |
| **Ads, Trackers, Paywalls & Forced Logins** | **Zero (Open Source)** | Everywhere | Everywhere |

---

## Key Capabilities

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>Floating Quick Share Overlay</h3>
      <p>Tap <strong>Share → Nazzel</strong> directly inside YouTube, TikTok (no watermark), Instagram, Facebook, or X. A translucent bottom sheet slides over your app so you can pick quality, trim a clip, and download in the background without ever leaving what you're watching.</p>
    </td>
    <td width="50%" valign="top">
      <h3>WhatsApp-Ready &amp; Instant Gallery</h3>
      <p><strong>H.264 / AAC MP4 Compatibility Mode</strong> is enabled by default so every video plays smoothly in WhatsApp &amp; Instagram Stories. Files save directly to <code>Movies/Nazzel</code> and <code>Music/Nazzel</code> via Android MediaStore so they appear in your Gallery immediately.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Batch Multi-URL &amp; 2x Parallel Queue</h3>
      <p>Paste multiple newline-separated links at once to queue them all in one tap. Download up to <strong>2 files simultaneously</strong> with live speed, ETA, auto-resume, storage pre-checks, and a floating <strong>Mini Live Bar</strong> while browsing other tabs.</p>
    </td>
    <td width="50%" valign="top">
      <h3>Custom Filenames &amp; Smart Playlist Manager</h3>
      <p>Edit the save filename before downloading and strip <code>#hashtags</code> in 1 tap. For playlists, filter by title, pick ranges (<code>From → To</code>), reverse order, and organize into numbered folders (<code>01 - Title</code>).</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Invisible Self-Healing Engine</h3>
      <p>Zero technical jargon or manual setup. Nazzel automatically keeps its extractors fresh in the background, handles YouTube anti-bot checks and TikTok fallbacks silently, and protects Arabic/Unicode filenames from filesystem errors.</p>
    </td>
    <td width="50%" valign="top">
      <h3>120Hz Apple/Linear Craft &amp; Adaptive UI</h3>
      <p>3 smoothly cross-fading themes (<strong>Obsidian Dark</strong>, <strong>Midnight Slate</strong>, <strong>Snow Light</strong>), bundled <strong>Cairo (Arabic RTL)</strong> &amp; <strong>Inter (English LTR)</strong> fonts, Material You Monochrome icon, Dynamic-Island-style toasts, and a Tablet/Landscape <code>NavigationRail</code>.</p>
    </td>
  </tr>
</table>

---

## Media Tools Studio

Six built-in utilities right inside Nazzel Mobile — no cloud uploads, no watermarks, **100% local processing on your phone** with background foreground-service support and 1-tap cancel.

| Tool | What It Does | Runs |
| :--- | :--- | :---: |
| **Video Converter & Compressor** | Compress to **Exact Target MB** (`8 MB Discord`, `16 MB WhatsApp`, `25 MB Email`, `50 MB Telegram`, or custom MB), extract MP3, smart compress, convert to MP4, create GIFs, mute, speed (`1.5x` / `2.0x`), and trim clips. | **100% Offline** |
| **Lossless Video Merger** | Pick clips from any folder, reorder (`↑`/`↓`), and join 2+ videos into one MP4 with automatic compatibility fallback. | **100% Offline** |
| **Playlist Calculator** | Calculates total watch time across `1x`, `1.25x`, `1.5x`, `1.75x`, and `2x` speeds with custom range & daily study finish days. | Online |
| **Transcript Extractor** | Choose language (`Auto AR+EN`, `Arabic`, `English`), view word count, copy clean text, or export `.TXT` & `.SRT`. | Online |
| **HD Cover Grabber** | Fetch, preview, and save highest-resolution video thumbnails straight to your Gallery. | Online |
| **Media File Details** | Inspect format, resolution, duration, bitrate, video/audio codecs, and channels offline. | **100% Offline** |

---

## Download

Head to the **[Latest Release](https://github.com/Itsmhmod/nazzel-android/releases/latest)** and pick the APK for your Android device (**Android 7.0 – Android 15**):

| APK Build | Best For | Size |
| :--- | :--- | :---: |
| **`Nazzel-Mobile-v*-arm64-v8a.apk`** | **Recommended** — 95% of modern phones (Samsung Galaxy A/S/Z, Xiaomi, Oppo, Realme, Pixel, OnePlus) | **~65 MB** |
| **`Nazzel-Mobile-v*-armeabi-v7a.apk`** | Older or budget 32-bit Android devices | **~59 MB** |
| **`Nazzel-Mobile-v*-universal.apk`** | Universal build for any Android phone, tablet, or emulator if unsure | **~204 MB** |

> All official releases (`v4.1.0+`) are signed with the same permanent `Nazzel Mobile` release certificate and include `SHA256SUMS.txt` verification. Future updates can be checked directly inside **Settings → Check for App Updates**.

### Auto-Updates with Obtainium

Prefer Play-Store-style automatic background updates directly from GitHub Releases?

- **[Install & Auto-Track Nazzel Mobile in Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Itsmhmod/nazzel-android)**

---

## Build From Source

```bash
git clone https://github.com/Itsmhmod/nazzel-android.git
cd nazzel-android
./gradlew testReleaseUnitTest assembleRelease --no-daemon
```

Multi-ABI release APKs are generated under `app/build/outputs/apk/release/`.

---

<div dir="rtl" align="right">

## العربية

**نزّل موبايل (Nazzel Mobile)** هو تطبيق أندرويد مفتوح المصدر لتحميل الفيديوهات والصوتيات بأعلى جودة مع استوديو مونتاج وضغط أوفلاين بالكامل — **بدون إعلانات، بدون تتبع، وبدون تسجيل دخول**.

- **المشاركة السريعة من جوا التطبيقات:** اعمل **مشاركة ← نزّل** من يوتيوب أو تيك توك (بدون علامة مائية) أو إنستجرام أو فيسبوك أو X وحمّل فورًا في الخلفية من غير ما تطلع من التطبيق.
- **جاهز لواتساب والمعرض فورًا:** وضع توافق **H.264 MP4** شغّال افتراضيًا عشان الفيديوهات تشتغل وتتبعت على واتساب وإنستجرام بدون شاشة سوداء، وبتتحفظ مباشرة في `Movies/Nazzel` و `Music/Nazzel`.
- **تحميل جماعي وسريع:** الصق كذا رابط تحت بعض وحمّل **فيديوهين في نفس الوقت** مع دعم استكمال التحميل وفحص مساحة التخزين.
- **6 أدوات أوفلاين في الاستوديو:** ضغط الفيديو لحجم محدد (واتساب 16MB / ديسكورد 8MB / تيليجرام 50MB)، استخراج MP3، دمج الفيديوهات مع ترتيبها، قص وتسريع وإنشاء GIF، حاسبة قوائم التشغيل، استخراج النصوص والترجمة، جالب الغلاف HD، ومعلومات الملفات.
- **مناسب لكل أجهزة أندرويد (من أندرويد 7 لحد أندرويد 15):** حمّل نسخة **`arm64-v8a`** (حجمها ~65 MB) لمعظم الموبايلات الحديثة من [صفحة الإصدارات](https://github.com/Itsmhmod/nazzel-android/releases/latest).

</div>

---

<div align="center">
  <p><sub>Part of the <strong><a href="https://nazzel-web.vercel.app/">Nazzel Ecosystem</a></strong> (Windows · macOS · Linux · Android) · <a href="https://nazzel-web.vercel.app/support">Support Development</a> · <a href="LICENSE">MIT License</a></sub></p>
</div>
