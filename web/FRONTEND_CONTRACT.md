# ReCaster Web UI contract

This is a static, client-only companion under `web/`. It must not add an account,
server, external analytics, or additional vendor Bluetooth writes.

## Visual direction

- Match ReCaster's Android palette: Arcane Gold `#E9C77B`, Arcane Ink `#100D19`,
  deep purple `#241831`, surface `#191622`, secondary lavender `#B9A1D0`, and
  warm text `#F1E8D8`.
- Use a restrained magical look, readable serif display headings, and
  phone-first spacing. Keep navigation simple and progressive.
- Use only the licensed movement diagrams in `assets/movement-guides/`, plus
  the locally generated visual-only suggestion paths supplied in state.
- Do not add copyrighted film, franchise, or product artwork.

## Render API

Create `index.html`, `styles.css`, and `src/ui.js`. The page loads
`src/app.js`, which calls:

```js
renderApp(rootElement, state, dispatchAction)
```

The renderer replaces the view from state and delegates button actions to
`dispatchAction({ type, ...fields })`. It must escape user/device strings and
use semantic buttons, headings, status announcements, and accessible labels.

## State shape

```js
{
  screen: "home" | "wand" | "spells" | "spell-detail" | "practice" | "progress",
  mode: "wand" | "demo",
  browser: { available: boolean, reason: string },
  capabilities: { liveGesturePractice: false, boxes: false, dueling: false, hue: false },
  connection: { status: string, message: string, name: string, battery: number|null },
  spells: [{ name, category, referenceLevel, guide: { kind, image, instruction, points } }],
  selectedSpell: spell | null,
  lastCast: { name, at, source: "wand" | "simulated" } | null,
  progress: { totalCasts, uniqueSpells, bySpell: [{ name, count, lastCastAt }], recent: [] },
  practiceFeedback: string,
  notice: string
}
```

## Actions

- `{ type: "navigate", screen }` for `home`, `wand`, `spells`, `practice`, or `progress`
- `{ type: "connect" }`, `{ type: "disconnect" }`
- `{ type: "set-mode", mode: "wand" | "demo" }`
- `{ type: "open-spell", name }`
- `{ type: "demo-cast", name }`
- `{ type: "demo-reconnect" }`
- `{ type: "demo-practice", name }`
- `{ type: "back" }`

## Safety and truth labels

- Live wand connection is available only in a secure, top-level page with
  Wand Browser's Bluetooth API. An iframe or unsupported browser must explain
  how to open the HTTPS link directly in Wand Browser and still offer the demo.
- Always keep the SIMULATED label visible while demo mode is active. Simulated
  casts update demo-only progress, never real-wand progress.
- Do not show dead controls for box effects, dueling, Hue, or firmware.
- Gesture practice must be labeled demo-only for this web release. Android
  requires an ATT MTU of at least 235 bytes for motion, while Wand Browser
  exposes no negotiated MTU API. Do not send motion-streaming commands until
  that capability has been measured on a real iPhone and wand.
- Explain that backgrounding or reloading ends the hardware session; require a
  fresh, explicit connect tap.
