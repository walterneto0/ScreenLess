# Website
`site/`, served by GitHub Pages at <https://walterneto0.github.io/ScreenLess/>. Plain HTML, CSS and JavaScript, with no build step, analytics or outside files.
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
- The download links in the page work by themselves. On reaching the section, the page asks the GitHub API for the newest files. **Update the links in `index.html` at each release**, for when the API does not answer.
- iPhone is marked as experimental until it is tested on a real one.
## Videos
Not made yet. Put the YouTube ids in `VIDEOS`, at the top of `site.js`: the player replaces the notice. This will be the first outside content; the footer's "no tracking" must be reviewed then.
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
`.github/workflows/pages.yml` publishes `site/` at each push to `main` that changes it. Once, in the repository: Settings > Pages > Source > **GitHub Actions**.
To see it locally: `python3 -m http.server --directory site`.
