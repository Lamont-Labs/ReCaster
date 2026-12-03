# Original functionality restoration roadmap — 2026-12-01

Owner directive: stop expanding extras; restore original functionality for personal use. This supersedes the expansion priorities in functionality-coverage.md. Existing additions are frozen, not automatically deleted.

## Baseline
Task 093 CI passed (run 46715414995). Repository source inventory and existing functionality-coverage, restoration-compatibility, upstream-audit and personal-use-scope documents reviewed. No new physical or emulator verification. Original feature evidence remains community-derived and incomplete.

| Capability | Current source coverage | Remaining restoration gate |
|---|---|---|
| Wand and box BLE | AndroidBleTransport, WandProtocol, BoxEffects | Physical discovery, pairing, battery, notifications, reconnect |
| Casting | CastingSession, MotionProjector, DirectionalMatcher, GestureLibrary | Import original references; real gesture acceptance |
| Spell library | SpellCatalog | 61-entry inventory with visual guides for all spells; eight are explicitly unverified suggestions, and live matching still needs local SVG templates |
| Wand/box effects | MacroCompiler, MacroJsonImport, EffectEncoder | Actual manifest import and physical LEDs; haptics disabled pending verified commands |
| Sound/video/Patronus | LocalMediaStore, EventMedia, PatronusMedia | Lawful local resource restoration, codec/playback validation |
| Profile and practice | WizardProfile, Training | Original onboarding, unlock and mastery behavior comparison |
| Quick Draw | QuickDraw | Community-derived first-correct-spell behavior implemented; device acceptance |
| Other dueling/challenges | Duel, LocalDuel, CastingChallenge | Establish original provenance before further changes |
| Environmental effects | LightingGateway, LightingRules | Original supported providers and commands need evidence; Home Assistant adapter is not proof of parity |
| UI | MainActivity | Original experience comparison; emulator and phone acceptance |
| Private installation | Existing signing configuration | Owner-controlled stable signer, private APK and update test |

## Ordered remaining work
1. Inspect actual restoration import path and fix concrete compatibility defects for original spellbook, SVG and media files. Do not commit proprietary assets.
2. Review original onboarding, spell availability and progression against documented evidence. Restore only evidenced missing behavior.
3. Review original wand and box connection lifecycle; fix evidenced reconnect and effect compatibility issues. No firmware updates or unverified haptic commands.
4. Compare original UI and supported integrations using available reference evidence; do not invent original features.
5. Prepare private signed APK, verify installation and update continuity, and test local resource imports.
6. After gift presentation, perform owner-assisted physical acceptance of wand and box. Hardware remains unopened until then.

## Frozen
No expansion of calibration analytics, evidence exports, checkpoint infrastructure, custom game modes, custom spells, commercial features or community extensions. Retain existing code unless a reviewed change is required for original functionality. Regression tests should support concrete restoration fixes rather than become an independent development program.

## Acceptance
No public APK, no Replit, no proprietary assets in Git, no percentage parity claims. CI success is not physical compatibility. Original feature list is not independently exhaustive. Missing resources and hardware access are explicit blockers.
