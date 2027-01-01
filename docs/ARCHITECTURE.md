# Architecture and decisions

## Layers

The code is organised so each part has one job. Folders are added when they are first needed.

| Layer | Job |
| --- | --- |
| `ui` | Screens, navigation, theme, shared components, ViewModels |
| `domain` | Rules with no Android code: when a task is missed, what can change, how progress is counted |
| `data` | Room database and the planner repository |
| `platform` | Alarms and notifications |

## Planner rules

- A deadline is missed when its time passes. Other commitments are missed when their day ends.
- Rescheduling never rewrites the original day. A missed task stays missed and notes where it moved.
- Past days cannot be edited. Changing a repeating task leaves earlier days as they were.
- The execution rate is completed commitments out of completed plus missed.

## Daily review

- It opens from Home and sits on top of it; the five tabs are unchanged.
- A reason can be saved only for a day that really is missed.
- Reasons have their own table (`miss_reasons`), so saving one never changes the history,
  and rescheduling a missed task keeps its reason on the original day.
- This made the database version 2. Room upgrades version 1 automatically, and a test builds
  a version 0.4.0 database to check that saved plans survive.

## Decisions

| Decision | Reason |
| --- | --- |
| Minimum Android 8.0 (API 26) | Covers Android 10 and many older student phones |
| Build on GitHub Actions | No Android Studio or powerful computer needed; free for public repositories |
| Offline-first | Core features must work without internet |
| Room 2.8.5 | The mature release line; Room 3 is newer |
| Logo drawn by `tools/brand.py` | One source for the app icon, in-app logo and brand files |
| No phone cloud backup for now | Protects local data until a backup design is chosen |
| No payments in early phases | The app starts free; premium features may come later |

## Open items

- **Signing key:** the build uses a permanent key when the repository secrets
  `TEST_KEYSTORE_BASE64` and `TEST_KEYSTORE_PASSWORD` exist (PKCS12, alias `focus-test`).
  They are not set yet, so updates need an uninstall, which deletes saved plans.
- **Application ID:** `com.isaacthevibecoder.focusdiscipline`. It can change until the app is
  first published on Google Play, then it is permanent.
- **Authentication provider:** not yet chosen.

This repository is public. Never commit passwords, API keys or signing keys.
