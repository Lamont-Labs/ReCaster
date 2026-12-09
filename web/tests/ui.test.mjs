import test from "node:test";
import assert from "node:assert/strict";
import { renderApp } from "../src/ui.js";
import { SPELLS } from "../src/spell-catalog.js";

function createRoot() {
  return {
    innerHTML: "",
    onclick: null,
    querySelectorAll() { return []; },
    querySelector() { return null; },
    contains() { return true; },
  };
}

function makeState(overrides = {}) {
  return {
    screen: "wand",
    mode: "wand",
    browser: { available: false, reason: "Open this page directly in Wand Browser; embedded previews cannot access the wand." },
    capabilities: { liveGesturePractice: false, boxes: false, dueling: false, hue: false },
    connection: { status: "unsupported", message: "Open in Wand Browser.", name: "", battery: null },
    spells: SPELLS,
    selectedSpell: null,
    lastCast: null,
    progress: { totalCasts: 0, uniqueSpells: 0, bySpell: [], recent: [] },
    practiceFeedback: "",
    notice: "",
    ...overrides,
  };
}

test("unsupported browser screen explains the top-level Wand Browser requirement", () => {
  const root = createRoot();
  renderApp(root, makeState(), () => {});
  assert.match(root.innerHTML, /Wand Browser is required for a live connection/);
  assert.match(root.innerHTML, /directly in Wand Browser as a top-level page/);
  assert.match(root.innerHTML, /Explore demo instead/);
  assert.match(root.innerHTML, /Find Wand Browser in the App Store/);
});

test("demo cast UI keeps simulated activity visibly separate", () => {
  const root = createRoot();
  renderApp(root, makeState({
    screen: "home",
    mode: "demo",
    connection: { status: "connected", message: "SIMULATED wand connected.", name: "MCW-DEMO (SIMULATED)", battery: null },
    lastCast: { name: "Lumos", at: "2026-12-09T12:00:00.000Z", source: "simulated" },
  }), () => {});
  assert.match(root.innerHTML, /SIMULATED/);
  assert.match(root.innerHTML, /Disconnect simulated wand/);
  assert.match(root.innerHTML, /Last cast · SIMULATED/);
  assert.match(root.innerHTML, /Demo casts and counts are separate from your wand/);
});

test("gesture practice makes the unsupported live-motion boundary explicit", () => {
  const root = createRoot();
  const spell = SPELLS.find((item) => item.name === "Depulso");
  renderApp(root, makeState({
    screen: "practice",
    mode: "wand",
    selectedSpell: spell,
    connection: { status: "disconnected", message: "Tap connect.", name: "", battery: null },
  }), () => {});
  assert.match(root.innerHTML, /SIMULATED · DEMO ONLY/);
  assert.match(root.innerHTML, /Android requires an ATT MTU of at least 235 bytes/);
  assert.match(root.innerHTML, /ReCaster visual suggestion/);
  assert.match(root.innerHTML, /Switch to SIMULATED practice/);
});

test("UI actions use the documented dispatch interface", () => {
  const root = createRoot();
  const actions = [];
  renderApp(root, makeState({ screen: "home" }), (action) => actions.push(action));
  const modeButton = { dataset: { action: "set-mode", mode: "demo" } };
  root.onclick({ target: { closest: () => modeButton } });
  assert.deepEqual(actions, [{ type: "set-mode", mode: "demo" }]);
});
