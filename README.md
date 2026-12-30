# Angaar Launcher
Car head unit home screen for Android 7.0+.

## Build
Push to GitHub, open Actions, download `debug-apk`. Push a tag (`git tag v0.1.0 && git push --tags`) to create a Release.

## Signing
`keytool -genkeypair -v -keystore release.jks -alias angaar -keyalg RSA -keysize 2048 -validity 10000`
Add repo secrets KEYSTORE_BASE64 (`base64 -w0 release.jks`), KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD. Keep the keystore safe and never commit it.
Without secrets the release file is `app-release-unsigned.apk`, which **cannot be installed**; use the debug APK.

## Sideload
Copy the APK to USB, open it on the head unit and allow "Install unknown apps". Then choose Angaar as Home app.
Play Protect may warn about or block apps from outside Play, especially ones asking for notification access. Install only if you trust the source; developers can submit an appeal to Google.

## Not yet included
Live GPS speed and weather, overlay window (only the permission toggle), OBD auto-reconnect.
