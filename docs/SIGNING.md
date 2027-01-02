# Signing, releases and recovery

Android installs an update over an app only if the update has the same application ID, is
signed with the same key, and does not have a lower `versionCode`. **If the key is lost, the
installed app can never be updated again**, and uninstalling it deletes the saved plans.

## The key

| | |
| --- | --- |
| Application ID | `com.fdxdiscipline.app` |
| Type | PKCS12 keystore, RSA 4096-bit, alias `fdx` |
| Valid until | December 2056 |
| Certificate SHA-256 | in [`signing/certificate.sha256`](../signing/certificate.sha256) |

The fingerprint is public and safe to publish. The key and its password are secret and must
never be put in this repository, an issue, or a public link.

Keep these three files:

| File | What it is |
| --- | --- |
| `fdx-release-key.p12` | The key itself |
| `fdx-key-password.txt` | Its password |
| `fdx-key-for-github.txt` | The same key written as text, for pasting into GitHub |

Store them in at least two private places, for example a private cloud drive and a computer
or USB stick. Keeping the password in a password manager, away from the key file, is safer.

## How a release is signed

1. The build job makes an **unsigned** release APK. Gradle never sees the key.
2. The Android 10 job tests that same file with a throwaway key (`tools/check-release.sh`):
   it installs over an earlier build without losing saved plans, sits beside version 0.4.0,
   and a wrong key is refused.
3. The release job signs it (`tools/sign-release.sh`) and uploads `fdx-apk`. It runs only
   for `main` and `release/*`, reads the key from the GitHub environment named `release`,
   and stops if the key does not match the fingerprint above.

## Set up GitHub (once)

In the repository on GitHub:

1. **Settings → Environments → New environment**, named `release`.
2. Under **Deployment branches and tags**, choose **Selected branches and tags** and add
   `main` and `release/*`.
3. Tick **Required reviewers** and add yourself. Leave **Prevent self-review** off. Nothing
   can then be signed without your approval.
4. Add two **environment secrets** (not repository secrets):
   - `FDX_KEYSTORE_BASE64`: everything in `fdx-key-for-github.txt`
   - `FDX_KEYSTORE_PASSWORD`: everything in `fdx-key-password.txt`

Use your saved backup copies for this, which also proves the backup works.

## Release a new version

1. In `app/build.gradle.kts`, raise `versionCode` by at least 1 and set `versionName`.
2. Push a branch named like `release/0.6.0`, or merge into `main`.
3. Open the run under **Actions**, tap **Review deployments**, and approve `release`.
4. Download `fdx-apk`, unzip it and install `FDX.apk` over the existing app.

GitHub deletes build downloads after 90 days, so keep a copy of each APK you release.

The first signed FDX installs **beside** version 0.4.0, not over it, because the application
ID changed. Plans do not move between them.

## Recovery

| What happened | What to do |
| --- | --- |
| GitHub secrets deleted or wrong | Add them again from your backup. GitHub never shows a saved secret. |
| One backup copy lost | Make a new copy from the other one. |
| Key or password lost everywhere | Updates are no longer possible. A new key means uninstalling, which deletes saved plans. |
| Someone else may have the key | If nobody has installed a release yet, simply make a new key. Otherwise Android 9 and newer can move to a new key if the old key approves it (`apksigner rotate`). Android 8 still needs the old key, so plan this carefully. |
| Release job says "not the FDX signing key" | The wrong text was pasted into the secret. Paste it again. |

To replace the key before any release: create it with the command below, put the new
fingerprint in `signing/certificate.sha256`, and update both secrets.

```
keytool -genkeypair -storetype PKCS12 -keystore fdx-release-key.p12 -alias fdx \
  -keyalg RSA -keysize 4096 -validity 10950 -dname "CN=FDX, O=FDX"
```

## Later

- **Google Play:** Play makes its own app signing key by default. To have Play and direct
  downloads share one signature, choose to provide this key when first setting up the app.
- **Developer verification:** Google is extending a rule that apps on certified Android
  phones be registered by a verified developer, linking the application ID to this key.
  Check the [current rules](https://developer.android.com/developer-verification) before
  sharing the app with others.
