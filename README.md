# KeePassPN

KeePassPN is a KeePass app for Android. It opens and edits KDBX files, and your database stays where you keep it. Needs Android 8.0 or later.

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="300" alt="Password list">

## Features

- Open and edit KDBX databases
- PIN unlock, with fingerprint or face first
- Autofill and passkeys
- One-time codes (2FA) with a built-in scanner
- Recovery copies of every database, kept inside the app
- Import from CSV, JSON or ZIP
- PGP encrypt, decrypt, sign and verify
- Brand icons for common sites

KeePass 1 (.kdb) files aren't supported. Import them into KeePassXC and save as KDBX.

## PIN unlock

Set a PIN (6 digits or more) after you unlock with your master password. It's for quick unlocks, not a replacement for a strong master password.

- A PIN can last 7, 14, 30 or 60 days, or forever (the default).
- Too many wrong PINs delete it. Change or turn it off under *Settings > Device unlocking*.

## Verification

Copying protected fields and editing entries can ask for a PIN, screen lock or master password first. Turn these on under *App settings > User Verification*. Editing is on by default.

## Autofill

- Trusted browsers are under *Settings > Form filling*. Needs Android 9 or later.
- Other apps never get a website from autofill, so one app can't use another site's login.
- Suggestions only show for sites or apps you saved. The save prompt still works.
- When the database is locked, the unlock prompt shows for saved sites and apps. *No suggestions when locked* turns it off.

## One-time codes

Open *Verification codes* to see your live codes. Add them with the scan button in a group, or *Import codes*. Google Authenticator exports and `otpauth://` codes both work. The camera is only used for scanning, and no images are saved.

## Importing

*Import from a file* is at the bottom of the database settings. It reads CSV, JSON or ZIP, and nothing is written until you confirm. Your original file is never changed. Encrypted exports aren't supported, and files over 10 MB or with more than 10,000 entries are refused.

## PGP

Tap **+** on the database screen and choose **PGP**. You can make keys (Curve25519 by default, or RSA 3072 or 4096), import someone's public key, encrypt, decrypt, sign and verify. Text is limited to 1 MB, and files to 50 MB.

Keys are saved as entries in a folder called **PGP Safe**, and they go with your backups. Messages without an integrity check are refused. Leaving the screen stops a run and clears the PGP cache. See the PGP section of `SECURITY_HARDENING.md` for the details.

## Brand icons

The *Brand* tab in the icon picker shows the logo for a site, like GitHub for `github.com`. Logos come from Simple Icons (CC0) and are stored in the app, so it works offline. Logos belong to their owners, so check the brand's guidelines before you use one somewhere else.

## Privacy

- No internet permission. The app can't connect anywhere.
- The camera is only used to scan codes.
- *Check for updates* opens the releases page in your browser.

See `SECURITY_HARDENING.md` for how passkeys and the allow lists work.

## Building

```
./gradlew :app:installDebug   # build and install on a connected device
./gradlew assembleDebug       # build the APK only
```

## Project information

- Source: https://github.com/hidefbi/keepasspn
- Maintainer: hidefbi
- License: GPL-3.0-or-later. See [LICENSE](LICENSE).
