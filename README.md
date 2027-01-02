<p align="center">
  <img src="docs/images/logo.png" width="112" alt="ScreenLess logo">
</p>

<h1 align="center">ScreenLess</h1>

<p align="center">
  A minimalist Android app that limits screen time and is deliberately hard to bypass on impulse.
</p>

<p align="center">
  <img alt="Android 11+" src="https://img.shields.io/badge/Android-11%2B-2F7438">
  <img alt="Kotlin and Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-2F7438">
  <a href="LICENSE.md"><img alt="License: PolyForm Noncommercial 1.0.0" src="https://img.shields.io/badge/license-PolyForm%20Noncommercial-2F7438"></a>
</p>

<p align="center">
  <img src="docs/images/home.png" width="260" alt="Home screen with search, blocks and apps with rules">
  &nbsp;&nbsp;
  <img src="docs/images/blocked.png" width="260" alt="Block screen showing the time left">
</p>

## Features

- **Block an app for 24 hours**, with no cancel button.
- **Schedules** for the whole phone or for each app, including overnight. Phone, clock, banking and system tools stay available.
- **Daily limits** per app, counted only while the app is on screen.
- **Short videos:** blocks YouTube Shorts and Instagram Reels without blocking the rest of the app, TikTok and Kwai entirely, and short-video pages in Chrome.
- **Limited unlocks:** the device password lifts a block for 5 minutes, at most twice a day.
- **Screen time** by day, week and month, for each app and for the whole phone: categories, notifications, first and last use, longest break and a weekly goal, with a comparison with published research and its sources.
- **Uninstall barrier:** uninstalling takes a request, a 24-hour wait and a confirmation.
- **Any phone with Android 11 or later:** protected screens are identified from the system itself, not from a list of manufacturers.
- **15 languages**, chosen in the app: English, Portuguese, Spanish, French, German, Italian, Indonesian, Turkish, Russian, Arabic, Hindi, Bengali, Chinese, Japanese and Korean. Corrections from native speakers are welcome.
- **Updates itself** from the [releases](docs/specs/updates.md) of this repository, after asking.
- **Light and dark themes.**

Loosening a rule never shortens a block that is already running.

## Privacy

ScreenLess has no account, server, ads or analytics, and uses the internet only to look for a newer version on GitHub and download it, without sending any data about you or the phone. It uses Android's accessibility service to tell which app or page is open. What it reads is used to decide on blocking and then discarded. Screen time is optional: it needs Android's usage access, and the daily totals are kept only on the phone for 62 days, outside backups.

## Getting started

You need JDK 17 or later, the Android SDK (API 36) and a phone with Android 11 or later and USB debugging enabled.

```bash
git clone https://github.com/walterneto0/ScreenLess.git
cd ScreenLess
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

If the SDK is not found, set `ANDROID_HOME` or open the project once in Android Studio.

Then open ScreenLess: it guides you through one permission at a time, and opens once all are granted. **Automatic restart** lets the app turn its service back on by itself and bank apps work. It is set up on the phone, with no computer, on a Wi-Fi you trust. With one, this does the same:

```bash
adb shell pm grant com.screenless android.permission.WRITE_SECURE_SETTINGS
```

If the APK was not installed with `adb`, Android 13 and later may refuse to enable accessibility: open App info, tap the menu and choose **Allow restricted settings**. The app shows a shortcut to that page.

On Xiaomi phones, this command first requires **USB debugging (Security settings)** in Developer options.

> [!IMPORTANT]
> Once enabled, the barrier closes the screens used to uninstall or stop the app. Read [how to get out](docs/specs/uninstall-barrier.md), including the emergency command, before turning it on.

## Limitations

- ScreenLess holds back impulse; it is not inviolable. Safe mode, `adb` and a factory reset bypass it.
- Short-video detection relies on internal ids of other apps and may stop working when they update.
- Bank apps refuse to work next to an accessibility service from outside the store, so ScreenLess turns its own off while one is open and back on afterwards. It needs the permission above and usage access; meanwhile nothing is blocked. Without them, if a bank closes by itself, the app tells which option to turn on. See [the details](docs/specs/bank-apps.md).
- Screen recognition depends on the manufacturer. Tested on one Xiaomi phone (Android 15) and on Android 11, 13, 15 and 17 emulators; other manufacturers have not been tested yet.
- Split screen and picture-in-picture are not handled yet.

## Project structure

| Path | Contents |
|---|---|
| `app/src/main/java/com/screenless` | App code. `Rules.kt` holds the blocking decision as pure functions |
| `app/src/test` | Unit tests |
| `docs/specs` | Behavior, limits and acceptance criteria of each feature |
| `site` | [Website](https://screenless-app.github.io/), published by GitHub Pages |
| `.claude/skills` | Instructions for AI-assisted development; [third-party ones](.claude/skills/THIRD_PARTY.md) keep their own licenses |

Run the tests with `./gradlew testDebugUnitTest`.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[PolyForm Noncommercial 1.0.0](LICENSE.md). You may use, modify and share ScreenLess for free for any noncommercial purpose. Commercial use is not allowed.
