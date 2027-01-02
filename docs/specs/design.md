# Screen redesign
Changes the presentation. Blocking rules stay the same.
## Why
Actions for the same app were split across two screens (24 h on one, schedule and limit on the other), the list mixed notices, settings and apps with equal weight, and finding an app meant scrolling through everything.
## Structure
- **First setup:** one permission per screen, before anything else (onboarding.md).
- **Home:** the first line answers "what is blocked right now?". Then: pinned search, missing essential permissions, screen time today (number and hours, the one highlight of the screen), blocks (whole phone and short videos), apps with rules and other apps.
- **App:** usage (see usage.md), schedule, daily limit, whether the whole-phone block applies and, at the bottom, block for 24 h. "Whole phone" uses the same screen with only the schedule.
- **Settings:** grouped rows with an outline icon: what is missing (only while missing), language, version and, last, uninstall.
- **Blocked app:** name, time left, go to the home screen and, less prominent, unlock.
## Search
- Filters while typing, ignoring accents and case; also covers short videos.
- Back clears the search. With no results, the screen says so and offers to clear it.
## Visual rules
- Lists instead of cards; hierarchy through text weight and color; no decoration.
- Flat lists are for apps. What is missing, blocks, Settings and the screen time comparison are grouped: their rows are of different kinds, so each group sits on one tonal surface (Material segmented list). No cards inside, no shadows. Icons are neutral; orange only on the icon of what is missing.
- Green only for what is on and for the main action; crimson only for block time and removal; orange only for what needs setup.
- A change that applies later always says when.
- Touch targets of 48 dp or more; text follows the system font size.
## Languages
English is the default (`values`). See languages.md.
## Acceptance (emulator, Android 17)
- [x] 24 h block, schedule, limit, whole-phone block and short videos work from the new screens
- [x] Search with accents, no results and clear
- [x] Light, dark, 200% font, English and Portuguese
- [x] Nothing hidden by the keyboard or system bars
- [ ] Check the screens on a physical device
## Limit
In landscape, the keyboard covers "Save" in the schedule dialog until it is closed.
