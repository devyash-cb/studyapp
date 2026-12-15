# Vigil

Native Android focus, app-accountability and study-planning app.

## Stage 2 — local tracking, planner and AI integration shell

### App and website monitoring
- App sessions and website sessions are stored in a private on-device SQLite database.
- Accessibility events detect foreground app changes; a one-minute foreground audit rechecks access gates.
- Time spent in Android Recents is not attributed to the previously opened app.
- Only launcher-visible apps are offered in tier settings. This excludes background Android components while retaining user-visible system apps such as Phone and Messages where the device exposes a launcher activity.
- Bundled tier defaults are package-ID-only JSON files in `app1/app/src/main/assets/tiers/`. Missing packages are hidden from settings, but their defaults remain stored and are checked daily when Vigil is opened.
- The built-in browser records the exact page host. External browser domains are detected from visible accessibility content where the browser exposes it.

### Usage limitations
- Tracking represents the focused foreground app. Android does not expose reliable per-app time apportionment for two simultaneously visible split-screen apps through this Accessibility-only design.
- Picture-in-picture overlays and some Recents transitions may report the underlying focused app rather than the floating video app. Do not treat those cases as exact per-app accounting.
- Browser domain detection depends on what the browser exposes to Accessibility.
- Vigil does not capture screenshots or keystrokes and does not run continuous microphone recording. Tier 2's optional **Read aloud** button activates Android speech recognition only while the user invokes that check; Vigil does not save audio recordings. The configured Android speech-recognition service may process live audio according to the device's own service and privacy settings.

### Planner
- Planner tasks are stored locally and can be grouped by lectures, notes, question practice, short notes, revision, tests, analysis, assignments and other.
- Tasks support subject, chapter, planned date, estimated minutes, priority, notes and user-controlled completion status.
- Test tasks support manually entered marks.
- Import a JSON file from the Planner page to add tasks. The schema and AI-generation contract are documented in `app1/app/src/main/assets/AI_BACKLOG_SCHEMA.md`.

### AI integration shell
- AI Studio provides a future provider boundary (`VigilAiProvider`) and local prompt builders.
- No AI provider is connected in this stage. Nothing is sent automatically.
- Users can explicitly copy a planner prompt or selected usage summary to share elsewhere. The planner prompt does not include usage history.

Usage records remain on-device. No tracking API or AI network upload is implemented in this stage.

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
