# Slice 4: uninstall barrier
## Restarting the service
- If accessibility is turned off or crashes, the app turns it back on and shows a notification. Only after it has been enabled once.
- Turned off in Settings: immediately. Crash: about 10 s. Safety net: every 15 min and when the app is opened.
- Xiaomi kills the app when it is swiped away from recents, and Android then leaves the service listed as on but stopped. Restarting needs `WRITE_SECURE_SETTINGS`; without it, the app says to turn accessibility off and on.
- Requires, once, the setup in `phone-setup.md` or, with a computer: `adb shell pm grant com.screenless android.permission.WRITE_SECURE_SETTINGS`. Without it, the app only notifies.
- On Xiaomi, first: Developer options → "USB debugging (Security settings)".
- Other accessibility services are not changed.
## Protected screens
- Leaves immediately: device admin deactivation, the ScreenLess accessibility page, the ScreenLess app info page and its uninstall dialog.
- The rest of Settings, including "Other permissions" and notifications, stays available.
## Official way out
- Request with the device password; wait 24 h, with everything active and the request cancellable; then a 1 h window.
- "Uninstall now" removes the device admin, stops the protection and opens the uninstaller.
- Without confirmation in the window, the request expires. Giving up in the Android dialog: protection returns when the window ends.
- Device without a password: the request does not ask for one; the wait still applies.
## Emergency
`adb shell "run-as com.screenless mkdir -p files; run-as com.screenless touch files/emergency"` turns off protected screens and automatic restart.
Deleting the file restores them. Requires a debug build.
## Limits
Safe mode, adb and factory reset bypass it. Recognizing screens depends on the manufacturer and is best effort.
Moving the clock forward and rebooting shortens the 24 h wait.
## Acceptance (physical device)
- [ ] Restarts after being turned off (emulator: yes) and after a crash
- [ ] The four screens are closed; the rest of Settings opens
- [ ] Request, cancellation and uninstall within the window (emulator: yes)
- [x] Emergency over adb
