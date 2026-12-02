# Permanent signing policy

Application ID: com.lamontlabs.recaster. Keep this ID unchanged. Increase versionCode for each delivered update.

Generate the permanent key only in an owner-controlled private environment using keytool -genkeypair -keystore recaster-release.p12 -storetype PKCS12 -alias recaster -keyalg RSA -keysize 3072 -validity 10000. Keep encrypted backups and passwords separately. Never commit the key or credentials.

Set RECASTER_KEYSTORE to the absolute local key path, RECASTER_STORE_PASSWORD and RECASTER_KEY_PASSWORD to the corresponding passwords, and RECASTER_KEY_ALIAS to recaster. Run gradle --no-daemon :app:assembleRelease. Verify with apksigner verify --verbose --print-certs on the release APK. Record the public certificate SHA-256 fingerprint and compare it for every update. Public delivery of the verified APK and checksum was authorized by the owner on 2026-12-02. Keep all signing credentials private.

Debug CI remains independent of the permanent key. Debug APKs are not guaranteed to update across runners or over release builds. Do not install debug builds as the permanent personal installation. Keep the repository public. The owner authorized public APK and checksum delivery on 2026-12-02. Signing keys, passwords and recovery files must never be uploaded to the repository, releases or Actions artifacts.

Acceptance: install a signed baseline, create practice records, build a higher versionCode with the same certificate, install with adb install -r, verify records survive. Public APK delivery is authorized. Keep permanent signing credentials outside public workflows and artifacts.

## Permanent signer enrolled — 2026-12-02

The initial permanent key has been generated. An encrypted PKCS12 backup and a separate password recovery file have been retained privately for the owner. A restore check confirmed that the backup opens and reproduces the enrolled certificate. Do not generate another key for normal updates.

- Application ID: `com.lamontlabs.recaster`
- Alias: `recaster`
- Algorithm: RSA 3072, SHA256withRSA
- Certificate SHA-256: `D5FA68130A3CB6CF4E5C159438578833100DAA419CD072C89F5B88EB1330FBB6`
- Certificate valid until: 2054-04-19

The private key, password, recovery files and download locations are deliberately absent from this repository. The owner must keep independent encrypted backups and retain the passwords separately in a password manager. Never use a debug signer as a replacement.

For an update, restore the existing private keystore outside the checkout, keep the application ID unchanged, increase `versionCode` above the last installed release, and provide the four `RECASTER_*` environment variables described above. Run `gradle --no-daemon :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease :app:assembleRelease`. Require a successful build, verify the APK with `apksigner verify --verbose --print-certs`, and require the certificate SHA-256 to match this enrollment exactly. Check the application ID and version using `aapt2 dump badging`. Publish only the verified APK and checksum through the approved GitHub delivery path and verify `adb install -r` preserves existing data.

VersionCode 1 is the initial permanent release baseline. A versionCode 2 APK may be produced locally for update verification; it is a test artifact, not a public release. Future delivered updates must have a higher versionCode than the owner's installed build. Signing and emulator checks do not establish physical wand or box compatibility.
