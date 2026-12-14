# StudyApp

Native Android focus and app-accountability project.

The initial project is being developed on a feature branch. See the pull request for implementation details.


## Persistent APK signing (important for in-place updates)

Android only accepts an APK as an update when its application ID and signing certificate match the installed app. Vigil keeps the application ID stable as `com.devyash.studyapp`.

Do not commit a keystore or passwords to this public repository. The Gradle build accepts these environment variables:
- `VIGIL_KEYSTORE_PATH`
- `VIGIL_KEYSTORE_PASSWORD`
- `VIGIL_KEY_ALIAS`

For GitHub Actions, add repository Actions secrets named:
- `VIGIL_KEYSTORE_BASE64`: Base64-encoded contents of the `.p12` file
- `VIGIL_KEYSTORE_PASSWORD`: the password used when generating the PKCS#12 keystore
- `VIGIL_KEY_ALIAS`: the alias selected when generating the key

PKCS#12 uses the same password for the keystore and its private key, so a separate key-password secret is not needed. The workflow restores the keystore into the runner's temporary directory and signs the debug APK with it. Without the signing secrets, CI falls back to Android's default debug key, which is not guaranteed to remain stable between hosted runners.

Keep a secure offline backup of the keystore and its password. Losing them means future APKs signed with a replacement key cannot update installations signed with the original key. The release build can use a separate production key later, but that different certificate will not update an APK signed with this development key.
