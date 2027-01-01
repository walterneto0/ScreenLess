# Bank apps
Bank apps ask Android which accessibility services are on. Finding one from outside the store, some refuse to open, or block Pix. Ignoring the bank's events is not enough: the service must really be off.
## Behavior
- A known bank opens: accessibility is turned off, and a silent notification says so.
- The person leaves it: accessibility is turned back on, without a warning. Permission dialogs and the notification shade do not count as leaving.
- Nothing on the bank's screen is read. Android's usage events tell only which app is in front.
- A schedule, block or daily limit set on the bank itself still works.
- The list has exact package names checked on Google Play (`Banks`). A name that only looks like a bank does not count, so no other app can use it to escape a block.
## Needs
`WRITE_SECURE_SETTINGS` (granted on the phone, see `phone-setup.md`) and usage access. Without either, accessibility stays on: turning it off without being able to turn it back on would end every block.
## Limits
- While the bank is open, nothing else is blocked and the protected screens are open. It lasts until another app comes to the front (about 1 s).
- A bank may check before accessibility is off. Opening it again should be enough.
- A bank may also object to something else: device admin, developer options, USB debugging, or an app from outside the store. This does not change those.
## Acceptance
Emulator, Android 17, with a fake bank that asks Android which services are on:
- [x] On its first check, about 0.1 s after opening, it sees none
- [x] Leaving to the home screen or another app turns accessibility back on
- [x] The notification shade and turning the screen off do not count as leaving
- [x] ScreenLess stopped while inside the bank: accessibility comes back by itself
- [x] Without the permission, accessibility stays on
Physical device:
- [x] Xiaomi, Android 15: a real bank app works with ScreenLess on
