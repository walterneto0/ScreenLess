# Screen time
Tapping an app shows how long it was used, above its rules. **Screen time**, at the top of the home screen, shows the whole phone and a second tab that compares it with research.
## Usage
- **Day:** today by hour. **Week:** last 7 days. **Month:** last 30 days. Tapping a bar shows its value.
- The number is today's total or the daily average. The average leaves today out, because it is not over, unless it is the only day.
- With a full previous period, says how much it went up or down.
- Whole phone: also phone unlocks and the apps used most. One app: how many times it was opened.
- **Day facts:** first use (from 05:00 on), last use, longest time without the phone and notifications. Of today, of the touched day, or the average. On today, the last use is yesterday's.
- **Categories:** the one each app or its store declares, with Android's own name for it. Without one: other apps.
- **Dashed line:** the app's current daily limit or, for the whole phone, the weekly goal per day. Only on the charts by day.
- **Notifications:** only those that made a sound, vibrated or popped up, from the same events; no access to their content.
- The home screen of the phone does not count. In split screen both apps count, but the phone total counts that time once.
## Data
- Needs Android's usage access. The shortcut only shows while it is missing.
- Android keeps detailed events for a few days only, so ScreenLess saves one total per day, for 62 days. The first month fills up over time; a day without data is left empty, never estimated.
- Everything stays on the phone, in a file left out of backups. Nothing is sent.
## Weekly goal
- 10, 20 or 30% less than the average of the last full days, once there are 3. It informs and never blocks.
- Weeks count from the day it was chosen. Shows this week's time, today included, and how the previous one ended if every day has data.
- Changing the percentage keeps the starting average; removing the goal and choosing again measures it anew.
## Comparison
Uses the same average as the week. Every number comes from a source listed on the screen:
- Students who limited the phone to 2 h a day for three weeks: 285 min before, 129 min during; depression symptoms -27%, stress -16%, insomnia -18%; gone after use rose again. [Pieh et al., 2025](https://doi.org/10.1186/s12916-025-03944-z)
- Problematic use: median of 23% of young people in 41 studies, and its signs. [Sohn et al., 2019](https://doi.org/10.1186/s12888-019-2350-x)
- Little link between use and mood in 10,099 adults over four weeks. [Winbush et al., 2025](https://doi.org/10.1073/pnas.2427311122)
- At least 30 min without screens before bed. [AASM](https://aasm.org/wp-content/uploads/2026/11/healthy-sleep-habits-AASM.pdf)
- At this pace: time in a month, and in a year as days of 16 waking hours.

It never labels the user: hours alone do not define addiction, and the screen says it is not a diagnosis.
## Acceptance
- [x] Totals match the use made in a test, including screen off (split days and lost power: unit tests)
- [x] Day, week and month; empty days; light, dark, 200% font, Arabic, small screen
- [x] Android 11 and 17
- [x] Without permission, only the shortcut shows
- [x] The background job saves full past days without opening the app and skips the incomplete first one
- [ ] Check on a physical device, with the permission granted
- [x] Categories, day facts, goal, dashed line and notifications: light, dark, 200% font and Arabic (Android 17)
