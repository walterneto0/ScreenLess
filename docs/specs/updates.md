# Updates
The app is not on a store, so it checks by itself whether there is a newer version.
- **Remote version:** the tag of the latest GitHub release (`v0.2`). A release, not the code on `main`, because only a release has an APK to install. A release without an APK is ignored.
- **When:** when the app is opened, at most every 6 hours. Tapping **Version** in Settings checks at once.
- **Newer version:** asks to update, with both versions. **Update** downloads the APK and installs it over this version, showing the progress. **Later** asks again after 24 hours; Settings keeps showing it.
- **No release published:** there is nothing newer, so Settings says it is up to date. A private repository gives the same answer.
- **No answer** (offline, GitHub error): nothing is asked; Settings says it could not check.
- **Never forced:** blocking does not depend on the version.
- **First time:** Android asks to allow installs from ScreenLess; the app opens that page and goes on when the user comes back.
- **Confirmation:** from Android 12 on, the system usually installs without asking. When it asks, the app shows the system's own dialog.
- **At the end:** installing closes the app, so a notification tells the new version. Rules, data and accessibility are kept.
- **Failure:** nothing changes in the installed version; the app says so and offers to try again.
## Safety
- Only an APK attached to a release of this repository, over HTTPS, checked against the size and SHA-256 that GitHub reports.
- Android refuses another package, another signing key or an older version.
- The install source is not disguised, so the system decides about restricted settings by itself.
## Privacy
The only use of the internet. Requests to GitHub only, to check and to download, without identifiers, usage data or phone model.
## Limits
- The repository must be public: an app cannot keep an access key secret.
- Android only installs an update signed with the same key. Releases must be built on the computer that built the installed APK, not by CI.
## Releasing
1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`, commit and push.
2. `./gradlew assembleDebug`
3. Publish a release with the tag `v` + `versionName`, on `main`, with the APK attached as `ScreenLess-<versionName>.apk`. Not as a pre-release: the app and the website only look at full ones.
## Acceptance
- [x] Newer, equal and older versions; no answer; later
- [x] The barrier lets the update be installed
- [x] Android 17: from the notice to the installed version with a real release, with the barrier on
- [ ] Same on a Xiaomi phone
