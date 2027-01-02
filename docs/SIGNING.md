# Signing, releases and recovery

Android installs an update over an app only if the update has the same application ID, is
signed with the same key, and does not have a lower `versionCode`. **If the key is lost, the
installed app can never be updated again**, and uninstalling it deletes the saved plans.

## The key

| | |
| --- | --- |
| Application ID | `com.fdxdiscipline.app` |
| Made by | The owner, on a device they control |
| Type | PKCS12 keystore, RSA 4096-bit, alias `fdx` |
| Certificate SHA-256 | in [`signing/certificate.sha256`](../signing/certificate.sha256) |

The fingerprint is public. The key file and its password are secret: never put them in this
repository, an issue, a chat or a public link.

## 1. Make the key on an Android phone

1. Install **Termux** from [F-Droid](https://f-droid.org/packages/com.termux/) or its
   [GitHub releases](https://github.com/termux/termux-app/releases), not from Google Play.
2. In a password manager, create and save a password of at least 20 letters and numbers.
   Write a second copy on paper and keep it somewhere safe.
3. In Termux, install the tools:

```
pkg update && pkg upgrade -y
pkg install -y openjdk-17 gh
```

4. Make the key. It asks for your password twice and shows nothing while you type.

```
mkdir -p ~/fdx-key && cd ~/fdx-key
keytool -genkeypair -storetype PKCS12 -keystore fdx-release-key.p12 -alias fdx -keyalg RSA -keysize 4096 -sigalg SHA256withRSA -validity 10950 -dname "CN=FDX, O=FDX"
```

## 2. Back it up

1. Copy the key file to your Downloads folder (allow storage access when asked):

```
termux-setup-storage
cp ~/fdx-key/fdx-release-key.p12 ~/storage/downloads/
```

2. Upload it to a private Google Drive folder (turn on 2-Step Verification), and copy it to
   one other place, such as a computer or USB drive. Do not keep the password beside it.
3. Delete it from Downloads, download the Drive copy again, and check that it opens:

```
keytool -list -keystore ~/storage/downloads/fdx-release-key.p12 -alias fdx
```

   The answer includes `PrivateKeyEntry`. Then delete that download too.

## 3. Record the public fingerprint

```
cd ~/fdx-key
keytool -exportcert -keystore fdx-release-key.p12 -alias fdx -file fdx-cert.der
sha256sum fdx-cert.der
```

The 64 characters it prints are safe to share. Put them in `signing/certificate.sha256`.

## 4. Create the GitHub environment

In the repository on GitHub, before adding any secret:

1. **Settings → Environments → New environment**, named `release`.
2. Under **Deployment branches and tags**, choose **Selected branches and tags** and add
   `main` and `release/*`.
3. Tick **Required reviewers** and add yourself. Leave **Prevent self-review** off. Nothing
   can then be signed without your approval.

## 5. Add the two secrets

From Termux, so the long key text never has to be copied by hand:

```
cd ~/fdx-key
gh auth login
```

Choose **GitHub.com**, **HTTPS** and **Login with a web browser**. Then:

```
base64 -w0 fdx-release-key.p12 | gh secret set FDX_KEYSTORE_BASE64 --env release --repo ibzanzee-lab/focus-discipline-app
gh secret set FDX_KEYSTORE_PASSWORD --env release --repo ibzanzee-lab/focus-discipline-app
gh auth logout
```

The second command asks you to paste the password.

## 6. Check the setup without releasing

Push a branch named `release/signing-check`, then approve the run under **Actions**. The
release job signs the APK, checks the key's fingerprint and the signature, and publishes
nothing. A green run means the secrets, password and fingerprint all match.

## How a release is signed

1. The build job makes an **unsigned** release APK. Gradle never sees the key.
2. The Android 10 job tests that same file with a throwaway key (`tools/check-release.sh`):
   it installs over an earlier build without losing saved plans, sits beside version 0.4.0,
   and a wrong key is refused.
3. The release job signs it (`tools/sign-release.sh`). It runs only for `main` and
   `release/*`, reads the key from the `release` environment, and stops if the key does not
   match the fingerprint.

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
| GitHub secrets deleted or wrong | Repeat step 5 using a backup. GitHub never shows a saved secret. |
| One backup copy lost | Make a new copy from the other one. |
| Key or password lost everywhere | Updates are no longer possible. A new key means uninstalling, which deletes saved plans. |
| Someone else may have the key | If nobody has installed a release yet, simply make a new key. Otherwise Android 9 and newer can move to a new key if the old key approves it (`apksigner rotate`). Android 8 still needs the old key, so plan this carefully. |
| Release job says "not the FDX signing key" | The secrets hold a different key from the fingerprint. Repeat step 5. |

## Rules for apps outside Google Play

Checked on 2 January 2027. Check again before sharing the app.

- **Application ID:** follows Android's naming rules. It cannot change after people install it.
- **Signature:** scheme v2 or newer is required; the release job refuses anything else.
- **Developer verification:** Google began a worldwide rollout in January 2027, starting with
  app stores and widening over several months to all installs on certified phones. Register
  `com.fdxdiscipline.app` with the fingerprint above in the
  [Android Developer Console](https://developer.android.com/developer-verification). A
  [limited distribution account](https://support.google.com/android-developer-console/answer/17131204)
  is free for up to 50 devices and needs 2-Step Verification and a Google payments profile.
  Full distribution needs identity verification and a fee.
- **Google Play (later):** to give Play and direct downloads one signature, choose to provide
  this key when first setting up the app, instead of letting Play make one.
