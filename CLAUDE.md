# ScreenLess
Android, Kotlin, Compose. Installed over adb. minSdk 30. No Device Owner.
Everything in the repository is in English. UI text: `values` (English) and one `values-<code>` per language in `Languages.kt`, always all of them (docs/specs/languages.md). Talk to the user in Brazilian Portuguese.
Tests: `./gradlew testDebugUnitTest`.
Method and base decisions: skill `screenless-app` (.claude/skills). Source of third-party skills: .claude/skills/THIRD_PARTY.md.
Design: minimalist, must not look AI-generated. `xermio-app-design` guides the screens, `impeccable` simplifies and reviews, `material-3` covers Compose.
If they disagree, in this order: user decisions, `screenless-app`, the colors in `Theme.kt`, the others. No dynamic color.
Colors: primary #0EC926; alternatives #72C90E, #C9360E, #C90E40, #2F7438. In Compose, only through `Theme.kt`. Original logo: docs/design/icon.png.
Screens: `MainActivity` (navigation and data), `HomeScreen`, `AppScreen`, `SettingsScreen`, `LanguageScreen`, `UsageScreen` (chart in `UsageParts`); shared parts in `Parts.kt`. See docs/specs/design.md.
The blocking decision lives in `Rules.reason` (pure); `Policy` only gathers the data.
Current slice: 5 (docs/specs/short-videos.md): Shorts, Reels, TikTok, Kwai and Chrome; one file per app. Slice 4 (docs/specs/uninstall-barrier.md) still has items to check on a device.
Do not assume a manufacturer or language: `SystemScreens` asks the system (docs/specs/compatibility.md).
Screen time: `Usage` and `Goal` (pure) and `UsageReader` (docs/specs/usage.md). Research numbers in the app always need a source checked at the origin.
Updates: `Updates` compares with the latest GitHub release and `Updater` installs it; how to release in docs/specs/updates.md. It is the only use of the internet.
Emergency if the barrier misbehaves: `files/emergency`, see the spec.
iPhone: `ios/` (SwiftUI), free account only, so no Family Controls; see docs/specs/ios.md. Rules are pure in `ios/Core` (`swift test --package-path ios`); texts come from Android's `strings.xml` plus `ios/Tools/strings.json`, always all languages. No Mac here: only `.github/workflows/ios.yml` builds it and takes pictures of the screens. The short-video addresses are in `ShortUrls.swift`, `content.js` and Android's `Browser.kt`: change all three.
