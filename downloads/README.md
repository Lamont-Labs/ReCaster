# Original permanent APK — installation-test fixture

Current premium owner installations and updates come from [GitHub Releases](https://github.com/Lamont-Labs/ReCaster/releases/latest). This folder retains the original permanent signing baseline for automated update-continuity testing.

[Download ReCaster-0.1.0-v1-permanent-signed.apk](https://github.com/Lamont-Labs/ReCaster/raw/refs/heads/main/downloads/ReCaster-0.1.0-v1-permanent-signed.apk)

| Property | Verified value |
| --- | --- |
| Application ID | `com.lamontlabs.recaster` |
| Version | `0.1.0` (versionCode `1`) |
| APK size | `6722398` bytes |
| Built from source | [`41761f1`](https://github.com/Lamont-Labs/ReCaster/commit/41761f179ba37397aafefd6b79bcff5b37164f50) |
| APK SHA-256 | `1d091e27b0d67321bf6f5793c6d393ae27a92c4b5bb9b52b42165612c3216aaa` |
| Certificate SHA-256 | `D5FA68130A3CB6CF4E5C159438578833100DAA419CD072C89F5B88EB1330FBB6` |

This is the exact permanent-key-signed release APK verified before upload. Both regression variants passed 348 tests each; both lint variants completed with zero errors, six warnings and 22 informational findings each. Signature, package ID and version checks passed. Android 11/API 30 emulator installation, launch and same-signer higher-version update checks passed, including preservation of simulated practice data and a saved preference.

The owner approved public delivery of this APK and checksum on 2026-12-02. Signing private keys, passwords, keystores and recovery files are not included. Physical wand and box compatibility remains untested.

The companion `.apk.sha256` file contains the baseline checksum. Routine permanent updates install over the existing application with the same signer and preserve data. Use the current permanent APK from GitHub Releases for updates.
