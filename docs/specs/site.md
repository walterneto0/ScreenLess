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
- iPhone is marked as experimental until it is tested on a real one.
## Videos
Not made yet. Put the YouTube ids in `VIDEOS`, at the top of `site.js`: the player replaces the notice. This will be the first outside content; the footer's "no tracking" must be reviewed then.
## Donations
By Pix, straight to the owner's account: no company in the middle and no fee added by the site. Fill `PIX` at the top of `site.js` (key, name, city). While it is empty, nothing about donations shows.
- Only a **random key** is accepted. All three are public: a phone, email or CPF key would publish personal data.
- The page builds the "copy and paste" code and draws the QR code itself. The person chooses the amount in the bank app.
- `vendor/qrcode.js` is only downloaded by who opens the window.
## Animations
Every animation plays both ways: scrolling back undoes it, and each demonstration restarts when it returns. The exception is the 24 h block, which stays, on purpose.
- The phone has two sets of numbers, `wake` (time) and `sleep` (scroll), and one function that draws both. Never animate its elements directly from either: they would fight, and the phone would stay asleep.
- The panels stick, so "in view" is not enough: `panels` counts how much the next one covers.
## Pictures
Eight paintings and photos in `art/`, chosen by the user, with credits in `art/README.md` and on the page (one license requires it). One is drawn on opening and each time the person leaves the section and comes back; the white button brings another. None repeats until all were shown. Only the picture in use is downloaded. A new one needs a line in `PICTURES` and in the credits.
## Limits
- Without JavaScript, the page is in English, still, with every step open.
- With reduced motion, nothing moves with the scroll.
## Publishing
Address: it is free, from a GitHub organization named `screenless-app`. Its repository `screenless-app.github.io` holds a copy of `site/` at the root, and GitHub publishes its `main` branch by itself. Edit only `site/` here, then publish with `git push git@github.com:screenless-app/screenless-app.github.io.git $(git subtree split -P site):main`. The app and its releases stay in this repository.
Google Search Console: the `google-site-verification` line in `site/index.html` proves who owns the site. Keep it, or Google cancels the verification.
To see it locally: `python3 -m http.server --directory site`.
