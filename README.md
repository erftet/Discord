# BTUTH Connect

Android app, version 2.0.0, package `com.btuth.connect`. Built with Kotlin and Jetpack Compose.

## Local accounts (no Firebase or payment required)

The app's current sign-up and sign-in use a local account store on the device. Passwords are stored as salted PBKDF2 hashes, not as plain text. Android app backup is disabled so account data is removed when the app is uninstalled. These accounts are device-only: they do not verify email addresses, work on another phone, or enable online friends and messaging.

The current UI displays this local-only limitation after sign-in. Online friends, messages, profile photo uploads, Google sign-in, calls, and notifications require their respective cloud services and are not enabled by local registration.

## Optional Firebase backend

The Firebase repository/rules remain in the project for future online features. Firebase setup is optional for local account registration. Do not enable billing, phone/SMS authentication, or Storage just to create a local account. To enable online features later, configure a Firebase project with the free plan where supported, add its Android `google-services.json` under `app/`, then enable only the services you intend to use. Check Firebase plan limits before enabling a service.

## Internal app updates

Set `BTUTH_UPDATE_JSON_URL` in `~/.gradle/gradle.properties` to an HTTPS JSON endpoint when publishing an APK. Do not put GitHub or service credentials in the APK.

```properties
BTUTH_UPDATE_JSON_URL=https://example.com/btuth/update.json
```

The JSON file must contain:

```json
{
  "versionName": "2.1.0",
  "versionCode": 210,
  "downloadUrl": "https://example.com/btuth/app-release.apk",
  "sha256": "optional-64-character-sha256"
}
```

The profile screen checks this endpoint, compares `versionCode`, downloads the APK to the app cache, verifies SHA-256 when supplied, and opens Android's package installer. Android may require the user to allow installs from this app once. Private GitHub release assets need authenticated access and cannot be downloaded directly inside the app.

When no update server is available, use **اختيار APK مرسل للتحديث** in the profile screen. Android's document picker accepts an APK sent through the file manager or a messenger. The app verifies that the package name is `com.btuth.connect` and that the incoming version code is not older than the installed version before opening the Android installer.

### Cloudflare Pages auto-publisher

Create a Cloudflare Pages project and add these GitHub Actions secrets:

- `CLOUDFLARE_API_TOKEN`: Cloudflare API token with Pages write permission.
- `CLOUDFLARE_ACCOUNT_ID`: your Cloudflare account ID.
- `CLOUDFLARE_PAGES_PROJECT`: the Pages project name.
- `BTUTH_UPDATE_JSON_URL`: `https://PROJECT-NAME.pages.dev/update.json`.

Run **Publish BTUTH Update** from the Actions tab. It builds the APK, creates `update.json`, calculates SHA-256, and deploys both files to Cloudflare Pages. Cloudflare provides the public HTTPS server; `1.1.1.1` is DNS and does not host application files.

## Build

Install Android SDK platform 36 and use JDK 21:

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions runs unit tests and uploads the debug APK. To make CI APKs connect to a Firebase project, add repository secrets `GOOGLE_SERVICES_JSON_BASE64` (base64-encoded `google-services.json`) and `GOOGLE_WEB_CLIENT_ID`.

## Not implemented yet

Online account verification/synchronization, voice/video calls, WebRTC screen sharing, incoming-call background handling, FCM notifications, media/document chat attachments, voice-message recording/playback, and end-to-end encryption are not implemented. Those features need additional signaling/server infrastructure and client/server work; the app does not show demo contacts or claim those features are active.
