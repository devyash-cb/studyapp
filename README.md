# Vigil

Native Android focus and app-accountability app.

## Stage 2 — local usage tracking

- App sessions and website sessions are stored in a private on-device SQLite database.
- App foreground changes are captured by the Accessibility service; a one-minute foreground audit provides an additional gate check.
- Tier 1 and Tier 2 access is checked again during the periodic audit, so an expired grant returns to its gate.
- The inbuilt browser records the exact page host. External browser hosts are detected from visible accessibility content when the browser exposes them.
- Dashboard and Reports show daily usage totals, app launches, website sessions, per-app totals and recent activity.
- The AI-ready chronological summary is built locally and includes only app or website sessions lasting at least three minutes. It is not sent to any AI provider in this stage.
- Enable Vigil's Accessibility service in Android Settings for app tracking, website detection and gate enforcement. External browser address-bar visibility varies by browser.

Usage records remain in the app's private local database. No tracking API or AI network upload is implemented in this stage.

## Persistent APK signing

Android only accepts an APK as an update when its application ID and signing certificate match the installed app. Vigil keeps the application ID stable as `com.devyash.studyapp`.

Do not commit a keystore or passwords to this public repository. The Gradle build accepts:
- `VIGIL_KEYSTORE_PATH`
- `VIGIL_KEYSTORE_PASSWORD`
- `VIGIL_KEY_ALIAS`

For GitHub Actions, configure these repository secrets:
- `VIGIL_KEYSTORE_BASE64`: Base64-encoded contents of the `.p12` file
- `VIGIL_KEYSTORE_PASSWORD`: the password used when generating the PKCS#12 keystore
- `VIGIL_KEY_ALIAS`: the alias selected when generating the key

PKCS#12 uses the same password for the keystore and its private key, so a separate key-password secret is not needed. The workflow restores the keystore into the runner's temporary directory and signs the debug APK with it. Without the signing secrets, CI falls back to Android's default debug key, which is not guaranteed to remain stable between hosted runners.

Keep a secure offline backup of the keystore and its password. Losing them means future APKs signed with a replacement key cannot update installations signed with the original key. A different production key later will not update an APK signed with this development key.
