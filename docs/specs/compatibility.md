# Device compatibility
Target: any phone with Android 11 (API 30) or later, whatever the manufacturer or language.
## Protected screens
- The packages that show Settings, app info, device admin, accessibility and uninstall are resolved from the system, not hardcoded. Known ones stay as a fallback.
- "Force stop" and "Uninstall" labels are read from those packages, in the phone's language. English and Portuguese stay as a fallback.
- Texts are also looked up by walking the screen, because the direct search does not see inside Compose screens (Android 17 app info).
- When a screen cannot be recognized, it is not blocked. Android itself still refuses to uninstall while the device admin is active.
## Block screen
- On a slow phone, the app waits up to 3 s for the block screen before going to the home screen.
- If the manufacturer prevents the block screen, or in split screen, it still goes to the home screen.
## Background work
- Settings shows a battery shortcut while the app is under battery optimization, which can delay the automatic restart.
- The Xiaomi window permission is requested only if its permission editor exists.
## Limits
Some manufacturers have their own autostart or battery lists, with no public API: they cannot be detected.
Android 13+ hides accessibility from apps installed outside a store and `adb`: allow it in App info → menu → "Allow restricted settings".
Only Chrome is covered for short videos in browsers.
## Acceptance
- [x] Android 11, 13, 15 and 17 emulators: block screen, password unlock, app schedule, the four protected screens; other Settings pages stay open
- [x] German (Android 11): the same checks
- [x] Small screen, 720x1280 (Android 11)
- [x] Automatic restart, also after reinstalling and rebooting (Android 13)
- [x] Official uninstall within the window, to the end (Android 15)
- [ ] Phones from other manufacturers
