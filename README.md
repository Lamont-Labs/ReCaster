# ReCaster

## Permanent APK releases

Download the publicly accessible owner release from [GitHub Releases](https://github.com/Lamont-Labs/ReCaster/releases/latest). ReCaster is intended only for the owner's personal use. The code-1 APK under `downloads/` is a historical sample signed with the retired key and is not used for current update testing.

Permanent release automation is defined in [release.yml](.github/workflows/release.yml). Once its encrypted signing environment is enrolled and verified, an increasing version code pushed to `main` builds, tests, verifies and publishes a permanently signed update automatically. See [signing and recovery policy](docs/signing.md). Debug CI artifacts are explicitly labeled and are not permanent updates. Physical wand/box compatibility remains untested.

## Historical signing baseline

[Original 0.1.0 APK — historical sample](https://github.com/Lamont-Labs/ReCaster/raw/refs/heads/main/downloads/ReCaster-0.1.0-v1-permanent-signed.apk). This APK uses the retired signing identity and cannot update v0.2.2.

Application ID: `com.lamontlabs.recaster` · versionCode `1` · Android API 26 or newer. Public APK and checksum delivery is owner-authorized; the app is intended for personal use only. Signing keys, passwords and recovery files remain private. See [download verification](downloads/README.md) and [signing and recovery policy](docs/signing.md).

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

Owner decision: repository and release APK remain publicly accessible; ReCaster is intended for the owner's personal use. Keep permanent signing credentials private.

Functional development is frozen at validated source commit 752f6cbe94d8696dc8ff7ad740cd0215c0da3961. Prior Android CI passed assembly, unit tests and lint; physical wand and box compatibility remains unverified. The v0.2.1 public APK was imported after it had been signed outside GitHub Actions; that did not prove persistent GitHub signer access.

Next actions are release operations, not additional feature development: complete PR #2, verify fresh-runner access, publish v0.2.2 with the new permanent signer, and verify same-signer update continuity. No firmware changes. Reopen development only for demonstrated acceptance failures.

### Signing infrastructure status — 2026-12-02

The new permanent signer is enrolled in the `recaster-release` GitHub environment, restricted to `main`. PR #2 contains the release preflight, two-runner signer verification and v0.2.2 release gates. The new certificate requires a one-time uninstall of v0.2.1 before installing v0.2.2; uninstalling removes local app data. See [signing recovery and verification](docs/signing.md). Physical wand and box acceptance remains outstanding.

## Philips Hue room lights

Set up your Hue lights on an updated, HTTPS/API v2-capable Hue Bridge in the Philips Hue app. Put your phone on the same private network. In ReCaster, open **Devices → Connect Philips Hue**, enter the Bridge’s local IPv4 address (available in the Hue app’s Bridge settings or your router), and tap **Verify Hue Bridge**. Press the physical link button and tap **Pair after pressing the Bridge button**. Choose up to six individual lights, enable them for this session, then try **Test Hue with Lumos** or cast with the wand.

Lumos, Lumos Maxima, Nox, Colovaria, Orchideous, Scourgify, and Ventus use the built-in room scenes. Color-capable lights get color changes; white lights use the available power and brightness controls. Bluetooth-only Hue bulbs aren’t supported. Only one room-lighting integration (Hue, LIFX, or Home Assistant) is armed at a time. Reconnect and select your lights again after leaving the app or changing Wi-Fi. The local Bridge application key is encrypted on this phone; forgetting the pairing removes the local copy, and you can revoke ReCaster’s access on the Hue side. No Hue cloud calls are made. Live Bridge/wand behavior still needs a hardware test.

Bridge HTTPS uses only the Philips Hue / Signify Hue manufacturer roots and the bridge ID in the leaf certificate. Root lineage: [Hue HTTPS guidance](https://developers.meethue.com/develop/application-design-guidance/using-https/) and the [public root bundle used by hb-hue-tools](https://github.com/ebaauw/hb-hue-tools/blob/7d7e8f67ad399cb7882eacb0ec3837d19c74519d/lib/HueClient.js#L83-L115). No cleartext or self-signed-trust fallback.

## Private gift dedications

In **Settings → Journey & magic library → Import dedication**, select a ReCaster
dedication pack from this device. ReCaster shows a newly imported dedication
before its regular opening the next time you open the app. **Continue** dismisses
it; **Settings → View dedication** replays it without restarting onboarding or
changing its once-only status. Import the pack without selecting View dedication
to preserve the surprise. A same-signer app update keeps the local dedication.
The dedication is not uploaded, synced, backed up, or bundled in the APK.

An optional private tag shows a wrapped gift before the first reading. Settings replay goes directly to the note, not the wrapping.
The optional offline pack is a ZIP file with extension `.recaster-gift`, at most
5 MiB. Its root contains four named files: `note.json` (version 1, `title`,
`body`, and `signOff` strings, and optionally `giftTag` with single-line `to` and `from` strings), `hall.jpg` (1:2 art),
`signature.png` (transparent decorative image), and `control.png`
(transparent ornamental frame without lettering). ReCaster renders the note
and the accessible Continue control as native UI, not text baked into imagery.

### Cinematic choices

The three silent, original journey scenes play on the first visit to their
corresponding choice. The Sorting Hat precedes choosing a House; the camera
enters Ollivanders before choosing a wand; a Patronus scene leads to the animal
gallery without selecting anything. **Skip scene** is available immediately.
The selection still opens if playback fails or system animations are off.
The dedication's snow is rendered locally below the note and is disabled by
the system motion setting. All films are bundled; no network connection is used.
