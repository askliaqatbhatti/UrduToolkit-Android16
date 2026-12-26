# اردو ٹول کٹ (Urdu Toolkit) — Android 16

ایک ہلکی پھلکی، آف لائن اور اردو RTL انٹرفیس والی اینڈرائیڈ 16 (API 36) ایپلیکیشن جو خاص طور پر **Infinix Hot 60 Pro** کے لیے بنائی گئی ہے۔

A lightweight, offline Urdu RTL Android 16 (`targetSdk 36`, `minSdk 26`) utility app built for **Infinix Hot 60 Pro**.

## براہِ راست APK ڈاؤن لوڈ / Direct APK Download

- **[UrduToolkit-Android16.apk ڈاؤن لوڈ کریں (93 KB)](https://github.com/askliaqatbhatti/UrduToolkit-Android16/raw/main/releases/UrduToolkit-Android16.apk)**
- **SHA-256:** `430e8175044a159cb2d6387f67a7e6b16a3fce1c41b7e7a15cd4bd5328bad40d`
- **Release page:** [v1.0.0](https://github.com/askliaqatbhatti/UrduToolkit-Android16/releases/tag/v1.0.0)

## فیچرز / Features

- **ہوم اسکرین وجٹس اور کوئک کنٹرولز (Home Screen Widgets — 4×2 & 4×1)**
  - انٹرنیٹ (Internet / Mobile Data)
  - وائی فائی (Wi-Fi)
  - بلوٹوتھ (Bluetooth)
  - ہاٹ سپاٹ (Hotspot)
  - فلیش لائٹ (Flashlight — **ایک ٹیپ پر براہِ راست آن/آف**)
  - لوکیشن (Location)
  - *نوٹ: اینڈرائیڈ 16 کی سیکیورٹی پالیسی کے تحت فلیش لائٹ براہِ راست ٹوگل ہوتی ہے، جبکہ باقی سسٹم کنٹرولز کے فوری پینل / سیٹنگز کھلتی ہیں۔*
- **کیلنڈر (Calendar):** عیسوی + اسلامی ہجری تاریخیں، رویتِ ہلال کے لیے `−2` تا `+2` ایڈجسٹمنٹ، اہم اسلامی مواقع، اور ہر تاریخ کے لیے مقامی نوٹس۔
- **کیلکولیٹر (Calculator):** لائیو پری ویو، ہسٹری، اور سائنسی موڈ (`sin`, `cos`, `tan`, `√`, `^`, `log`, `ln`, `π`).
- **یونٹ کنورٹر (Unit Converter):** 8 زمرے بشمول پاکستانی یونٹس (تولہ، ماشہ، سیر، من، مرلہ، کنال، گز)۔
- **پیمانہ / اسکیل (Ruler):** `cm/mm` اور `inch (1/16")`, عمودی و افقی موڈ، A/B سلائیڈر لائنیں، اور **CNIC/ATM کارڈ (`53.98 mm`) کیلیبریشن**۔

## Build

Requires Android SDK (`platforms/android-36`, `build-tools/35.0.0`) and Java 11+:

```bash
chmod +x build_apk.sh
./build_apk.sh
```
