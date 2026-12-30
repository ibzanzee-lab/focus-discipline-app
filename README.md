# Focus & Discipline

An Android app for planning commitments, building focus, and tracking discipline.

> Make a promise. Plan your day. Protect your time. Keep your commitment.

Built by **Isaac the Vibe Coder** 🇳🇬

## Status

**Phase 1: project foundation.** The app opens, follows the phone's light or dark setting,
and has five tabs: Home, Planner, Focus, Progress and Profile. Home shows the logo, name and
tagline, and Profile has an About section. The main features are not built yet. See the [roadmap](docs/ROADMAP.md).

## Get a test build

1. Open the **Actions** tab of this repository (you need to be signed in to GitHub).
2. Tap the latest successful **Android build** run.
3. Under **Artifacts**, download `focus-discipline-apk`.
4. Unzip it and tap `app-debug.apk`. Android will ask you to allow the install.

Test builds are signed with a temporary key. To install a newer one, uninstall the old one first.

## Technology

- Kotlin, Jetpack Compose and Material 3
- Android 8.0 (API 26) or newer
- Built and tested by GitHub Actions, including a test run on Android 10

Developers with the Android SDK can build with `./gradlew assembleDebug`.

See [architecture and decisions](docs/ARCHITECTURE.md).
