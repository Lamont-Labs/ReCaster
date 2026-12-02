# ReCaster

## Permanent APK releases

Download owner installations and updates from [GitHub Releases](https://github.com/Lamont-Labs/ReCaster/releases/latest). The original code-1 APK under `downloads/` is retained for installation-continuity testing.

Permanent release automation is defined in [release.yml](.github/workflows/release.yml). Once its encrypted signing environment is enrolled and verified, an increasing version code pushed to `main` builds, tests, verifies and publishes a permanently signed update automatically. See [signing and recovery policy](docs/signing.md). Debug CI artifacts are explicitly labeled and are not permanent updates. Physical wand/box compatibility remains untested.

## Original permanent baseline

[Original 0.1.0 APK — upgrade-test fixture](https://github.com/Lamont-Labs/ReCaster/raw/refs/heads/main/downloads/ReCaster-0.1.0-v1-permanent-signed.apk). Use GitHub Releases above for current premium updates.

Application ID: `com.lamontlabs.recaster` · versionCode `1` · Android API 26 or newer. The owner authorized public APK and checksum delivery on 2026-12-02. Signing keys, passwords and recovery files remain private. See [download verification](downloads/README.md).

Unofficial native Android companion for discontinued Magic Caster Wand hardware.

## Mission
Restore offline Bluetooth connectivity, spell recognition, wand and box effects, training, progression and dueling.

## Architecture
Kotlin, Jetpack Compose, BLE transport abstraction, simulated transport, local persistence. Application ID: com.lamontlabs.recaster.

## Constraints
Preserve original firmware. Never invoke DFU or undocumented writes. Audit upstream licenses before reuse. No proprietary media committed. Simulated tests do not establish physical compatibility.

## References
- https://github.com/Blues-Hailfire/OpenCaster
- https://github.com/TeamRECaster/magic-caster-ble
- https://github.com/Dakewlmancoding/OpenMagicCasterWand

## Milestones
1. Protocol and license audit
2. Android foundation and CI
3. BLE diagnostics and simulator
4. Spell recognition and effects
5. Training and progression
6. Physical acceptance and signed APK

## Release candidate freeze

Android debug build, unit tests and lint passed at commit fbe411e0753c095a6a6a7798dbe767a369dddcd9 ([CI evidence](https://github.com/Lamont-Labs/ReCaster/actions/runs/46920217835)). Physical hardware compatibility is not established.

The remaining pre-gift release sequence is fixed:

- 150: Release audit and scope freeze.
- 151: Consumer casting interaction and release-blocking UI defects only.
- 152: Original resource import compatibility; use lawful local resources or clearly identified synthetic fixtures.
- 153: Final Android build, regression, lint and supported installation checks.
- 154: Private signed release candidate using the owner-controlled permanent signer.
- 155: Release readiness review and explicit outstanding acceptance gates.

No optional features or speculative hardware changes. No proprietary assets in Git, firmware updates or premature hardware opening. Public delivery of the verified APK was authorized by the owner on 2026-12-02.

### Release gates

- Signed APK: permanent key is enrolled and privately backed up; see [signing policy](docs/signing.md). Public delivery of the verified APK and checksum is authorized; signing credentials remain private. Debug CI is not permanent signing.
- Resource restoration: actual original assets have not been verified; synthetic fixtures do not establish original asset compatibility.
- Installation: verify on a supported Android environment, including same-signer update continuity when available.
- Physical acceptance: deferred until gift presentation; verify discovery, connection, battery, casting, lights, box and reconnect. Haptics remain disabled pending verified hardware behavior.
- Original feature parity: incomplete evidence for unlock rules, environmental integrations and original presentation. Do not claim full parity.

A private candidate may be prepared before hardware acceptance, but must be labeled hardware-unverified. Any extension beyond task 155 requires a concrete release blocker, not optional polish.

## Historical readiness review — 2026-12-02

Owner decision: repository remains public. Keep permanent signing credentials private. Public APK and checksum delivery was subsequently authorized by the owner on 2026-12-02.

Functional development is frozen at validated source commit 752f6cbe94d8696dc8ff7ad740cd0215c0da3961. [Android CI 46924360211](https://github.com/Lamont-Labs/ReCaster/actions/runs/46924360211) passed assembly, unit tests and lint; debug artifact 15630712963 was available at review. Expected regression inventory is 348; exact executed count not independently confirmed. Task 154 remains blocked on owner-controlled signing environment and private delivery; task 155 review is complete. No permanent signed APK or physical acceptance is claimed.

Next actions are release operations, not additional feature development: establish permanent signer outside public GitHub artifacts, build and verify release APK, deliver privately, verify installation and update continuity, import lawful local resources, and test wand/box after gift presentation. No firmware changes. Reopen development only for demonstrated acceptance failures.

### Private release operations — 2026-12-02

Permanent signing is now enrolled, with an encrypted owner backup and separate recovery credentials. A compact-screen emulator check exposed a release-blocking Spellbook layout issue: fixed import controls could consume all available height and hide the spell list. The existing controls now scroll with the existing list. No new features, resources, firmware changes or redesign were introduced. Private release verification records accompany the signed APK; physical wand and box acceptance remains outstanding.
