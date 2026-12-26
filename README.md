# Smart Toolkit — Android 16

A lightweight, offline English utility app built for **Infinix Hot 60 Pro** (`targetSdk 36`, `minSdk 26`).

## Direct APK Download (v1.0.1)

- **[Download UrduToolkit-Android16.apk (v1.0.1 — 93 KB)](https://github.com/askliaqatbhatti/UrduToolkit-Android16/raw/main/releases/UrduToolkit-Android16.apk)**
- **SHA-256:** `277fb4cd6aedbd9323d2aa558ab660409fce070e0717868779eaf2e700137a5a`
- **Release page:** [v1.0.1](https://github.com/askliaqatbhatti/UrduToolkit-Android16/releases/tag/v1.0.1)

## What's Fixed in v1.0.1
- Fixed startup crash (`NullPointerException` when `initTabs()` called `selectTab(0)` before dashboard views were bound).
- Converted all UI text, labels, calendar months/days, unit names, widgets, and dialogs to **English (LTR)**.
- Added extra null/exception guards across Android 16 callbacks and widget updates.

## Features
- **Home Screen Widgets (4×2 & 4×1) & Controls Dashboard:** Internet, Wi-Fi, Bluetooth, Hotspot, Flashlight (direct 1-tap toggle), Location.
- **Calendar:** Gregorian + Islamic Hijri dates, moon-sighting offset (`−2` to `+2` days), Islamic events, and local per-date notes.
- **Calculator:** Standard + Scientific mode (`sin`, `cos`, `tan`, `√`, `^`, `log`, `ln`, `π`), live preview, and history.
- **Unit Converter:** 8 categories including traditional Pakistani units (`Tola`, `Masha`, `Seer`, `Maund`, `Marla`, `Kanal`, `Yard`, `Acre`).
- **Ruler / Scale:** `cm/mm` and `in (1/16")`, vertical/horizontal toggle, draggable A/B markers, and CNIC/ATM card (`53.98 mm`) calibration.

## Build
Requires Android SDK (`platforms/android-36`, `build-tools/35.0.0`) and Java 11+:

```bash
chmod +x build_apk.sh
./build_apk.sh
```
