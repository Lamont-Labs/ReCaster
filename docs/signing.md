# Permanent Android signing and automated releases

ReCaster now uses a newly generated permanent signing identity, authorized by the owner after the previous identity became unavailable. The previous key is retired. Debug-signed APKs cannot update the permanent installation.

| Property | Enrolled value |
| --- | --- |
| Application ID | `com.lamontlabs.recaster` |
| Keystore / alias | PKCS12 / `recaster` |
| Key | RSA 3072, SHA256withRSA |
| Certificate SHA-256 | `63E3B500C99BA3BB14583504050965B636A58FF91B52B9C74E909EA6412D99B0` |

The repository and GitHub Releases remain publicly accessible at the owner's request; the application is intended only for the owner's personal use. Private keys, passwords, recovery files and encoded keystore contents must never enter commits, workflow logs, GitHub artifacts or releases. Retain independent owner-controlled encrypted backups.

## GitHub-owned signing environment

GitHub Actions is the durable source of signing credentials. Releases do not depend on a Replit session, Replit secrets, a developer workstation, or a runner surviving between jobs. The permanent release workflow is `.github/workflows/release.yml`; its build job uses the `recaster-release` GitHub environment. Configure that environment with a custom deployment branch policy allowing only the branch `main`, and no routine manual approval requirement. Four encrypted environment secrets are required:

- `RECASTER_KEYSTORE_BASE64`: the new PKCS12 file encoded as Base64.
- `RECASTER_STORE_PASSWORD`: the new store password.
- `RECASTER_KEY_ALIAS`: `recaster`.
- `RECASTER_KEY_PASSWORD`: the new key password.

Enroll using GitHub's encrypted Secrets API or authenticated `gh secret set --env recaster-release --repo Lamont-Labs/ReCaster`, supplying values through standard input. Do not use command arguments, workflow inputs or source files for secret values. Verify the four secret names, the main-only environment branch policy, and a successful signing workflow before treating enrollment as operational. Secret names alone do not establish that their values work.

Default workflow permissions remain read-only. Only the separate publish job receives `contents: write`; it has no signing environment. Actions are pinned to full commit SHAs. Signing configuration caching is disabled, and the runner key lives outside the checkout and Gradle caches.

The release job checks for all four non-empty environment secrets immediately after checkout, before Java, Gradle, or Android SDK setup. It then verifies the pinned certificate and proves the permanent private key can sign and verify a temporary in-memory challenge before installing Gradle or Android tooling. Diagnostics name missing or invalid fields but never print secret values. Release signing remains fail-closed.

Run **Verify permanent Android signer** from the `main` branch after credential enrollment or changes. Its two-job matrix uses independent fresh GitHub-hosted runners; each verifies the pinned certificate and private-key access and retains only a non-secret JSON report. It does not build an APK, create a tag, publish a release, or consume a version code.

### Owner recovery and backup procedure

1. Keep the delivered `ReCaster-Permanent-Signing-Backup-ENCRYPTED.html` file and its archive passphrase in separate owner-controlled locations. The HTML decrypts locally in a browser and makes no network requests.
2. The decrypted private ZIP contains `ReCaster-Permanent-Signing-Key.p12` and `ReCaster-Signing-Recovery-PRIVATE.txt`. Treat both and every password in them as private signing material. Verify the certificate SHA-256 is exactly `63E3B500C99BA3BB14583504050965B636A58FF91B52B9C74E909EA6412D99B0`.
3. If GitHub ever needs recovery, use the PKCS12 bytes and recovery instructions to restore the four encrypted `recaster-release` environment secrets. Keep the alias `recaster`. Do not send the ZIP, recovery text, encoded keystore, or passwords in chat or commit them anywhere.
4. Keep at least two encrypted, owner-controlled backup copies in separate locations, and retain the archive passphrase separately. Do not store backups in the public repository, GitHub artifacts/releases, workflow logs, or Replit Secrets.
5. `RECASTER_BACKUP_ARCHIVE_PASSPHRASE` was used only to encrypt the delivered archive; GitHub Actions does not use it. Remove this temporary Replit Secret after downloading the backup.
6. The release workflow and `recaster-release` GitHub environment are the persistent signing source. New GitHub-hosted runners restore the signer independently; releases do not depend on Replit sessions, a developer workstation, or runners surviving between jobs.

The prior v0.2.1 publication used a one-time recovered-APK import: its release manifest records `one_time_recovered_apk_import: true` and `build_origin: Work; original recovered permanent signer`. GitHub Actions imported and verified an APK that was already signed elsewhere; that successful publication did not prove the GitHub environment held persistent signer secrets. Public APK signature reports prove the certificate identity, not possession or recovery of its private key.

## Release through ordinary GitHub development

Commit application changes to `main`, increase the literal `versionCode` in `app/build.gradle.kts` above published releases, and update `versionName` as appropriate. The main push automatically starts permanent release generation. Manual workflow dispatch is not needed once the signing environment is enrolled and verified.

An ordinary commit with an already-published code skips release generation. A commit message containing `[release]` explicitly requests a release and fails if the code has not increased. Optional workflow dispatch also accepts only `main`. Pull requests, fork repositories and other branches cannot sign.

The v0.2.2 release uses tag `v0.2.2-v4` and asset `ReCaster-0.2.2-v4-permanent-signed.apk`. Its source version remains code 4. A private, temporary code-5 test APK is generated only to prove future update compatibility; it is not published, tagged, or included in the public release assets. Concurrent release workflows are serialized. Missing credentials fail closed; no debug fallback is generated.

## Publication gates

1. Check trusted repository/main/event context, literal app identity and version, and prior published APK version codes.
2. Restore the permanent key into a unique private runner-temporary directory and verify its pinned certificate before Gradle uses it.
3. Run release security tests, debug and release regressions, debug and release lint, and permanent release assembly.
4. Verify APK certificate, single signer, application ID, version, launcher, non-debuggable state, alignment and checksum; record actual test/lint counts and source commit.
5. Remove temporary signing files, including on failure. No private key directory is uploaded or cached.
6. Install v0.2.2 fresh in an API 30 emulator. Create a practice record and playback preference through its UI, then install the private code-5 test build with `adb install -r`. Verify both APKs have the pinned certificate, the update launches, and both data records are preserved.
7. Transfer only approved public release output to a separate publish job. Reverify the APK and installation evidence there.
8. Create/resume a draft GitHub Release, upload assets, download the uploaded APK and verify its signature/checksum before publishing.
9. Check the publicly downloadable APK SHA-256 after publication.

The ordinary `android.yml` workflow stays debug-only and labels its artifact `recaster-debug-NOT-a-permanent-release`. Owners should install the permanent APK from GitHub Releases. The signing reset means v0.2.1 and older installations must be uninstalled once before installing v0.2.2; uninstalling removes local app data. Back up any data needed first. Later updates signed with this new key install in place and preserve app data. The code-1 APK in `downloads/` is retained only as a historical old-key sample and is no longer used in upgrade acceptance.

Release assets contain the APK, checksum, release manifest, signature/package evidence and upgrade result. Test XML, lint XML and emulator evidence are separate seven-day artifacts. No signing private key, password or recovery file is published.

Emulator acceptance verifies installation continuity and the specific synthetic practice/preference data created by the test. It does not establish physical wand/box compatibility or exhaustive original feature parity.
