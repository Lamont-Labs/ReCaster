import test from "node:test";
import assert from "node:assert/strict";
import { renderApp } from "../src/ui.js";
import { SPELLS } from "../src/spell-catalog.js";

function createRoot() {
  return {
    innerHTML: "",
    onclick: null,
    onsubmit: null,
    onchange: null,
    oninput: null,
    querySelectorAll() { return []; },
    querySelector() { return null; },
    contains() { return true; },
  };
}

function makeState(overrides = {}) {
  return {
    screen: "home",
    mode: "wand",
    browser: { available: false, reason: "Open this page directly in Wand Browser; embedded previews cannot access the wand." },
    capabilities: { liveGesturePractice: false, boxes: false, dueling: false, hue: false },
    connection: { status: "unsupported", message: "Open in Wand Browser.", name: "", battery: null },
    spells: SPELLS,
    selectedSpell: null,
    lastCast: null,
    androidProgress: {
      entries: [],
      level: 1,
      successes: 0,
      mastered: 0,
      estimatedUnlockedSpellCount: 5,
      pointsInLevel: 0,
    },
    experience: {
      wizard: { name: "Wizard", house: "Gryffindor", patronus: "Random", wandName: "", wandDesign: "Classic" },
      settings: { autoVideo: true, wandColor: "#d4af37" },
      records: { physical: {}, simulated: {} },
    },
    notice: "",
    ...overrides,
  };
}

test("unsupported device screen tells the user to open the top-level page in Wand Browser", () => {
  const root = createRoot();
  renderApp(root, makeState({ screen: "devices" }), () => {});
  assert.match(root.innerHTML, /Wand Browser is required for live Bluetooth/);
  assert.match(root.innerHTML, /embedded previews cannot access the wand/);
  assert.match(root.innerHTML, /Try simulated mode/);
  assert.match(root.innerHTML, /Second wand/);
});

test("home screen uses the four Android navigation destinations and Android artwork", () => {
  const root = createRoot();
  renderApp(root, makeState(), () => {});
  assert.match(root.innerHTML, /RECASTER/);
  assert.match(root.innerHTML, /Home/);
  assert.match(root.innerHTML, /Devices/);
  assert.match(root.innerHTML, /Spells/);
  assert.match(root.innerHTML, /Duel/);
  assert.match(root.innerHTML, /assets\/android-art\/art_hd_lumos.webp/);
});

test("spell detail identifies licensed diagrams and explicitly unverified suggestions", () => {
  const root = createRoot();
  renderApp(root, makeState({
    screen: "spell-detail",
    selectedSpell: SPELLS.find((item) => item.name === "Depulso"),
  }), () => {});
  assert.match(root.innerHTML, /UNVERIFIED RECASTER SUGGESTION/);
  assert.match(root.innerHTML, /Not a verified wand gesture/i);
  assert.match(root.innerHTML, /live wand-motion practice scoring is not available/i);
});

test("live casting explains the iOS motion and MTU limitation", () => {
  const root = createRoot();
  renderApp(root, makeState({ screen: "casting" }), () => {});
  assert.match(root.innerHTML, /Android requires an ATT MTU of at least 235 bytes/);
  assert.match(root.innerHTML, /will not send motion-start commands/);
});

test("demo activity remains labeled as simulated and separate", () => {
  const root = createRoot();
  renderApp(root, makeState({
    screen: "casting",
    mode: "demo",
    connection: { status: "connected", message: "SIMULATED wand connected.", name: "MCW-DEMO (SIMULATED)", battery: null },
    lastCast: { name: "Lumos", at: "8:02 PM", source: "simulated" },
  }), () => {});
  assert.match(root.innerHTML, /SIMULATED CAST/);
  assert.match(root.innerHTML, /Simulate Lumos/);
});

test("UI actions dispatch normalized data attributes", () => {
  const root = createRoot();
  const actions = [];
  renderApp(root, makeState(), (action) => actions.push(action));
  const button = { dataset: { action: "navigate", screen: "spells" } };
  root.onclick({ target: { closest: () => button } });
  assert.deepEqual(actions, [{ type: "navigate", screen: "spells" }]);
});
