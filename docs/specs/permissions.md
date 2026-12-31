# Permission shortcuts
- The home screen shows a shortcut only for what is missing: accessibility, device admin and, on Xiaomi, background windows.
- The shortcut disappears within 2 s of being granted and returns if the permission is revoked.
- Without the Xiaomi permission, a blocked app goes back to the home screen, with no block screen or password.
- Notifications and automatic restart appear only in Settings, also only while missing.
## Limit
The Xiaomi permission has no public API. If the check fails, the shortcut stays visible.
## Acceptance (physical device)
- [ ] The Xiaomi shortcut opens the right screen and disappears once granted
- [x] The block screen appears with the permission
