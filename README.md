# OpenMovie Android

اپ اندروید رسمی **OpenMovie** — پوستهٔ سبک و نیتیو WebView (بدون Capacitor/TWA) دور سایت OpenMovie و پخش‌کنندهٔ تورنت آن.

| مورد | مقدار |
|---|---|
| نام نمایشی | OpenMovie |
| نام پکیج | `ir.ahmadlycan.openmovie` |
| حداقل اندروید | **۷.۰ (minSdk 24)** — targetSdk 34 |
| نسخه | `versionName = 1.0.<شمارهٔ اجرای Actions>` و `versionCode = <شمارهٔ اجرای Actions>` |
| لینک دانلود مستقیم APK | https://github.com/Ahmadlycan72/openmovie-app/releases/latest/download/OpenMovie.apk |
| سایت | https://ahmadlycan72.github.io/openmovie/ |
| پخش‌کنندهٔ تورنت | https://ahmadlycan72.github.io/openmovie-torrent/ |

## امکانات

- آیکون اپ از **لوگوی طلایی OpenMovie** و **اسپلش‌اسکرین** هماهنگ با سایت (پس‌زمینهٔ تیره + لوگو + نوشتهٔ OpenMovie)؛ روی اندروید ۱۲+ با SplashScreen سیستمی.
- **پخش تمام‌صفحهٔ ویدیو** با چرخش خودکار به افقی هنگام تمام‌صفحه و بازگشت به جهت قبلی بعد از خروج.
- **دکمهٔ برگشت هوشمند:** اول در تاریخچهٔ وب برمی‌گردد (از صفحهٔ فیلم به لیست/خانه)، اگر تاریخچه نبود (ورود مستقیم با deep link) به صفحهٔ اصلی سایت می‌رود، و فقط در خانه از اپ خارج می‌شود.
- **Deep link:**
  - لینک‌های دعوت/اشتراک‌گذاری کوتاه: `https://ahmadlycan72.github.io/t/<id>`
  - لینک مستقیم هر فیلم: `https://ahmadlycan72.github.io/openmovie/#/title/<id>`
  - اسکیم اختصاصی: `openmovie://title/<id>` و `openmovie://t/<id>`
  - همهٔ این‌ها با App Links تأییدشده (فایل `assetlinks.json` در `Ahmadlycan72.github.io/.well-known/`) داخل خود اپ باز می‌شوند، نه مرورگر.
- **پخش تورنت فعال:** صفحهٔ `openmovie-torrent` و لینک‌های مستقیم `magnet:` داخل خود اپ باز می‌شوند.
- **صفحهٔ آفلاین فارسی:** در قطعی اینترنت پیام «اتصال اینترنت برقرار نیست…» با دکمهٔ «تلاش دوباره» نشان داده می‌شود.
- دانلود فایل‌ها با `DownloadManager` در پوشهٔ Downloads، لینک‌های خارجی با مرورگر گوشی.
- بدون هیچ کتابخانهٔ خارجی جز خود اندروید و بدون هیچ کلید/توکن/.env داخل APK یا مخزن.

## ساخت خودکار (GitHub Actions)

با هر push روی `main` یا اجرای دستی workflow، JDK 17 + Gradle 8.9 + Android Gradle Plugin 8.7.3 اجرا می‌شود و `OpenMovie.apk` در Release با تگ `latest` قرار می‌گیرد. لینک ثابت:

```
https://github.com/Ahmadlycan72/openmovie-app/releases/latest/download/OpenMovie.apk
```

### کلید امضا (Keystore) — خارج از مخزن

فایل کیستور در گیت‌هاب **نیست** و در پوشهٔ محلی `C:\Users\Royan\openmovie-keys\` نگهداری می‌شود (`openmovie-release.p12` + `KEYSTORE-INFO.txt`). برای بیلد در Actions، این Secretها در مخزن ذخیره شده‌اند:

| Secret | مقدار |
|---|---|
| `KEYSTORE_BASE64` | محتوای base64 فایل p12 |
| `KEYSTORE_PASSWORD` | رمز کیستور |
| `KEY_ALIAS` | `openmovie` |
| `KEY_PASSWORD` | رمز کلید (همان رمز کیستور) |

workflow در هر اجرا کیستور را از Secret رمزگشایی می‌کند (فایل در `.gitignore` است و هرگز commit نمی‌شود). **بدون همین کیستور، آپدیت‌های بعدی روی نسخهٔ نصب‌شده نصب نمی‌شوند؛ از پوشهٔ محلی و Secretها نسخهٔ پشتیبان نگه دار.**

برای ساخت نسخهٔ جدید فقط کد را push کن؛ `versionCode` و `versionName` خودکار یکی بالا می‌روند و همان کلید امضا استفاده می‌شود.

## تغییر آدرس سایت / انتقال به سرور و دامنهٔ شخصی

آدرس‌ها در `app/src/main/res/values/strings.xml`:

```xml
<string name="start_url" translatable="false">https://ahmadlycan72.github.io/openmovie/</string>
<string name="torrent_player_url" translatable="false">https://ahmadlycan72.github.io/openmovie-torrent/</string>
<string-array name="allowed_hosts" translatable="false">
    <item>ahmadlycan72.github.io</item>
</string-array>
```

برای دامنهٔ جدید: `start_url` و `torrent_player_url` را عوض کن، دامنه را به `allowed_hosts` اضافه کن، و در `AndroidManifest.xml` `android:host` دو intent-filter را هم به دامنهٔ جدید تغییر بده. سپس فایل `assetlinks.json` را روی دامنهٔ جدید در مسیر `/.well-known/assetlinks.json` قرار بده (محتوا همان است).

## نصب روی گوشی

1. فایل `OpenMovie.apk` را از لینک بالا دانلود کن.
2. اجازهٔ «نصب از منابع نامشخص» را به برنامهٔ دانلودکننده بده.
3. Play Protect ممکن است هشدار «اپ ناشناس» بدهد؛ «Install anyway / نصب کن» را بزن.

## ساختار پروژه

```
.github/workflows/build.yml                  ساخت خودکار APK و انتشار Release
app/build.gradle                             تنظیمات اندروید (پکیج، نسخه، امضا)
app/src/main/AndroidManifest.xml             مجوزها، Activity و Intent-filterهای deep link
app/src/main/java/.../MainActivity.java      WebView، deep link، تورنت، دانلود، اسپلش، برگشت
app/src/main/res/values/strings.xml          آدرس‌ها و دامنه‌های مجاز
app/src/main/res/values*/themes.xml          تم و اسپلش (اندروید ۱۲+ هم جدا)
app/src/main/res/drawable*/                  پس‌زمینهٔ اسپلش و تصاویر لوگو
app/src/main/res/mipmap-*/                   آیکون‌ها (ساخته‌شده از لوگوی سایت)
```
