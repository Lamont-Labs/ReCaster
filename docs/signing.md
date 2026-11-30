# Permanent signing policy

Application ID: com.lamontlabs.recaster. Keep this ID unchanged. Increase versionCode for each delivered update.

Generate the permanent key only in an owner-controlled private environment using keytool -genkeypair -keystore recaster-release.p12 -storetype PKCS12 -alias recaster -keyalg RSA -keysize 3072 -validity 10000. Keep encrypted backups and passwords separately. Never commit the key or credentials.

Set RECASTER_KEYSTORE to the absolute local key path, RECASTER_STORE_PASSWORD and RECASTER_KEY_PASSWORD to the corresponding passwords, and RECASTER_KEY_ALIAS to recaster. Run gradle --no-daemon :app:assembleRelease. Verify with apksigner verify --verbose --print-certs on the release APK. Record the public certificate SHA-256 fingerprint and compare it for every update. Deliver privately only.

Debug CI remains independent of the permanent key. Debug APKs are not guaranteed to update across runners or over release builds. Do not install debug builds as the permanent personal installation.

Acceptance: install a signed baseline, create practice records, build a higher versionCode with the same certificate, install with adb install -r, verify records survive. No permanent key has been generated or enrolled by this change. No public release workflow is authorized.
