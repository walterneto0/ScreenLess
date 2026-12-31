# Updates
The app is not on a store, so it checks by itself whether there is a newer version.
- **Remote version:** the tag of the latest GitHub release (`v0.2`). A release, not the code on `main`, because only a release has an APK to install.
- **When:** when the app is opened, at most every 6 hours. Tapping **Version** in Settings checks at once.
- **Newer version:** asks to update, with both versions. **Update** opens the release page in the browser. **Later** asks again after 24 hours; Settings keeps showing it.
- **No release published:** there is nothing newer, so Settings says it is up to date. A private repository gives the same answer.
- **No answer** (offline, GitHub error): nothing is asked; Settings says it could not check.
- **Never forced:** blocking does not depend on the version.
## Privacy
The only use of the internet. One request to GitHub, without identifiers, usage data or phone model.
## Limits
- The repository must be public: an app cannot keep an access key secret.
- Android only installs an update signed with the same key. Releases must be built on the computer that built the installed APK, not by CI.
## Releasing
1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`, commit and push.
2. `./gradlew assembleDebug`
3. `gh release create v0.2 app/build/outputs/apk/debug/app-debug.apk --generate-notes`
## Acceptance
- [x] Newer, equal and older versions; no answer; later
- [x] The barrier lets the update be installed
