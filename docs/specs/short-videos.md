# Slice 5: short videos
- One option per item; shown only if the app is installed:
  - YouTube Shorts and Instagram Reels: only the player; the rest of the app stays available.
  - TikTok and Kwai: the whole app, since it is all short videos.
  - Chrome: short-video pages, recognized by URL.
- Turning on takes effect now; turning off, the next day. While on, it applies all day.
- Player or page: goes back to the previous screen. If it persists, goes to the home screen (in Chrome, opens another page).
- No password unlock. The password that frees the app does not free short videos.
- When in doubt, does not block: requires the player id to be visible, or the URL in the address bar.
- Reels opened from a message or from the feed in the full-screen player are blocked too. Stories are not.
## Addresses in Chrome
youtube.com/shorts, instagram.com/reel and /reels, facebook.com/reel, /reels and /share/r, snapchat.com/spotlight; all of tiktok.com and kwai.com.
The URL is read only while the option is on, to decide, and then discarded. It is ignored while being typed.
## Limits
View ids are internal and may change in an update; blocking then stops working.
Verified: YouTube 21.51.370 and Instagram 460.0.0.45.74. Other browsers are not covered.
Pages opened inside another app may show only the site, without the path: only TikTok and Kwai are recognized there.
Short videos shown inside the feed are not blocked. Moving the device date forward bypasses it.
## Acceptance (physical device)
- [x] Shorts close and YouTube stays open
- [x] Regular videos and the YouTube home screen are not affected
- [x] When off, Shorts open
- [x] Reels close, also when returning to them; Instagram feed, messages and profile open
- [x] Chrome: Shorts and TikTok close; a regular video and instagram.com open
- [ ] TikTok and Kwai close (not installed on the test device)
- [ ] Chrome when the previous page is also a short video
- [ ] Turning on and off with the switch in all of them
