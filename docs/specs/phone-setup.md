# Setup without a computer
`WRITE_SECURE_SETTINGS` lets ScreenLess turn accessibility back on, which the barrier and bank apps need. Android never offers it in a dialog: only adb grants it. This slice does that from the phone alone, through the wireless debugging of Android 11 and later.
## Behavior
- Settings > Automatic restart, only while the permission is missing. The screen shows only the next thing to do, with the names this phone uses for its own buttons.
- Developer options off: says what to tap 7 times. Xiaomi: also asks for its extra "USB debugging (Security settings)" option, without which it refuses.
- Tapping the last step opens Settings. When the pairing code shows, a notification asks for it, so the person does not leave that screen.
- With the code, ScreenLess pairs with the same phone, grants itself the permission and usage access (to know when a bank closes), and turns wireless debugging off.
- Wrong code or refused: says so, and the person can try again. Nobody around for 10 minutes: stops.
- The command for a computer is still there, below.
## Safety
- Two fixed commands (`PhoneSetup.COMMANDS`). Nothing else is run, and no text from the person reaches a command.
- It connects only to 127.0.0.1, and ignores other phones pairing on the same Wi-Fi.
- The pairing key lives only in memory. "ScreenLess" stays in Android's list of paired devices, but nobody has its key; it can be forgotten there.
## Library
`libadb-android` (Apache-2.0), with `spake2-java` (LGPL-3.0), Bouncy Castle (MIT) and Conscrypt (Apache-2.0). JitPack is used only for the first two. They add about 15 MB to the debug APK.
## Acceptance
- [x] Android 11 and 17 emulators: from no permission to granted, with wireless debugging off at the end
- [x] Wrong code: says so, and a new one works. Right codes: 10 of 10, repeated because Android sometimes remembers an old port
- [ ] Xiaomi: the extra option, and the refusal without it
