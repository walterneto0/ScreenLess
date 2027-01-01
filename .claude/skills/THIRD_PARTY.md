# Third-party skills
Copied and reviewed on 2026-12-31. To update one, read the changes before copying.
Each keeps its own license, included in its folder. The ScreenLess license does not apply to them.

| Skill | Source | Commit | License |
|---|---|---|---|
| impeccable | https://github.com/pbakaus/impeccable | 98b3a9d307d5e2477bac5fba66b557c8728bf3ad | Apache-2.0 |
| xermio-app-design | https://github.com/xermiolabs/app-design-skill | bc76cd9365ebdbb6655c7b0c6b5df7a061c9f1b1 | MIT |
| material-3 | https://github.com/hamen/material-3-skill | 2c26c7f3c896af9d2ead8c79e1b76317ce0e0c7f | MIT |
| gsap-core, gsap-scrolltrigger, gsap-timeline, gsap-performance | https://github.com/greensock/gsap-skills | aed9cfd3277740755f6bfc1155c7aa645403b760 | MIT |

Local change: the `scripts/` folder of impeccable was removed, because its launcher downloads and runs a program.
The skill follows its "Launcher unavailable" path; the `live` and `generate` commands, which depend on it, do not work.

## Files in the website
| File | Source | Version | License |
|---|---|---|---|
| `site/vendor` | https://gsap.com (npm `gsap`) | 3.15.1 | [GSAP standard, no charge](https://gsap.com/standard-license) |
| `site/vendor/qrcode.js` | https://github.com/kazuhikoarase/qrcode-generator (npm `qrcode-generator`) | 2.0.4 | MIT, notice kept in the file |
| `site/fonts/mona-*` | https://github.com/github/mona-sans, from Google Fonts | 2026-12-31 | OFL-1.1, in the folder |
| `site/fonts/gentium-*` | https://software.sil.org/gentium, from Google Fonts | 2026-12-31 | OFL-1.1, in the folder |

## Libraries in the Android app
| Library | Source | Version | License |
|---|---|---|---|
| libadb-android | https://github.com/MuntashirAkon/libadb-android | 3.1.1 | Apache-2.0 (or GPL-3.0) |
| spake2-java | https://github.com/MuntashirAkon/spake2-java | 2.2.1 | LGPL-3.0 |
| Bouncy Castle | https://www.bouncycastle.org | 1.81 | MIT |
| Conscrypt | https://github.com/google/conscrypt | 2.5.3 | Apache-2.0 |
