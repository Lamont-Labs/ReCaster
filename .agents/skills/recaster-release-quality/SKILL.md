---
name: recaster-release-quality
description: Use when designing, debugging, reviewing, or shipping a native Android ReCaster update. Combines UI design, screenshot audit, root-cause debugging, regression tests, and signed release verification without changing intended wand behavior.
---

# ReCaster release quality

1. **Design.** Keep the printed-grimoire identity and original-screen evidence. Apply UI/UX Pro Max when available, but prefer the actual Android constraints and checked-in UI to generic web recommendations. Keep large serif headings separate from the readable control face. Keep interactive targets at least 48 dp where possible, controls keyboard/screen-reader discoverable, contrast high, and effects subordinate to the labels.
2. **Audit Android.** Capture the existing screens before changing them. Follow the real entry points in the app, not just a render. Check compact screens, font scaling, scroll/keyboard interaction, focused/pressed/disabled states, and no-text-entry paths that should not need hardware.
3. **Debug and test.** Find the underlying cause first. Add a failing regression check for behavior that can be tested. Prove the fix and run unit tests, lint, and a build. Preserve prior acceptance checks; don't replace them with looser checks.
4. **Release.** Use the existing permanent signing workflow. Verify the exact GitHub tag, APK bytes, package, version and signer, plus emulator same-signer update proof. Inspect current signed-release screenshots for the changed flow, including large type for picker changes. Do not claim physical wand or Hue verification based on an emulator. If a release fails, inspect its retained screenshots and UI tree before changing code or navigation.
