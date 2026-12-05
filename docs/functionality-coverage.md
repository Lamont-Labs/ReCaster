# ReCaster functionality coverage — 2026-12-03

Scope: private personal Android companion. Public GitHub APK downloads were authorized for the owner's personal installation; no broader distribution or commercial use. Hardware remains sealed.

## Evidence
Source inventory and license metadata inspected. Hardware remains sealed; no physical wand or box acceptance is established by this audit.

Comparison sources (community preservation, not official complete original specification):
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/README.md
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/gui.md
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/duel.md
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/media.md
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/spells.md
- https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/environment.md

The supplied screenshot shows ReCaster's spellbook movement-guide panel, not the original app's onboarding or progression screens. No original tutorial sequence, profile levels, or unlock thresholds can be verified from it. Treat catalog levels as reference metadata and the ten-success practice goal as ReCaster-local tracking; neither gates spells or actions.

## Coverage
| Capability | ReCaster state | Remaining gate |
|---|---|---|
| BLE discovery, battery, notifications | Implemented | Physical wand and box |
| Motion capture, directional matching | Implemented | Real casts, per-spell thresholds and confusion testing |
| 61 spell entries | Built-in visual guides for all 61: 53 MIT-licensed diagrams and 8 original unverified suggestions | Guides are not recognition templates; only templates enable optional local motion matching |
| Wand firmware spell events | Accepted without a local template; observed names are saved for wand-only challenge pools | The exact firmware-supported spell set remains wand-specific and physically unverified |
| Wand light patterns | 60 community patterns from eigger's MIT-licensed source are bundled by default; custom imports can override them | Haptic commands are not sent; actual light response remains physically unverified |
| Haptics | Policy only, disabled | Review initialization and physical validation |
| Audio, payoff video, Patronus, event media | Local import/playback | Restore actual files; validate codecs and storage limits |
| House and wizard profile | Implemented | Original profile parity unknown |
| Practice tracking | ReCaster-local ten-success goal; catalog spells and actions are not level-gated | Original onboarding, profile levels, and unlock rules cannot be verified from the supplied reference |
| Quick Draw | Community-derived first-correct-spell behavior; targets use observed firmware spells or available local motion templates | Device acceptance |
| NPC duel | Custom implementation | Original parity not established |
| Clash and Duelling Club | Missing | Community extensions, not established original requirements |
| Multiple wands | Two player implementation | Physical concurrency and fair event timing |
| Automatic stream recovery | Implemented | Real hardware timing; automatic reconnect missing |
| Wand display mode, per-wand color | Missing | Community extension; optional |
| Guided calibration, labelled cast export | Missing | Important for recognition validation |
| Environmental lighting | Home Assistant adapter | Actual gateway test; original provider compatibility unknown |
| Interactive pumpkin environment | Missing | Community extension, optional |
| Settings and encrypted gateway | Implemented | Android device storage tests |
| Original app visual experience | Partial | Core casting is prominent and optional tools are collapsed; original UI parity and accessibility still need device review |
| Permanent signed APK | Signing configuration only | Owner-controlled key and update test |

## Priority order
1. Verify bundled MIT effect data, firmware spell observation and optional local-resource imports in CI. No proprietary assets in Git.
2. Compare mastery and Quick Draw behavior with original references when available; keep community-derived behavior labeled and do not infer unlocks.
3. Implement live cast visualization, guided calibration and local labelled trace export; synthetic perturbation and rejection tests.
4. Improve connection lifecycle and per-wand profiles; review haptic initialization without enabling unverified writes.
5. Add missing original functionality only where evidence supports it. Clash, Club, pumpkin and local control API are optional community extensions, not prerequisites for original parity.
6. Emulator UI acceptance, import and persistence tests, signed private APK preparation.
7. After gift opening: physical read-only discovery, battery and notifications, motion, known firmware spells, imported gestures, wand LEDs, box LEDs, reviewed haptics, reconnect and multiplayer where hardware exists.

## Acceptance rule
No percentage parity claim. No claim of hardware compatibility based on CI. Official original feature list is not available in this audit; community documentation is evidence, not exhaustive proof. Do not open the gift for development. No Replit dependency, firmware update or proprietary asset commit.
