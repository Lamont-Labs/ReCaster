# ReCaster Web UI contract

This is a static, client-only companion under `web/`. It must not add an account,
server, external analytics, or additional vendor Bluetooth writes.

## Visual direction

- Match ReCaster's Android palette: Arcane Gold `#E9C77B`, Arcane Ink `#100D19`,
  deep purple `#241831`, surface `#191622`, secondary lavender `#B9A1D0`, and
  warm text `#F1E8D8`.
- Use a restrained magical look, readable serif display headings, and
  phone-first spacing. Keep navigation simple and progressive.
- Reuse ReCaster's own spell-scene artwork from the pinned Android source and
  the licensed movement diagrams in `assets/movement-guides/`.
- Keep the eight extra movement paths labeled as unverified visual suggestions.
- Do not add film stills, third-party product photos, or artwork without a
  documented right to ship it.

## Render API

`index.html` loads `src/app.js`, which uses the `renderApp` function re-exported
by `src/ui.js`:

```js
renderApp(rootElement, state, dispatchAction)
```

The renderer replaces the view from state and delegates button actions to
`dispatchAction({ type, ...fields })`. It must escape user/device strings and
use semantic buttons, headings, status announcements, and accessible labels.

## State shape

```js
{
  screen: "onboarding" | "home" | "first-cast" | "tutorial" | "devices" |
    "casting" | "spells" | "spell-detail" | "profile" | "settings" |
    "restore" | "achievements" | "duel" | "local-duel" | "wifi-duel" |
    "quick-draw" | "challenge" | "practice-duel" | "hue" | "lifx" |
    "tv" | "lighting",
  mode: "wand" | "demo",
  browser: { available: boolean, reason: string },
  capabilities: { liveGesturePractice: false, boxes: false, dueling: false, hue: false },
  connection: { status: string, message: string, name: string, battery: number|null },
  spells: [{ name, category, referenceLevel, description, effects, image, guide }],
  selectedSpell: spell | null,
  lastCast: { name, at, source: "wand" | "simulated" } | null,
  progress: { totalCasts, uniqueSpells, bySpell: [{ name, count, lastCastAt }], recent: [] },
  experience: { wizard, settings, training, records },
  androidProgress: { entries, level, successes, mastered, estimatedUnlockedSpellCount },
  practiceFeedback: string,
  notice: string
}
```

## Actions

- `{ type: "navigate", screen }` for supported app pages
- `{ type: "connect" }`, `{ type: "disconnect" }`
- `{ type: "set-mode", mode: "wand" | "demo" }`
- `{ type: "open-spell", name }`
- `{ type: "start-practice", name }`
- `{ type: "demo-cast", name }`
- `{ type: "demo-reconnect" }`
- `{ type: "save-profile", values }`, `{ type: "update-setting", key, value }`
- `{ type: "game-cast", kind, name }`, `{ type: "game-miss", kind }`
- `{ type: "back" }`

## Safety and truth labels

- Live wand connection is available only in a secure, top-level page with
  Wand Browser's Bluetooth API. An iframe or unsupported browser must explain
  how to open the HTTPS link directly in Wand Browser and still offer the demo.
- Always keep the SIMULATED label visible while demo mode is active. Simulated
  casts update demo-only progress, never real-wand progress.
- Keep unimplemented Box, second-wand, Wi-Fi duel, Hue, LIFX, TV, and Home
  Assistant routes clearly labeled as unavailable in this browser build.
- Gesture practice must be labeled demo-only for this web release. Android
  requires an ATT MTU of at least 235 bytes for motion, while Wand Browser
  exposes no negotiated MTU API. Do not send motion-streaming commands until
  that capability has been measured on a real iPhone and wand.
- Explain that backgrounding or reloading ends the hardware session; require a
  fresh, explicit connect tap.
