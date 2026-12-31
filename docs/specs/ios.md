# iPhone
Same rules and look as Android, within what Apple allows to an app that is free to build and install.
## Decisions
- **Free:** Apple's own blocking (Family Controls) needs the paid program, so it is not used. No capability here needs a paid account.
- **Warning:** the home screen always says that Apple limits the app on iPhone.
- **iOS 17 or later.** Code in `ios/`; nothing is shared with Android except texts and behavior.
## How blocking works
1. For each app, the user creates an automation in Shortcuts: when the app opens, run **App opened** and, if the result is true, **Show block**.
2. ScreenLess comes to the front with the block screen: time left, 5-minute unlock (two a day, with the phone's code) or nothing else.
3. A second automation, when the app closes, runs **App closed**. It gives the time of use, for the daily limit and the charts.

An app is ready only after its automation ran once. Until then it is listed under what is missing.
## Rules
As in schedules.md, 24h-block.md, daily-limit.md and unlock.md: tightening applies now, loosening tomorrow. Two simplifications:
- Limits and unlocks reset at midnight.
- "Whole phone" is "All apps in the list": an app cannot see which others are installed.

When the limit ends while the app is open, a notification tells; the block comes the next time it opens.
## Short videos
No app can see inside another on iPhone. So, with the option on:
- **Instagram and YouTube:** the app is blocked and the block screen offers the website inside ScreenLess, where short-video pages and links are removed. Messages, posts and long videos remain.
- **TikTok and Kwai:** blocked entirely, as on Android.
- **Safari:** an extension, turned on in Settings, does the same on the websites.

ScreenLess never reads what is typed on these pages; the login stays in the phone's web storage.
## Barrier
- iOS can forbid deleting apps, behind the Screen Time code. ScreenLess creates that code, the user types it once, and the app only shows it again after a request and 24 h, for 1 h.
- The guide asks to set the Apple Account recovery, so that losing ScreenLess does not lose the code.
## Limits
- Automations can be turned off in Shortcuts at any time.
- With a free Apple account, the signature must be renewed every 7 days, or the app stops opening and nothing is blocked. Three apps at most, SideStore included.
- No unlock count, notifications, categories or total time: iOS does not tell them. The comparison uses the average that the user reads in Settings.
- It does not update itself.
- Some websites may refuse to sign in inside another app; Google is known for it. YouTube still plays without an account.
- The Safari extension is on or off for all sites: it does not follow the switches in the app.
- The names of iPhone menus in the guides were not checked on a device, in any language.
## Installation
Through SideStore, as in [the guide](../ios-install.md): free, a computer only for the first time. The signature lasts 7 days and SideStore tries to renew it. ScreenLess reads the end date inside itself, sends a notification 24 hours before and shows it on the home screen; Settings always shows the date.
## Releasing
1. Raise `MARKETING_VERSION` in `ios/project.yml`, commit and push.
2. Download `ScreenLess-unsigned` from the `iOS` workflow run and unzip it once, to get the `.ipa`.
3. Publish it on GitHub with the tag `ios-v0.1` on the branch that has the code, with the `.ipa` attached, marked as **pre-release**. Otherwise it becomes the latest release and Android stops finding its own updates.
## Build
On a Mac: `ios/generate.sh`, then open `ios/ScreenLess.xcodeproj`.
## Acceptance
- [x] Rules, day changes, sessions and addresses: unit tests
- [x] Builds and opens on the simulator; light, dark, large text, Arabic
- [x] YouTube search (Chrome, phone size): Shorts removed, other videos kept
- [x] Instagram opens inside the app, signed out, without the Reels button
- [ ] Instagram signed in, TikTok, Facebook, Snapchat, and Safari itself
- [ ] On an iPhone: SideStore, renewal and its notice, automations, unlock, barrier, Safari extension
