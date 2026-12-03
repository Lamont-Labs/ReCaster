# ReCaster functionality coverage — 2026-11-30

Scope: private personal Android companion. Public development repository only; no public APK distribution. Hardware remains sealed.

## Evidence
CI run 46582133689 passed after encrypted settings integration. Source inventory inspected on main. 205 previously committed unit tests; no physical or emulator acceptance established by this audit.

Comparison sources (community preservation, not official complete original specification):
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/README.md
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/gui.md
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/duel.md
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/media.md
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/spells.md
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/environment.md

## Coverage
| Capability | ReCaster state | Remaining gate |
|---|---|---|
| BLE discovery, battery, notifications | Implemented | Physical wand and box |
| Motion capture, directional matching | Implemented | Real casts, per-spell thresholds and confusion testing |
| 61 spell entries | Built-in visual guides for all 61: 53 MIT-licensed diagrams and 8 original unverified suggestions | Live matching still requires separate local SVG templates; suggestions are visual-only |
| Original wand and box macros | Local import supported | Actual manifest compatibility, physical effects |
| Haptics | Policy only, disabled | Review initialization and physical validation |
| Audio, payoff video, Patronus, event media | Local import/playback | Restore actual files; validate codecs and storage limits |
| House and wizard profile | Implemented | Original profile parity unknown |
| Practice and mastery | Partial | Original ten-success mastery rule reported by community; verify and align |
| Quick Draw | Partial | Community reports original first correct spell wins, wrong spell ignored; current elimination differs |
| NPC duel | Custom implementation | Original parity not established |
| Clash and Duelling Club | Missing | Community extensions, not established original requirements |
| Multiple wands | Two player implementation | Physical concurrency and fair event timing |
| Automatic stream recovery | Implemented | Real hardware timing; automatic reconnect missing |
| Wand display mode, per-wand color | Missing | Community extension; optional |
| Guided calibration, labelled cast export | Missing | Important for recognition validation |
| Environmental lighting | Home Assistant adapter | Actual gateway test; original provider compatibility unknown |
| Interactive pumpkin environment | Missing | Community extension, optional |
| Settings and encrypted gateway | Implemented | Android device storage tests |
| Original app visual experience | Partial | UI review, onboarding, navigation, accessibility |
| Permanent signed APK | Signing configuration only | Owner-controlled key and update test |

## Priority order
1. Restoration compatibility: validate actual manifest structure and file naming against preserved sources; provide local-only import instructions and coverage report. Check 512 MiB media quota against actual unpacked bytes (533 MB download is not proof of fit). No proprietary assets in Git.
2. Align mastery and Quick Draw behavior with documented original rules, explicitly marking community-derived evidence.
3. Implement live cast visualization, guided calibration and local labelled trace export; synthetic perturbation and rejection tests.
4. Improve connection lifecycle and per-wand profiles; review haptic initialization without enabling unverified writes.
5. Add missing original functionality only where evidence supports it. Clash, Club, pumpkin and local control API are optional community extensions, not prerequisites for original parity.
6. Emulator UI acceptance, import and persistence tests, signed private APK preparation.
7. After gift opening: physical read-only discovery, battery and notifications, motion, known firmware spells, imported gestures, wand LEDs, box LEDs, reviewed haptics, reconnect and multiplayer where hardware exists.

## Acceptance rule
No percentage parity claim. No claim of hardware compatibility based on CI. Official original feature list is not available in this audit; community documentation is evidence, not exhaustive proof. Do not open the gift for development. No Replit, firmware update, public APK release or proprietary asset commit.
