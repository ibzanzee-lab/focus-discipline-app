# Architecture and decisions

## Layers

The code is organised so each part has one job. Folders are added when they are first needed.

| Layer | Job | Status |
| --- | --- | --- |
| `ui` | Screens, navigation, theme, ViewModels | Started |
| `domain` | Rules, such as how a missed task is handled | From Phase 3 |
| `data` | Room database and DataStore preferences | From Phase 3 |
| `platform` | Alarms, notifications, app blocking | From Phase 3 |

## Decisions

| Decision | Reason |
| --- | --- |
| Minimum Android 8.0 (API 26) | Covers Android 10 and many older student phones |
| Build on GitHub Actions | No Android Studio or powerful computer needed; free for public repositories |
| Offline-first | Core features must work without internet |
| No phone cloud backup for now | Protects local data until a backup design is chosen |
| No payments in early phases | The app starts free; premium features may come later |

## Open items

- **Signing key:** test builds use a temporary key, so updates need an uninstall. A stable,
  private key is needed before Phase 3 stores real data.
- **Application ID:** `com.isaacthevibecoder.focusdiscipline`. It can change until the app is
  first published on Google Play, then it is permanent.
- **Authentication provider:** not yet chosen.

This repository is public. Never commit passwords, API keys or signing keys.
