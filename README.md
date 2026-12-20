# BTUTH Connect

Android app, version 6.2.0, package `com.btuth.connect`. Built with Kotlin and Jetpack Compose.

## Accounts and online friend requests

When Firebase is configured, email/password and Google sign-in use Firebase Authentication. User profiles, unique usernames, friend requests, accepted friends, and text messages use Cloud Firestore with realtime listeners. Requests are only reported as sent after Firestore confirms the write. Local-only accounts are not uploaded or discoverable by online accounts.

Without Firebase configuration, or when Firebase is configured but its Authentication backend is unavailable, the sign-in screen can switch explicitly to device-local accounts. Passwords in this local mode are salted PBKDF2 hashes. Local accounts cannot send real online friend requests or messages. `1.1.1.1` is Cloudflare's public DNS resolver, not an application backend or database.

### Configure the Firebase backend

1. Create a Firebase project and register Android package `com.btuth.connect`.
2. Download its `google-services.json` into `app/` (do not commit it).
3. In Firebase Authentication, enable Email/Password and, if wanted, Google. For Google, configure the OAuth web client ID as Gradle property `GOOGLE_WEB_CLIENT_ID`.
4. Create a Cloud Firestore database and deploy this repository's `firestore.rules` using the Firebase console or Firebase CLI.
5. To build CI APKs with Firebase enabled, set GitHub Actions secret `GOOGLE_SERVICES_JSON_BASE64` to the base64-encoded JSON and set `GOOGLE_WEB_CLIENT_ID` if using Google sign-in.

Authentication and Firestore are available on Firebase's no-cost plan within its current quotas. No public DNS address is needed in the app. Do not enable paid services unless you separately choose to.

The Firebase Android configuration is intentionally excluded from Git. CI builds require the `GOOGLE_SERVICES_JSON_BASE64` secret; local builds can use `app/google-services.json`. The Firebase project must have Authentication and Firestore enabled, and its Firestore rules deployed. The app translates Firebase's `CONFIGURATION_NOT_FOUND` response into a setup message; that backend response must be corrected in the Firebase project before online sign-in can succeed.

## Internal app updates

Set `BTUTH_UPDATE_JSON_URL` in `~/.gradle/gradle.properties` to an HTTPS JSON endpoint when publishing an APK. Do not put GitHub or service credentials in the APK.

```properties
BTUTH_UPDATE_JSON_URL=https://example.com/btuth/update.json
```

The JSON file must contain:

```json
{
  "versionName": "6.2.0",
  "versionCode": 620,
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

## Other features not implemented yet

Online account verification/synchronization, voice/video calls, WebRTC screen sharing, incoming-call background handling, FCM notifications, media/document chat attachments, voice-message recording/playback, and end-to-end encryption are not implemented. Those features need additional signaling/server infrastructure and client/server work; the app does not show demo contacts or claim those features are active.
