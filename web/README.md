# ReCaster Web

A client-only iPhone companion for the Magic Caster Wand. The web app lives in
this directory so it can be reviewed and deployed without changing the Android
application, Android signing, or Android release workflows.

## Browser requirements

- iPhone with iOS 18 or later.
- Wand Browser, opened directly to the HTTPS page as a top-level page.
- A shared password-protected Replit deployment for a private test link. Do not
  publish this companion publicly; recipients should not need Replit accounts.
- Keep Wand Browser in the foreground while connected. Backgrounding or
  reloading invalidates the browser BLE session, so reconnect requires a fresh
  tap and a new device selection.

Wand Browser project: <https://github.com/hito-dev/wand-browser>  
Wand Browser App Store listing: <https://apps.apple.com/app/wand-browser/id6826445524>

## Run locally

```sh
cd web
node scripts/build.mjs
node scripts/dev-server.mjs
```

The development preview is intentionally not a hardware test. Replit's preview
loads inside an iframe; the BLE adapter refuses embedded pages. A secure,
top-level HTTPS page in Wand Browser is required for a physical connection.

## Verify

```sh
cd web
node --test tests/*.test.mjs
node scripts/build.mjs
```

Tests exercise the Android-compatible packet decoder, browser BLE request
filters, GATT setup, battery read, notifications, explicit reconnect behavior,
separate simulated progress, and spell-guide coverage. Simulated tests do not
verify an iPhone or physical wand.

## Bluetooth boundary

The browser adapter uses only the `MCW-` wand name filter and the GATT UUIDs
already used by the Android transport. It reads the standard battery level and
enables the wand notification characteristic. The only vendor write is the
one-byte `[0x01]` keepalive reply that the current Android transport sends after
receiving a keepalive notification. It sends no reset, firmware, box-effect, or
other commands.

Live motion practice stays disabled. The Android app requires an ATT MTU of at
least 235 bytes for motion, and Wand Browser does not expose the negotiated MTU.
The practice screen therefore uses clearly marked demo data until a real iPhone
and wand test confirms a safe path.

## Movement artwork

The 53 supplied diagram PNGs are MIT-licensed. The production build copies them
and their license from `app/src/main/assets/movement-guides/`; source diagrams are from
<https://github.com/eigger/hass-magic-caster-wand/tree/2ed02ba5c0e3c9ef601fd8c5cd5530fd44576f96/docs/gestures>.
The eight additional ReCaster paths are explicitly labeled visual-only
suggestions and do not claim to be original or verified gestures.

## Physical acceptance checklist

1. Open the password-protected HTTPS link directly in Wand Browser on an iPhone
   running iOS 18 or later.
2. Select **Connect to wand**, then choose the already-opened `MCW-` wand.
3. Confirm the live connection and notification status appear; battery is shown
   only if the wand exposes the standard battery characteristic.
4. Perform one spell on that wand and confirm its decoded spell name appears as
   a real wand cast and increments wand-only local progress.
5. Background the page, return, and confirm it requires a manual reconnect.

Do not treat demo casts or desktop tests as hardware acceptance.
