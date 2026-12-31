---
name: screenless-app
description: Guides development of ScreenLess, a screen-limiting phone app (scheduled whole-phone block, 24 h block of one app, daily limits, blocking of short videos such as Shorts and Reels). Use whenever a request involves ScreenLess, a screen limiter, an app blocker, AccessibilityService, a block overlay, Device Admin, password unlock or an uninstall barrier, even if the name ScreenLess is not mentioned.
---

# ScreenLess

## Base decisions

- **Platform:** Android only.
- **Use:** personal, installed over `adb`. No Google Play, account, server or analytics.
- **Stack:** Kotlin with Jetpack Compose, native.
- **Language:** everything in the repository is in English: code, comments, docs, commits. UI text goes in `values/strings.xml` (English) and `values-pt/strings.xml` (Portuguese). Talk to the user in Brazilian Portuguese.
- **Code:** Claude writes all of it. Take to the user only ambiguous or important decisions (those that change behavior, put the phone or data at risk, or are hard to undo). Explain in a few lines how to install and test each slice.
- **Device control:** AccessibilityService + regular Device Admin. **Do not use Device Owner** or anything that requires removing accounts, resetting the device or similar work from the user.

## How to work (method)

1. **Spec before code.** For each feature, write `docs/specs/<feature>.md`: behavior, edge cases, acceptance criteria. Ask for approval.
2. **Project context.** Keep a short `CLAUDE.md` with the stack, commands and decisions made.
3. **Small vertical slices.** A slice goes from the screen to Kotlin and runs on the phone. One commit per slice.
4. **Plan, then execute.** Before changing several files, present the plan in a few lines.
5. **Real verification.** Rule logic has automated tests. Blocking is tested on a physical device. Never say something works without evidence.
6. **Current documentation.** Blocking APIs change between Android versions. Check the official documentation before using them or making claims about them.

Ask only what changes the outcome and cannot be safely assumed. Otherwise assume, say so in one line and move on.

## Architecture

- **Rule engine:** pure Kotlin functions, with tests. Input: rules, unlocks used, time and foreground app; output: `free` or `blocked` with reason and end.
- **Persistence:** local, readable by the service while the app is closed.
- **AccessibilityService:** detects the app and screen in use; blocks apps by covering them with the block screen or going to the home screen.
- **Device Admin:** Android refuses to uninstall while the admin is active.
- **Restarting the service:** grant `WRITE_SECURE_SETTINGS` with `adb shell pm grant`, in the same session as the install.

## Unlock rules

- Ask for the device password with `BiometricPrompt` using only `DEVICE_CREDENTIAL` (no biometrics).
- Success lifts the block for 5 minutes and then blocks again, even if the freed app is open.
- At most 2 unlocks per day, across all blocks. A wrong or cancelled password does not count.
- The counter resets when the nightly block ends, not at midnight.
- Once both are used, no button, menu or shortcut unlocks until the block ends.
- The counter survives a reboot. Changing rules cannot shorten an active block.

## Uninstall barrier

Always active, even outside block hours.

- The accessibility service immediately leaves these screens: deactivating the admin, turning off the service itself, the ScreenLess app info page (uninstall, force stop, clear data) and its uninstall dialog. The rest of Settings stays available.
- To uninstall: the user makes a request in the app and enters the password; waits 24 hours, with blocks active and the request cancellable.
- Then a 1 hour window opens. On confirmation, the app calls `removeActiveAdmin`, stops intercepting and opens the uninstaller. Without confirmation, the request expires.

## Installation

- Install over `adb` and enable two items on the phone: accessibility service and device admin. Accounts stay.
- Android 17 Advanced Protection Mode blocks the service: it must be off.

## Build order

0. **Proof of concept:** detect a chosen app, block it, activate Device Admin and prevent the deactivation screen on the user's device.
1. Block an app for 24 h.
2. Password, 5 minutes and limit of 2.
3. Scheduled whole-phone block (start and end, crossing midnight).
4. Uninstall barrier.
5. Shorts, then Reels. IDs isolated in one file per app; when in doubt, do not block.

## Required edge cases

- Phone reboot.
- Manual time or time zone change (compare with the monotonic clock, `elapsedRealtime`, within the same boot).
- Service turned off by the user or by the manufacturer's battery saving: turn it back on and notify.
- Split screen and picture-in-picture.
- Incoming call during a block.

## Limits

- Never block emergency calls. The phone app is always available.
- **Safe mode** disables third-party apps and allows deactivating the admin and uninstalling without waiting. `adb` and factory reset also bypass it. The barrier holds back impulse, it is not inviolable; say so.
- Screen interception depends on the manufacturer and is best effort.
- Manufacturers modify Android: confirm each restriction on the user's device.

## Privacy

Read from the screen only what is needed to decide on blocking. Do not store or send what was read.

## Definition of done

Spec criteria met, tests passing, edge cases checked on a physical device and commit made.
