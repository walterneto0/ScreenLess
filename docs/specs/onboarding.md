# First setup
ScreenLess opens only after everything it needs is granted. Until then, the app is a sequence of screens, one permission each.
## Behavior
- Welcome, one screen per permission, "All set". Each says what the permission is for, in one or two sentences, and has the button that opens the right place. It moves on by itself once granted.
- There is no way to skip. Settings stays within reach for the language, the version and asking to uninstall.
- Order: notifications, battery, usage access, background windows (Xiaomi only), automatic restart, accessibility, device admin. The last two raise the uninstall barrier, so nobody is held by an app that does not work yet.
- Restart comes before accessibility: with it granted, ScreenLess turns accessibility on itself, with one tap. If that does not work within 5 s, the button opens Settings.
- "Start using" opens the app for good. A permission lost later shows under "Needs setup" and does not close the app again.
- Updating from an earlier version: with everything granted, nothing changes. With something missing, the sequence appears; blocks already set keep working meanwhile.
## Restricted settings
Android holds back some permissions of apps installed from a file: accessibility (13 or later), usage access and device admin (15 or later). It does not tell the app about a refusal, and the option that lifts it exists only after one.
- The usage step warns that it may happen. Coming back from Settings without the permission shows how to allow it, with a button to the app info page; coming back from there shows the permission again.
- The option is inside ⋮ on Android's page and a switch in the page on Xiaomi. Its name is read from the phone.
- Once allowed, it counts for the other steps too.
## Automatic restart
The longest step, so it starts with two screens. The first says why, showing blocking on, off and on again around a visit to the bank. The second lists what the person will do, what is allowed and what is not; the command for a computer is folded there. Then one action per screen, with a drawing of the row to look for, in the names this phone uses. See phone-setup.md.
## Code
`Onboarding`, `Restart` and `Restricted` decide what to show (pure). `OnboardingScreen` shows it, with the parts in `StepParts`; `RestartSteps` is in `SetupScreen`.
## Acceptance (emulator, Android 17)
- [x] From nothing granted to the app open; reopening goes straight to the app
- [x] Each step moves on by itself; opening Settings midway keeps the place
- [x] Uninstall can be requested during the setup
- [x] Light, dark, 200% font, Arabic, German on a small screen
- [x] Refused usage access: the help appears on return, and following it grants the permission
- [ ] Xiaomi: the switch of restricted settings in the help (its name and place were read from the phone's own files)
- [ ] Xiaomi: the background windows step
- [ ] Android 11
