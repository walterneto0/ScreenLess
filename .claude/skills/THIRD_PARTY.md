# Third-party skills
Copied and reviewed on 2026-12-31. To update one, read the changes before copying.
Each keeps its own license, included in its folder. The ScreenLess license does not apply to them.

| Skill | Source | Commit | License |
|---|---|---|---|
| impeccable | https://github.com/pbakaus/impeccable | 98b3a9d307d5e2477bac5fba66b557c8728bf3ad | Apache-2.0 |
| xermio-app-design | https://github.com/xermiolabs/app-design-skill | bc76cd9365ebdbb6655c7b0c6b5df7a061c9f1b1 | MIT |
| material-3 | https://github.com/hamen/material-3-skill | 2c26c7f3c896af9d2ead8c79e1b76317ce0e0c7f | MIT |

Local change: the `scripts/` folder of impeccable was removed, because its launcher downloads and runs a program.
The skill follows its "Launcher unavailable" path; the `live` and `generate` commands, which depend on it, do not work.
