# Permanent Android signing and automated releases

ReCaster has one enrolled permanent signing identity. Recover and reuse it. Never generate a replacement for a normal build or update. Debug-signed APKs cannot update the permanent installation.

| Property | Enrolled value |
| --- | --- |
| Application ID | `com.lamontlabs.recaster` |
| Keystore / alias | PKCS12 / `recaster` |
| Key | RSA 3072, SHA256withRSA |
| Certificate expires | April 19, 2054 |
| Certificate SHA-256 | `D5FA68130A3CB6CF4E5C159438578833100DAA419CD072C89F5B88EB1330FBB6` |

The repository stays public. Public signed APK distribution is authorized. Private keys, passwords, recovery files and encoded keystore contents must never enter commits, logs, artifacts or releases. Retain independent owner-controlled encrypted backups.

## GitHub-owned signing environment

GitHub Actions is the durable source of signing credentials. Releases do not depend on a Replit session, Replit secrets, a developer workstation, or a runner surviving between jobs. The permanent release workflow is `.github/workflows/release.yml`; its build job uses the `recaster-release` GitHub environment. Configure that environment with a custom deployment branch policy allowing only the branch `main`, and no routine manual approval requirement. Four encrypted environment secrets are required:

- `RECASTER_KEYSTORE_BASE64`: the existing PKCS12 file encoded as Base64.
- `RECASTER_STORE_PASSWORD`: the existing store password.
- `RECASTER_KEY_ALIAS`: `recaster`.
- `RECASTER_KEY_PASSWORD`: the existing key password.

Enroll using GitHub's encrypted Secrets API or authenticated `gh secret set --env recaster-release --repo Lamont-Labs/ReCaster`, supplying values through standard input. Do not use command arguments, workflow inputs or source files for secret values. Verify the four secret names, the main-only environment branch policy, and a successful signing workflow before treating enrollment as operational. Secret names alone do not establish that their values work.

Default workflow permissions remain read-only. Only the separate publish job receives `contents: write`; it has no signing environment. Actions are pinned to full commit SHAs. Signing configuration caching is disabled, and the runner key lives outside the checkout and Gradle caches.

The release job checks for all four non-empty environment secrets immediately after checkout, before Java, Gradle, or Android SDK setup. It then verifies the certificate fingerprint and proves the original private key can sign and verify a temporary in-memory challenge before installing Gradle or Android tooling. Diagnostics name missing or invalid fields but never print secret values. Release signing remains fail-closed.

After the original secrets are enrolled, run **Verify permanent Android signer** from the `main` branch. This workflow uses a fresh GitHub-hosted runner, verifies the pinned certificate and private-key access, and retains only a non-secret JSON report. It does not build an APK, create a tag, publish a release, or consume a version code. Repeat it after credential recovery or environment changes to prove GitHub can independently restore the signer.

### Owner recovery and backup procedure

1. Recover `ReCaster-Permanent-Signing-Backup-PRIVATE.zip` and `ReCaster-Signing-Recovery-PRIVATE.txt` from the owner's encrypted backups. Treat both files and every password in them as private signing material.
2. On a trusted owner-controlled device, verify the backup opens and contains the original PKCS12 signer. Confirm its exported certificate SHA-256 is exactly `D5FA68130A3CB6CF4E5C159438578833100DAA419CD072C89F5B88EB1330FBB6`. Never generate a replacement if any check fails.
3. Add the original PKCS12 bytes encoded as Base64 and the original passwords directly to the four encrypted `recaster-release` environment secret fields listed above. Keep the alias `recaster`. Do not send the archive, recovery text, encoded keystore, or passwords in chat or commit them anywhere.
4. Keep at least two encrypted, owner-controlled backups in separate locations, and retain recovery credentials separately. Test that a backup can be restored periodically. Do not store backups in the public repository, GitHub artifacts/releases, workflow logs, or Replit Secrets.
5. Once the original secrets are enrolled, merge the release automation and let the ordinary workflow perform the full v0.2.2 acceptance gates. It rechecks the original certificate and private-key access before Gradle or Android setup, then publishes only after all release and upgrade checks pass.
6. After that release succeeds, run the separate non-publishing signer verification from `main`. It proves a new runner can restore the original signer again without building an APK or consuming another version code.

The prior v0.2.1 publication used a one-time recovered-APK import: its release manifest records `one_time_recovered_apk_import: true` and `build_origin: Work; original recovered permanent signer`. GitHub Actions imported and verified an APK that was already signed elsewhere; that successful publication did not prove the GitHub environment held persistent signer secrets. Public APK signature reports prove the certificate identity, not possession or recovery of its private key.

## Release through ordinary GitHub development

Commit application changes to `main`, increase the literal `versionCode` in `app/build.gradle.kts` above published releases, and update `versionName` as appropriate. The main push automatically starts permanent release generation. Manual workflow dispatch is not needed once the signing environment is enrolled and verified.

An ordinary commit with an already-published code skips release generation. A commit message containing `[release]` explicitly requests a release and fails if the code has not increased. Optional workflow dispatch also accepts only `main`. Pull requests, fork repositories and other branches cannot sign.

Tags use `v0.2.1-v3`; assets use `ReCaster-0.2.1-v3-permanent-signed.apk`. Code 3 exceeds the original code 1 and previous code 2 debug/test builds. Concurrent release workflows are serialized. Missing credentials fail closed; no replacement key or debug fallback is generated.

## Publication gates

1. Check trusted repository/main/event context, literal app identity and version, and prior published APK version codes.
2. Restore the original key into a unique private runner-temporary directory and verify its pinned certificate before Gradle uses it.
3. Run release security tests, debug and release regressions, debug and release lint, and permanent release assembly.
4. Verify APK certificate, single signer, application ID, version, launcher, non-debuggable state, alignment and checksum; record actual test/lint counts and source commit.
5. Remove temporary signing files, including on failure. No private key directory is uploaded or cached.
6. Install the checksum-pinned original permanent APK in an API 30 emulator. Create a practice record and playback preference through its UI, install the new APK with `adb install -r`, launch it, and verify data preservation.
7. Transfer only approved public release output to a separate publish job. Reverify the APK and installation evidence there.
8. Create/resume a draft GitHub Release, upload assets, download the uploaded APK and verify its signature/checksum before publishing.
9. Check the publicly downloadable APK SHA-256 after publication.

The ordinary `android.yml` workflow stays debug-only and labels its artifact `recaster-debug-NOT-a-permanent-release`. Owners should install the permanent APK from GitHub Releases. Routine updates must not uninstall the existing app. The original code-1 APK in `downloads/` remains the pinned upgrade-acceptance fixture.

Release assets contain the APK, checksum, release manifest, signature/package evidence and upgrade result. Test XML, lint XML and emulator evidence are separate seven-day artifacts. No signing private key, password or recovery file is published.

Emulator acceptance verifies installation continuity and the specific synthetic practice/preference data created by the test. It does not establish physical wand/box compatibility or exhaustive original feature parity.
