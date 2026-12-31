# App language
Settings has a **Language** section: the phone's language (default) or one of the 15 the app speaks: English, Portuguese, Spanish, French, German, Italian, Indonesian, Turkish, Russian, Arabic, Hindi, Bengali, Simplified Chinese, Japanese and Korean.
## Behavior
- Each language is listed by its own name, so it can be found from any other one.
- Applies immediately to the screens, the block screen, notices and notifications. Blocks and rules do not change.
- Android 13 or later: uses the system's per-app language, so it also shows in the phone's Settings. Android 11 and 12: saved by the app; handed to the system after an upgrade.
- A phone language the app does not speak falls back to English.
- Numbers follow the language's own digits. Arabic mirrors the layout.
## Barrier
Settings stays in the phone's language whatever the app uses. `SystemScreens` reads the labels and the service description in the phone's language.
## Adding a language
Add `values-<code>/strings.xml` and one line in `Languages.kt`. A test checks that every language has every text, with the same placeholders.
## Limit
The translations were not reviewed by native speakers. On Android 11 and 12, the clock dial keeps the digits of the phone's language.
## Acceptance
- [x] Android 11 and 17 emulators: choose a language, see it at once, keep it after a restart, go back to the phone's language
- [x] Barrier closes the four protected screens with the app and the phone in different languages
- [x] Arabic mirrored; long texts fit a small screen
- [x] Block screen in the chosen language
- [ ] Upgrade from Android 12 to 13 keeps the choice (not tested)
