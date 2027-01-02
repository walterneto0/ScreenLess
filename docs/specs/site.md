# Website
`site/`, served by GitHub Pages at <https://screenless-app.github.io/>. Plain HTML, CSS and JavaScript, with no build step, analytics or outside files.
## Story
From the screen to the light: a lit phone in the dark, whose eyes follow the pointer, falls asleep as the person scrolls, and the page opens to a landscape in daylight. Then: what the hours cost in a year, what the app does, why it exists, how to install.
- **Purpose:** the opening speaks to anyone; its own section says that ScreenLess exists to do everything for God, with self-control.
- **Bible text:** Portuguese uses Almeida (1900) with updated spelling; English, the World English Bible. Every other language quotes a public-domain translation named on the page, except Turkish, Indonesian, Hindi and Bengali: none was found, so the page gives the meaning in its own words and says so.
- **Numbers:** days = hours × 365 ÷ 16. The study is Pieh et al., BMC Medicine 2025, the same as in the app.
## Languages
The 15 of the app. Order: `?lang=`, the person's choice, the browser, English. English lives in `index.html`; the others in `lang/<code>.json`, all with the same keys. The names of app buttons must match the app's `strings.xml`.
## Installing
- Android and iPhone each have their own steps, one open at a time. The step reached is kept in the browser.
- An iPhone opens the iPhone guide; everything else opens the Android one.
- On reaching the section, the page asks the GitHub API for the newest files and links straight to them. If it does not answer, Android leads to the latest release page, which never gets old, and iPhone to the file in `index.html`: **update that one at each iPhone release**.
- The Android steps follow the first setup of the app (onboarding.md) and leave the details to it: it knows the phone and the person does not have to go back and forth.
- Play Protect may block the file where Google runs its fraud protection (Brazil, among others). The page says so and does not teach to turn it off: that is what scammers ask for.
- iPhone is marked as experimental until it is tested on a real one.
## Videos
The Android tutorial, in `video/`, in English, Portuguese and Spanish; every other language gets the English one. `VIDEOS`, at the top of `site.js`, lists the languages of each tutorial. iPhone has none yet, so its notice stays.
The Android one still shows the setup of version 0.5, and its caption says so: remove that when a new one comes.
- They are served by the site itself: no outside player, so "no tracking" stays true. Only the cover is downloaded before the person taps play.
- They come from a separate project (Remotion), already with subtitles. Before adding one, make it lighter: `ffmpeg -i in.mp4 -map_metadata -1 -vf "scale=in_range=pc:out_range=tv,format=yuv420p" -c:v libx264 -preset slow -crf 24 -tune animation -c:a aac -b:a 96k -movflags +faststart out.mp4`. The cover is a frame, as `.webp`. Each new version stays in the history forever, so do not replace them for small changes.
## Donations
By Pix, straight to the owner's account: no company in the middle and no fee added by the site. `PIX` at the top of `site.js` holds the key, a name and a city. All three are public: only a **random key** is accepted, the name is the project's and the city is just "Brasil". While the key is empty, nothing about donations shows.
- **Where:** its own section, right after the downloads. Only for who seems to be in Brazil, by the time zone, or uses Brazilian Portuguese: the page asks no outside service. `#donate` in the address always shows it. Elsewhere there is no donation yet, because Pix needs a Brazilian account.
- **Anonymous or with a name:** it only decides whether the name goes in the message. Pix always shows the payer's name to who receives, and the page says so.
- **Message:** goes inside the code (field 26-02), which has room for 37 characters after the key, name included. Accents and emoji are removed, because banks may refuse them; the window shows the message as it will be sent. Some banks do not show it.
- The page builds the "copy and paste" code and draws the QR code itself, and sends nothing anywhere. The person chooses the amount in the bank app. The bank shows the account owner's real name to the payer: no site can hide that.
- `vendor/qrcode.js` is only downloaded by who opens the window.
## Reporting errors
A button in the menu opens the repository's bug form. On phones, where the menu is hidden, it stays as an icon.
## Animations
Every animation plays both ways: scrolling back undoes it, and each demonstration restarts when it returns. The exception is the 24 h block, which stays, on purpose.
- The phone has two sets of numbers, `wake` (time) and `sleep` (scroll), and one function that draws both. Never animate its elements directly from either: they would fight, and the phone would stay asleep.
- Full-screen scenes use `lvh`, not `svh`: on phones the browser bar hides while scrolling, and a shorter scene lets the next one show at the bottom.
- The panels stick, so "in view" is not enough: `panels` counts how much the next one covers.
## Arrow to what is below
The two full-screen scenes look complete by themselves, so a round button at the bottom says that the page goes on. It stays until the first section that is not full screen. Each tap goes to the next scene.
- Who stays still for 4 seconds sees the phone look down at the arrow and dip, once, for about 2 seconds. Any scroll, tap or key stops it. Under 5 seconds, WCAG 2.2.2 asks for no pause button.
- The page never scrolls by itself: it takes control from the person and, here, would only erase the title before showing anything new.
- Another arrow, with "Donate with Pix", closes the installation section, where the empty space looked like the end of the page. It leads to the donations and only shows where they do. It dips twice each time it comes into view.
- With reduced motion there is the arrow, still. On a phone lying down there is no room, so it does not show.
## Pictures
Eight paintings and photos in `art/`, chosen by the user, with credits in `art/README.md` and on the page (one license requires it). One is drawn on opening and each time the person leaves the section and comes back; the white button brings another. None repeats until all were shown. Only the picture in use is downloaded. A new one needs a line in `PICTURES` and in the credits.
## Limits
- Without JavaScript, the page is in English, still, with every step open.
- With reduced motion, nothing moves with the scroll.
## Publishing
Address: it is free, from a GitHub organization named `screenless-app`. Its repository `screenless-app.github.io` holds a copy of `site/` at the root, and GitHub publishes its `main` branch by itself. Edit only `site/` here, then publish with `git push git@github.com:screenless-app/screenless-app.github.io.git $(git subtree split -P site):main`. The app and its releases stay in this repository.
Google Search Console: the `google-site-verification` line in `site/index.html` proves who owns the site. Keep it, or Google cancels the verification.
Before publishing, raise the three `?v=` in `site/index.html`: browsers keep files for 10 minutes, and a new page with the old style and code comes out broken.
To see it locally: `python3 -m http.server --directory site`.
