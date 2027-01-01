# FDX

**Focus & Discipline.** An Android app for making commitments and executing them.

> Focus. Discipline. Execution.

## Status

| Part | State |
| --- | --- |
| Planner | Working: day and week views, three task types, priorities, reminders, repeats, statuses and rescheduling that keeps history. Saved on the phone. |
| Home | Working: today's execution and what is next. |
| Daily review | Working: completed against missed for any day up to today, with a reason for each miss. Not yet compulsory. |
| Progress | Partly: this week only. No streaks or earlier weeks yet. |
| Focus | Not built yet. |
| Profile | About only. Accounts are not built yet. |

See the [roadmap](docs/ROADMAP.md).

## Get a test build

1. Open the **Actions** tab of this repository (you need to be signed in to GitHub).
2. Tap the latest successful **Android build** run.
3. Under **Artifacts**, download `focus-discipline-apk`.
4. Unzip it and tap `app-debug.apk`. Android will ask you to allow the install.

Until a permanent test signing key is set up, each build is signed with a temporary one, so
you have to uninstall the old app before installing a newer one. **Uninstalling deletes the
saved plans.**

## Brand

Logo files are in [`docs/brand`](docs/brand). They are drawn by `tools/brand.py`, which also
writes the app's icon and logo drawables.

| Colour | Value | Use |
| --- | --- | --- |
| Burgundy | `#850D22` | Main brand colour |
| Crimson | `#E51D3B` | Missed, active and alert states |
| Warm white | `#FFF9F5` | Light background |
| Charcoal | `#242124` | Text |

## Technology

- Kotlin, Jetpack Compose, Material 3 and Room
- Android 8.0 (API 26) or newer
- Built and tested by GitHub Actions, including a test run on Android 10

Developers with the Android SDK can build with `./gradlew assembleDebug`.

See [architecture and decisions](docs/ARCHITECTURE.md).
