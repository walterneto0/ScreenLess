# Permission shortcuts
For what is lost after the first setup, which asks for everything (onboarding.md).
- The home screen shows a shortcut only for what is missing: accessibility, device admin and, on Xiaomi, background windows.
- The shortcut disappears within 2 s of being granted and returns if the permission is revoked.
- Without the Xiaomi permission, a blocked app goes back to the home screen, with no block screen or password.
- Notifications and automatic restart appear only in Settings, also only while missing.
## Limit
The Xiaomi permission has no public API. If the check fails, the shortcut stays visible.
## Acceptance (physical device)
- [ ] The Xiaomi shortcut opens the right screen and disappears once granted
- [x] The block screen appears with the permission
- **Restricted settings** (Android 13 or later; which permissions, in onboarding.md): shown when the app was installed from a file and one of them is missing. Android does not tell an app whether it was already allowed, so the text says when to use it. It opens App info; the option is in its menu or, on Xiaomi, in the page.
