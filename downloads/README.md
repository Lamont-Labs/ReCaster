# Historical APK — retired signing identity

Current owner installations and updates come from [GitHub Releases](https://github.com/Lamont-Labs/ReCaster/releases/latest). This older APK is retained as a historical sample; the new release workflow no longer uses it for installation-continuity testing.

[Download ReCaster-0.1.0-v1-permanent-signed.apk](https://github.com/Lamont-Labs/ReCaster/raw/refs/heads/main/downloads/ReCaster-0.1.0-v1-permanent-signed.apk)

| Property | Verified value |
| --- | --- |
| Application ID | `com.lamontlabs.recaster` |
| Version | `0.1.0` (versionCode `1`) |
| APK size | `6722398` bytes |
| Built from source | [`41761f1`](https://github.com/Lamont-Labs/ReCaster/commit/41761f179ba37397aafefd6b79bcff5b37164f50) |
| APK SHA-256 | `1d091e27b0d67321bf6f5793c6d393ae27a92c4b5bb9b52b42165612c3216aaa` |
| Certificate SHA-256 | `D5FA68130A3CB6CF4E5C159438578833100DAA419CD072C89F5B88EB1330FBB6` |

This is the exact APK from the previous signing identity. Its original regression, lint, signature, package, version and API 30 emulator checks were recorded before the key reset. It cannot update v0.2.2 because the certificate changed.

The owner approved public delivery of this APK and checksum on 2026-12-02. Signing private keys, passwords, keystores and recovery files are not included. Physical wand and box compatibility remains untested.

The companion `.apk.sha256` file contains this historical APK's checksum. Before installing v0.2.2, uninstall the existing old-key application; this removes its local data. Later updates signed with the new certificate install over the existing app and preserve data.
