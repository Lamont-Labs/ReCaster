import { HOUSES } from "./android-state-store.js";

const PATRONUS_FORMS = [
  "Albatross", "Arctic fox", "Badger", "Bat", "Beaver", "Bison", "Black bear", "Bobcat",
  "Brown bear", "Butterfly", "Chameleon", "Cheetah", "Coyote", "Crane", "Crocodile", "Crow",
  "Deer", "Dingo", "Dog", "Dolphin", "Dragonfly", "Eagle", "Elephant", "Elk", "Falcon",
  "Fox", "Frog", "Giraffe", "Hare", "Hawk", "Hedgehog", "Heron", "Hippopotamus", "Horse",
  "House cat", "Humpback whale", "Jackal", "Kangaroo", "Kingfisher", "Koala", "Leopard",
  "Lion", "Lynx", "Moose", "Moth", "Octopus", "Orca", "Otter", "Owl", "Panda", "Parrot",
  "Penguin", "Polar bear", "Rabbit", "Raccoon", "Raven", "Red fox", "Reindeer", "Rhinoceros",
  "Salmon", "Sea lion", "Sea turtle", "Seahorse", "Seal", "Shark", "Skunk", "Snow leopard",
  "Squirrel", "Stingray", "Swan", "Tiger", "Tortoise", "Wolf", "Wombat", "Zebra",
];

const ANDROID_PAGES = new Set([
  "home", "first-cast", "first-cast-demo", "tutorial", "casting", "devices", "spells",
  "spell-detail", "profile", "settings", "restore", "achievements", "duel", "local-duel",
  "wifi-duel", "quick-draw", "challenge", "practice-duel", "hue", "lifx", "tv", "lighting",
]);

export function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, (character) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  })[character]);
}

function actionButton(type, label, fields = {}, className = "arcane-button") {
  const data = Object.entries(fields)
    .map(([key, value]) => ` data-${key.replace(/[A-Z]/g, (match) => `-${match.toLowerCase()}`)}="${escapeHtml(value)}"`)
    .join("");
  return `<button type="button" class="${className}" data-action="${escapeHtml(type)}"${data}>${escapeHtml(label)}</button>`;
}

function pageHeading(eyebrow, title, description = "") {
  return `<div class="arcane-page-heading"><p class="arcane-eyebrow">${escapeHtml(eyebrow)}</p><h1>${escapeHtml(title)}</h1>${description ? `<p class="arcane-description">${escapeHtml(description)}</p>` : ""}</div>`;
}

function card(content, className = "") {
  return `<section class="arcane-card ${className}">${content}</section>`;
}

function heroArt(spell, className = "") {
  const image = spell?.detailImage || spell?.image || "";
  if (!image) return `<div class="spell-art-fallback" aria-hidden="true">✦</div>`;
  return `<img class="spell-art ${className}" src="${escapeHtml(image)}" alt="${escapeHtml(spell.name)} scene artwork" loading="lazy" onerror="this.replaceWith(Object.assign(document.createElement('span'),{className:'spell-art-fallback',textContent:'✦'}))">`;
}

function statusCard(connection) {
  const status = connection?.status || "disconnected";
  const connected = /connected|ready/i.test(status) && !/disconnected|not connected/i.test(status);
  const error = /error|failed|unsupported|reconnect-required/i.test(status);
  return `<div class="arcane-status ${connected ? "is-connected" : error ? "has-error" : ""}">
    <span class="arcane-status-orb" aria-hidden="true"></span>
    <div class="arcane-status-copy"><strong>${escapeHtml(connection?.name || (connected ? "Magic Caster Wand" : "No wand connected"))}</strong><span>${escapeHtml(connection?.message || status)}</span></div>
    ${connection?.battery == null ? "" : `<span class="arcane-battery">${escapeHtml(connection.battery)}%</span>`}
  </div>`;
}

function appHeader(state) {
  const wizard = state.experience?.wizard || {};
  const profileName = wizard.name || "Wizard";
  return `<header class="arcane-masthead">
    <button type="button" class="arcane-brand" data-action="navigate" data-screen="home" aria-label="ReCaster home">
      <span class="arcane-sigil" aria-hidden="true">✦</span><span>RECASTER</span>
    </button>
    <button type="button" class="arcane-profile-link" data-action="navigate" data-screen="profile">
      <span>${escapeHtml(profileName)}</span><small>${escapeHtml(wizard.house || "Wizard")}</small>
    </button>
  </header>`;
}

function bottomNavigation(state) {
  const entries = [
    ["home", "Home", "⌂"],
    ["devices", "Devices", "◇"],
    ["spells", "Spells", "✦"],
    ["duel", "Duel", "⚔"],
  ];
  return `<nav class="arcane-bottom-nav" aria-label="Main navigation">${entries.map(([screen, label, icon]) =>
    `<button type="button" class="arcane-nav-item ${state.screen === screen || (screen === "spells" && state.screen === "spell-detail") || (screen === "duel" && ["local-duel", "wifi-duel", "quick-draw", "challenge", "practice-duel"].includes(state.screen)) ? "is-active" : ""}" data-action="navigate" data-screen="${screen}" aria-current="${state.screen === screen ? "page" : "false"}"><span aria-hidden="true">${icon}</span><small>${label}</small></button>`
  ).join("")}</nav>`;
}

function onboardingScreen(state) {
  const step = Math.max(0, Math.min(3, Number(state.onboardingStep) || 0));
  const wizard = state.experience?.wizard || {};
  const steps = ["Your wizard", "Choose your House", "Meet your wand", "First lesson"];
  let content;
  if (step === 0) {
    content = `<form class="arcane-form" data-submit="save-onboarding-profile">
      <label>Wizard name<input name="name" maxlength="40" value="${escapeHtml(wizard.name)}" placeholder="Your name"></label>
      <button type="submit" class="arcane-button">Continue</button>
      ${actionButton("skip-onboarding", "Explore without a profile", {}, "arcane-text-button")}
    </form>`;
  } else if (step === 1) {
    content = `<div class="house-grid">${HOUSES.map((house) => `<button type="button" class="house-choice ${wizard.house === house ? "is-selected" : ""}" data-action="choose-house" data-house="${house}"><span class="house-crest" aria-hidden="true">${house[0]}</span><strong>${house}</strong></button>`).join("")}</div>
      ${actionButton("onboarding-next", "Continue")}`;
  } else if (step === 2) {
    content = `${statusCard(state.connection)}
      <p class="arcane-description">Pairing is optional. You can study the spellbook before connecting a wand.</p>
      <div class="arcane-action-row">${actionButton("navigate", "Connect your wand", { screen: "devices" }, "arcane-button")}${actionButton("onboarding-next", "Choose later", {}, "arcane-text-button")}</div>`;
  } else {
    const lumos = state.spells?.find((spell) => spell.name === "Lumos");
    content = `${heroArt(lumos, "onboarding-art")}<h2>Lumos</h2><p class="arcane-description">${escapeHtml(lumos?.description || "Illuminate the wand.")}</p>
      <div class="arcane-action-row">${actionButton("complete-onboarding", "Begin the lesson")}${actionButton("complete-onboarding", "Explore the spellbook", { destination: "spells" }, "arcane-text-button")}</div>`;
  }
  return `<main class="arcane-content onboarding-content">
    <section class="onboarding-hero"><div class="arcane-sigil large" aria-hidden="true">✦</div><p class="arcane-eyebrow">WELCOME · STEP ${step + 1} OF 4</p><h1>${escapeHtml(steps[step])}</h1><p class="arcane-description">A personal companion for the Magic Caster Wand.</p></section>
    <div class="onboarding-progress">${steps.map((_, index) => `<span class="${index <= step ? "is-complete" : ""}"></span>`).join("")}</div>
    ${card(content, "onboarding-card")}
    ${step > 0 ? actionButton("onboarding-back", "Back", {}, "arcane-text-button") : ""}
  </main>`;
}

function homeScreen(state) {
  const wizard = state.experience?.wizard || {};
  const progress = state.androidProgress || { level: 1, successes: 0, pointsInLevel: 0, mastered: 0 };
  const spells = state.spells || [];
  const featured = spells.find((spell) => spell.name === (state.lastCast?.name || "Lumos")) || spells[0];
  const last = state.lastCast
    ? card(`<p class="arcane-label">LAST CAST · ${state.lastCast.source === "simulated" ? "SIMULATED" : "WAND"}</p><h2>${escapeHtml(state.lastCast.name)}</h2><p class="arcane-muted">${escapeHtml(state.lastCast.at || "")}</p>`, "home-last-cast")
    : "";
  return `<main class="arcane-content">
    <section class="home-wizard-row">
      <div class="house-crest" aria-hidden="true">${escapeHtml((wizard.house || "G")[0])}</div>
      <div><p class="arcane-eyebrow">${escapeHtml(wizard.house || "Your House")} · LEVEL ${progress.level}</p><h2>${escapeHtml(wizard.name || "Your next chapter")}</h2></div>
      ${actionButton("navigate", "Profile", { screen: "profile" }, "arcane-text-button")}
    </section>
    ${card(`${heroArt(featured, "home-art")}<p class="arcane-label">${state.lastCast ? "RETURN TO YOUR MAGIC" : "YOUR FIRST LESSON"}</p><h1>${escapeHtml(featured?.name || "Lumos")}</h1><p class="arcane-description">${escapeHtml(featured?.description || "Illuminate the wand.")}</p>${actionButton("navigate", state.lastCast ? "Continue studying" : "Begin the lesson", { screen: "first-cast" })}`, "home-featured")}
    <div class="home-progress-strip"><span>${progress.successes} practice points</span><span>${progress.mastered} / ${spells.length} badges</span><span>${progress.pointsInLevel} / 50 to next level</span></div>
    ${statusCard(state.connection)}
    <div class="home-shortcuts">
      ${actionButton("navigate", "Connect your wand", { screen: "devices" }, "arcane-shortcut")}
      ${actionButton("navigate", "Open spellbook", { screen: "spells" }, "arcane-shortcut")}
      ${actionButton("navigate", "Visit the Duelling Club", { screen: "duel" }, "arcane-shortcut")}
      ${actionButton("navigate", "Casting", { screen: "casting" }, "arcane-shortcut")}
    </div>
    ${last}
    <details class="home-more-tools"><summary>More tools</summary><div class="home-tool-list">
      ${actionButton("navigate", "Tutorial", { screen: "tutorial" }, "arcane-text-button")}
      ${actionButton("navigate", "Achievements", { screen: "achievements" }, "arcane-text-button")}
      ${actionButton("navigate", "Manage magic library", { screen: "restore" }, "arcane-text-button")}
      ${actionButton("navigate", "Settings", { screen: "settings" }, "arcane-text-button")}
    </div></details>
  </main>`;
}

function devicesScreen(state) {
  const available = Boolean(state.browser?.available);
  return `<main class="arcane-content">
    ${pageHeading("YOUR HARDWARE", "Devices", "Connect your wand and review its connection status.")}
    ${card(`<p class="arcane-label">PLAYER 1 · WAND</p>${statusCard(state.connection)}
      <div class="arcane-action-row">${state.mode === "demo"
        ? (state.connection?.status === "connected"
          ? actionButton("disconnect", "Disconnect simulated wand", {}, "arcane-button danger")
          : actionButton("connect", "Connect simulated wand", {}, "arcane-button"))
        : /connected|ready/i.test(state.connection?.status || "") && !/disconnected|not connected/i.test(state.connection?.status || "")
          ? actionButton("disconnect", "Disconnect wand", {}, "arcane-button danger")
          : actionButton("connect", available ? "Connect player 1" : "Connect in Wand Browser", {}, "arcane-button")}
        ${actionButton("navigate", "Open casting", { screen: "casting" }, "arcane-text-button")}</div>
      ${available ? "" : `<div class="arcane-notice warning"><strong>Wand Browser is required for live Bluetooth.</strong><p>${escapeHtml(state.browser?.reason || "Open the published HTTPS page directly in Wand Browser.")}</p><a href="https://apps.apple.com/app/wand-browser/id6826445524" target="_blank" rel="noopener noreferrer">Find Wand Browser in the App Store</a></div>`}
      ${state.mode === "demo" ? actionButton("set-mode", "Return to live wand mode", { mode: "wand" }, "arcane-text-button") : actionButton("set-mode", "Try simulated mode", { mode: "demo" }, "arcane-text-button")}
      <p class="arcane-muted">Backgrounding or reloading ends the browser Bluetooth session. Reconnect explicitly when you return.</p>`, "device-card")}
    ${card(`<p class="arcane-label">PLAYER 2 · WAND</p><h2>Second wand</h2><p class="arcane-description">The current browser transport supports one live wand connection. Two-wand assignments and simultaneous motion are not verified in Wand Browser.</p><button class="arcane-button is-disabled" type="button" disabled aria-disabled="true">Unavailable in this browser build</button>`, "unsupported-card")}
    ${card(`<p class="arcane-label">MAGIC CASTER BOX</p><h2>Box connection</h2><p class="arcane-description">Box discovery and effects are not implemented in the web transport. Android box support remains unchanged.</p><button class="arcane-button is-disabled" type="button" disabled aria-disabled="true">Unavailable in this browser build</button>`, "unsupported-card")}
    ${actionButton("navigate", "Connection diagnostics", { screen: "casting" }, "arcane-text-button")}
  </main>`;
}

function spellRows(state) {
  const allSpells = state.spells || [];
  const pathCount = state.androidProgress?.estimatedUnlockedSpellCount || 5;
  const spells = state.spellPath === "progress" ? allSpells.slice(0, pathCount) : allSpells;
  const query = String(state.searchQuery || "").trim().toLowerCase();
  const filtered = spells.filter((spell) => `${spell.name} ${spell.category}`.toLowerCase().includes(query));
  const progress = state.androidProgress?.entries || [];
  const mastered = new Map(progress.map((item) => [item.name, item]));
  if (!filtered.length) return `<section class="arcane-empty"><span aria-hidden="true">✦</span><h2>No spell found</h2><p>Try another name or category.</p></section>`;
  return `<div class="android-spell-list">${filtered.map((spell) => {
    const stats = mastered.get(spell.name) || { successes: 0, mastered: false };
    return `<button type="button" class="android-spell-row" data-action="open-spell" data-name="${escapeHtml(spell.name)}">
      ${heroArt(spell, "spell-row-art")}
      <span class="spell-row-text"><span class="arcane-eyebrow">${escapeHtml(spell.category)} · LEVEL ${escapeHtml(spell.referenceLevel)}</span><strong>${escapeHtml(spell.name)}</strong><small>${stats.successes} successes ${stats.mastered ? "· MASTERED" : ""}</small></span>
      <span class="spell-row-arrow" aria-hidden="true">›</span>
    </button>`;
  }).join("")}</div>`;
}

function spellsScreen(state) {
  const progress = state.androidProgress || { estimatedUnlockedSpellCount: 0, mastered: 0 };
  return `<main class="arcane-content">
    ${pageHeading("YOUR SPELLBOOK", "Spells", "Every wand-native spell is listed. No template import is required for firmware-recognized casts.")}
    ${card(`<div class="spellbook-summary"><div><p class="arcane-label">PRACTICE BADGES</p><strong>${progress.mastered} / ${state.spells?.length || 0}</strong></div><div><p class="arcane-label">ESTIMATED PATH</p><strong>${progress.estimatedUnlockedSpellCount} spells</strong></div></div>
      <p class="arcane-muted">The estimated path is a ReCaster practice estimate. The full spellbook is always available.</p>`, "spellbook-progress")}
    <div class="spell-filter-row">
      ${actionButton("set-spell-path", "Full spellbook", { path: "full" }, state.spellPath === "progress" ? "arcane-filter" : "arcane-filter is-selected")}
      ${actionButton("set-spell-path", "Progress path", { path: "progress" }, state.spellPath === "progress" ? "arcane-filter is-selected" : "arcane-filter")}
    </div>
    <label class="arcane-search"><span class="visually-hidden">Search spells</span><span aria-hidden="true">⌕</span><input class="spell-search" type="search" placeholder="Search the spellbook" value="${escapeHtml(state.searchQuery || "")}"></label>
    <div class="spell-count-row"><span class="arcane-label">${state.spells?.length || 0} MOVEMENT GUIDES</span><span>53 licensed · 8 suggestions</span></div>
    <div class="spell-list-region">${spellRows(state)}</div>
  </main>`;
}

function guideContent(spell) {
  const guide = spell?.guide;
  if (!guide || guide.kind === "missing") return `<section class="arcane-guide"><p>No movement guide is available.</p></section>`;
  const suggestion = guide.kind === "suggested";
  const image = suggestion
    ? `<svg class="suggested-guide" viewBox="0 0 100 100" role="img" aria-label="ReCaster visual suggestion"><polyline points="${(guide.points || []).map(([x, y]) => `${50 + x * 27},${50 + y * 27}`).join(" ")}" fill="none" stroke="#e9c77b" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>`
    : `<img src="${escapeHtml(guide.image)}" alt="Movement guide for ${escapeHtml(spell.name)}" loading="lazy">`;
  return `<section class="arcane-guide">
    <div class="arcane-guide-labels"><span>${suggestion ? "UNVERIFIED RECASTER SUGGESTION" : "LICENSED MOVEMENT GUIDE"}</span><span>LEVEL ${escapeHtml(spell.referenceLevel)}</span></div>
    <div class="arcane-guide-art">${image}</div>
    <p>${escapeHtml(guide.instruction)}</p>
    <small>${suggestion ? "Visual practice suggestion only. Not a verified wand gesture or recognition template." : "MIT-licensed visual reference. Wand-native spell recognition works without importing a motion template."}</small>
  </section>`;
}

function spellDetailScreen(state) {
  const spell = state.selectedSpell;
  if (!spell) return `<main class="arcane-content">${actionButton("navigate", "Back to spellbook", { screen: "spells" }, "arcane-text-button")}<section class="arcane-empty"><h2>Spell not found</h2></section></main>`;
  const stats = state.androidProgress?.entries?.find((item) => item.name === spell.name) || { attempts: 0, successes: 0, mastery: 0 };
  const effectDescription = spell.effects?.length
    ? `<p class="arcane-muted">${spell.effects.filter((effect) => effect.type === "light").length} wand light steps · source pattern included</p>`
    : `<p class="arcane-muted">This spell’s original hardware effect has not been reconstructed.</p>`;
  return `<main class="arcane-content detail-content">
    ${actionButton("back", "← Spellbook", {}, "arcane-text-button")}
    <div class="spell-detail-art">${heroArt(spell, "spell-detail-image")}</div>
    ${pageHeading(`${spell.category.toUpperCase()} · REFERENCE LEVEL ${spell.referenceLevel}`, spell.name, spell.description)}
    ${guideContent(spell)}
    <p class="arcane-muted">This drawing is a visual reference only. Live wand-motion practice scoring is not available in the browser build.</p>
    ${card(`<div class="practice-summary"><div><p class="arcane-label">PHYSICAL PRACTICE</p><strong>${stats.successes} / 10</strong></div><div><p class="arcane-label">ATTEMPTS</p><strong>${stats.attempts}</strong></div></div>
      <div class="mastery-meter"><span style="width:${Math.min(100, stats.successes * 10)}%"></span></div><p class="arcane-muted">${stats.mastery ? `${stats.mastery} / 4 practice marks` : "Build mastery with successful practice."}</p>`, "mastery-card")}
    ${state.practiceFeedback ? `<div class="arcane-notice warning">${escapeHtml(state.practiceFeedback)}</div>` : ""}
    ${card(`<p class="arcane-label">WAND EFFECT</p>${effectDescription}<p class="arcane-muted">Hardware effect playback is not enabled in the web transport yet.</p>`, "effect-card")}
    <div class="arcane-action-row">${actionButton("start-practice", "Practice this spell", { name: spell.name })}${actionButton("navigate", "Go to casting", { screen: "casting" }, "arcane-button secondary")}</div>
  </main>`;
}

function castingScreen(state) {
  const last = state.lastCast;
  return `<main class="arcane-content">
    ${pageHeading("LIVE CASTING", "Casting", "Wand-native spell notifications appear here when the browser is connected.")}
    ${statusCard(state.connection)}
    ${card(`<div class="casting-visual"><div class="casting-orbit" aria-hidden="true">✦</div><p class="arcane-label">${last ? (last.source === "simulated" ? "SIMULATED CAST" : "LAST RECOGNIZED SPELL") : "READY WHEN YOU ARE"}</p><h2>${escapeHtml(last?.name || "Awaiting a cast")}</h2><p class="arcane-description">${last ? `Recorded ${escapeHtml(last.at || "just now")}` : "Perform a wand-native spell to see it here."}</p></div>`, "casting-card")}
    ${state.mode === "demo" ? `<div class="arcane-notice warning"><strong>SIMULATED</strong> · Demo data does not come from your wand.</div>${state.connection?.status === "connected" ? actionButton("demo-cast", "Simulate Lumos", { name: "Lumos" }) : actionButton("connect", "Connect simulated wand")}` : ""}
    ${!state.browser?.available ? `<div class="arcane-notice warning">Open this HTTPS page directly in Wand Browser to connect a wand.</div>` : ""}
    ${card(`<p class="arcane-label">LIVE MOTION</p><h2>Not enabled in this browser</h2><p class="arcane-description">Android requires an ATT MTU of at least 235 bytes for motion streaming. Wand Browser does not expose the negotiated MTU, so this page will not send motion-start commands until verified on an iPhone and wand.</p>${actionButton("navigate", "Open device setup", { screen: "devices" }, "arcane-button secondary")}`, "unsupported-card")}
    ${actionButton("navigate", "Open spellbook", { screen: "spells" }, "arcane-text-button")}
  </main>`;
}

function firstCastScreen(state) {
  const spell = state.spells?.find((item) => item.name === "Lumos");
  return `<main class="arcane-content">
    ${pageHeading("OLLIVANDERS · FIRST CAST", "Your first Lumos", "Follow the visual reference, then cast with your connected wand.")}
    ${heroArt(spell, "first-cast-art")}
    ${guideContent(spell)}
    ${statusCard(state.connection)}
    <div class="arcane-action-row">${state.connection?.status === "connected" ? actionButton("navigate", "Open casting", { screen: "casting" }) : actionButton("navigate", "Connect your wand", { screen: "devices" })}${actionButton("navigate", "Rehearse the lesson", { screen: "first-cast-demo" }, "arcane-button secondary")}</div>
  </main>`;
}

function firstCastDemoScreen(state) {
  const spell = state.spells?.find((item) => item.name === "Lumos");
  return `<main class="arcane-content">
    ${actionButton("navigate", "← First cast", { screen: "first-cast" }, "arcane-text-button")}
    ${pageHeading("REHEARSAL", "Practice the motion", "This rehearsal is visual only and does not capture wand motion.")}
    ${heroArt(spell, "first-cast-art")}
    ${guideContent(spell)}
    <div class="arcane-notice warning"><strong>SIMULATED</strong> · No wand motion was read or scored.</div>
    ${actionButton("complete-onboarding", "Finish the lesson", { destination: "home" })}
  </main>`;
}

function tutorialScreen(state) {
  const step = Math.max(0, Math.min(4, Number(state.tutorialStep) || 0));
  const copy = [
    ["Your wand, your choice", "Keep your own wizard profile and casting record on this device."],
    ["Connect a wand", "Android discovers wand and box devices. The web version currently connects one MCW wand through Wand Browser."],
    ["Study a spell", "Browse the complete native spell inventory and its bundled movement references."],
    ["Cast and review", "Firmware-recognized casts need no template import. Physical progress is kept separate from demo activity."],
    ["Keep exploring", "Use the full spellbook at any level; progress estimates do not lock spells."],
  ][step];
  return `<main class="arcane-content">
    ${pageHeading("TUTORIAL · STEP " + (step + 1) + " OF 5", copy[0], copy[1])}
    ${card(`<div class="tutorial-sigil" aria-hidden="true">✦</div><div class="tutorial-step-dots">${Array.from({ length: 5 }, (_, i) => `<span class="${i <= step ? "active" : ""}"></span>`).join("")}</div>
      <div class="arcane-action-row">${step > 0 ? actionButton("tutorial-back", "Back", {}, "arcane-button secondary") : ""}${actionButton(step === 4 ? "finish-tutorial" : "tutorial-next", step === 4 ? "Finish tutorial" : "Continue")}</div>`, "tutorial-card")}
  </main>`;
}

function profileScreen(state) {
  const wizard = state.experience?.wizard || {};
  const selectedImage = wizard.patronus && wizard.patronus !== "Random"
    ? `https://raw.githubusercontent.com/Lamont-Labs/ReCaster/b6815dfdacc9e69a4e1dd1cf4fe5b0af02971cdc/app/src/main/assets/patronus/${wizard.patronus.toLowerCase().replace(/[^a-z0-9]+/g, "_")}.webp`
    : "";
  return `<main class="arcane-content">
    ${pageHeading("YOUR WIZARD", "Profile", "Your profile stays on this device. It does not sync with Android.")}
    ${card(`<form class="arcane-form" data-submit="save-profile">
      <label>Wizard name<input name="name" maxlength="40" value="${escapeHtml(wizard.name)}"></label>
      <label>Hogwarts House<select name="house">${HOUSES.map((house) => `<option value="${house}" ${wizard.house === house ? "selected" : ""}>${house}</option>`).join("")}</select></label>
      <label>Wand nickname<input name="wandName" maxlength="60" value="${escapeHtml(wizard.wandName)}"></label>
      <label>Wand design<select name="wandDesign">${["Classic", "Dark wood", "Light wood", "Gold", "Silver"].map((design) => `<option ${wizard.wandDesign === design ? "selected" : ""}>${design}</option>`).join("")}</select></label>
      <label>Patronus form<select name="patronus">${["Random", ...PATRONUS_FORMS].map((form) => `<option ${wizard.patronus === form ? "selected" : ""}>${escapeHtml(form)}</option>`).join("")}</select></label>
      ${selectedImage ? `<img class="patronus-preview" src="${selectedImage}" alt="${escapeHtml(wizard.patronus)} spirit form" loading="lazy">` : ""}
      <div class="arcane-action-row"><button type="submit" class="arcane-button">Save profile</button>${actionButton("reset-profile", "Reset profile", {}, "arcane-text-button danger-text")}</div>
      ${state.notice ? `<p class="arcane-notice">${escapeHtml(state.notice)}</p>` : ""}
    </form>`, "profile-card")}
    ${actionButton("navigate", "Manage magic library", { screen: "restore" }, "arcane-button secondary")}
  </main>`;
}

function progressScreen(state) {
  const progress = state.androidProgress || { entries: [], level: 1, successes: 0, mastered: 0, estimatedUnlockedSpellCount: 0, pointsInLevel: 0 };
  const records = state.experience?.records?.physical || {};
  const trained = progress.entries.filter((entry) => entry.attempts || entry.successes);
  return `<main class="arcane-content">
    ${pageHeading("YOUR RECORDS", "Achievements", "Practice progress is local to this browser and separate from simulated records.")}
    ${card(`<div class="achievement-stat-grid"><div><strong>LEVEL ${progress.level}</strong><small>Practice estimate</small></div><div><strong>${progress.successes}</strong><small>Successful casts</small></div><div><strong>${progress.mastered}</strong><small>Mastered spells</small></div><div><strong>${records.challenges || 0}</strong><small>Challenges</small></div></div>
      <div class="mastery-meter"><span style="width:${progress.pointsInLevel * 2}%"></span></div><p class="arcane-muted">${progress.pointsInLevel} / 50 practice successes toward the next estimated level.</p>`, "achievement-card")}
    ${card(`<p class="arcane-label">PRACTICE HISTORY</p>${trained.length ? `<div class="achievement-list">${trained.map((item) => `<div class="achievement-row"><span>${escapeHtml(item.name)}</span><small>${item.successes} / 10 successes · ${item.attempts} attempts</small></div>`).join("")}</div>` : `<p class="arcane-description">No physical practice has been recorded yet.</p>`}`, "achievement-card")}
    ${actionButton("navigate", "Explore my spellbook", { screen: "spells" })}
  </main>`;
}

function settingsScreen(state) {
  const settings = state.experience?.settings || {};
  return `<main class="arcane-content">
    ${pageHeading("PREFERENCES", "Settings", "Browser settings are stored on this device.")}
    ${card(`<div class="settings-row"><div><strong>Automatic payoff videos</strong><small>Play a built-in scene after a matching spell.</small></div><input type="checkbox" name="autoVideo" data-change-action="update-setting" ${settings.autoVideo ? "checked" : ""} aria-label="Automatic payoff videos"></div>
      <div class="settings-row"><div><strong>Wand and room effects</strong><small>Live effect playback is not enabled in the browser build.</small></div><input type="checkbox" disabled aria-label="Wand and room effects unavailable"></div>
      <label>Wand profile color<input type="color" name="wandColor" data-change-action="update-setting" value="${escapeHtml(settings.wandColor || "#d4af37")}"></label>
      <div class="arcane-action-row">${actionButton("navigate", "Hue setup", { screen: "hue" }, "arcane-button secondary")}${actionButton("navigate", "LIFX", { screen: "lifx" }, "arcane-button secondary")}</div>
      <div class="arcane-action-row">${actionButton("navigate", "TV companion", { screen: "tv" }, "arcane-button secondary")}${actionButton("navigate", "Room lighting", { screen: "lighting" }, "arcane-button secondary")}</div>
      <p class="arcane-muted">Hue, LIFX, TV, and Home Assistant transport support is not implemented in this web build.</p>`, "settings-card")}
    ${actionButton("reset-preferences", "Reset preferences", {}, "arcane-text-button danger-text")}
  </main>`;
}

function restoreScreen(state) {
  return `<main class="arcane-content">
    ${pageHeading("LOCAL LIBRARY", "Manage magic library", "The wand’s firmware-recognized spells work without importing templates.")}
    ${card(`<h2>Movement guides</h2><p class="arcane-description">All 61 spell entries have a movement reference. Licensed diagrams and ReCaster suggestions are bundled with the app.</p><p class="arcane-label">53 LICENSED DIAGRAMS · 8 UNVERIFIED SUGGESTIONS</p>`, "restore-card")}
    ${card(`<h2>Optional local files</h2><p class="arcane-description">Android can restore gesture templates, effect libraries, audio, and video from files on the phone. That import workflow has not been ported to the browser.</p><p class="arcane-notice warning">No import is required for normal wand-native casting.</p>`, "restore-card")}
    ${actionButton("navigate", "Return home", { screen: "home" }, "arcane-button secondary")}
  </main>`;
}

function duelHubScreen() {
  const options = [
    ["local-duel", "Local duel", "Two-wand match on one device; requires two live connections."],
    ["wifi-duel", "Wi-Fi duel", "Android phones use a same-network host/join session."],
    ["quick-draw", "Quick Draw", "React first with the requested wand-native spell."],
    ["challenge", "Timed challenge", "Cast the requested spells before time runs out."],
    ["practice-duel", "Practice duel", "ReCaster single-player duel mode."],
    ["achievements", "Your records", "Review challenges, scores, and casting history."],
  ];
  return `<main class="arcane-content">
    ${pageHeading("DUELLING CLUB", "Choose your challenge", "Use wand-native casts where supported. Demo rounds remain clearly simulated.")}
    <div class="duel-options">${options.map(([screen, title, description]) => `<button type="button" class="duel-option" data-action="navigate" data-screen="${screen}"><span class="duel-emblem" aria-hidden="true">⚔</span><span><strong>${title}</strong><small>${description}</small></span><span aria-hidden="true">›</span></button>`).join("")}</div>
  </main>`;
}

function localDuelScreen(state) {
  return `<main class="arcane-content">
    ${pageHeading("TWO WANDS · SAME DEVICE", "Local duel", "The Android app supports two connected wands and firmware-learned shared spell targets.")}
    ${card(`<p class="arcane-label">CURRENT WEB LIMIT</p><h2>Two-wand BLE is not verified</h2><p class="arcane-description">The browser build connects one MCW wand only. A physical two-wand round is unavailable until simultaneous connections are verified on iPhone.</p>${state.mode === "demo" ? `<div class="arcane-notice warning"><strong>SIMULATED</strong> · Demo rounds do not use wand hardware.</div>${actionButton("start-demo-duel", "Simulated round")}` : actionButton("set-mode", "Try simulated round", { mode: "demo" }, "arcane-button secondary")}</section>`, "unsupported-card")}
    ${actionButton("navigate", "Back to the Duelling Club", { screen: "duel" }, "arcane-text-button")}
  </main>`;
}

function gameScreen(state, kind) {
  const titles = {
    "wifi-duel": ["TWO PHONES / SAME WI-FI", "Wi-Fi duel", "The Android host/join transport has not been ported to the browser."],
    "quick-draw": ["REACTION PRACTICE", "Quick Draw", "Android can use the wand’s physical recognition stream. Browser hardware scoring is not verified."],
    challenge: ["TIMED CASTING", "Spell challenge", "Challenge scores are saved locally on Android."],
    "practice-duel": ["SINGLE-PLAYER", "Practice duel", "Choose a spell to cast against a simulated rival."],
  }[kind];
  return `<main class="arcane-content">
    ${pageHeading(titles[0], titles[1], titles[2])}
    ${card(`<div class="casting-visual"><div class="casting-orbit" aria-hidden="true">✦</div><p class="arcane-label">${state.mode === "demo" ? "SIMULATED MATCH" : "HARDWARE MATCH UNVERIFIED"}</p><h2>${escapeHtml(state.gameState?.target || "Lumos")}</h2><p class="arcane-description">${escapeHtml(state.gameState?.message || "A live iPhone wand match has not been tested.")}</p></div>
      ${state.mode === "demo" ? `<div class="arcane-action-row">${actionButton("game-cast", "Cast target", { kind, name: state.gameState?.target || "Lumos" })}${actionButton("game-miss", "Miss cast", { kind }, "arcane-button secondary")}</div><p class="arcane-notice warning"><strong>SIMULATED</strong> · This score is stored in demo records only.</p>` : actionButton("set-mode", "Start simulated mode", { mode: "demo" }, "arcane-button secondary")}`, "game-card")}
    ${actionButton("navigate", "Back to the Duelling Club", { screen: "duel" }, "arcane-text-button")}
  </main>`;
}

function unsupportedScreen(state) {
  const details = {
    hue: ["Hue", "Android connects to a Hue Bridge on the home network. Browser network access and bridge authorization are not implemented."],
    lifx: ["LIFX", "Android discovers local bulbs over LAN. iPhone browser pages cannot open the same raw UDP discovery socket."],
    tv: ["TV companion", "Android hosts a temporary local receiver session. The static web app has no matching local receiver transport."],
    lighting: ["Room lighting", "Home Assistant HTTPS controls are not ported to the browser. Credentials will not be stored in browser local storage."],
  }[state.screen] || ["Unavailable", "This Android feature has not been ported to the browser."];
  return `<main class="arcane-content">
    ${pageHeading("ANDROID FEATURE", details[0], details[1])}
    ${card(`<div class="arcane-notice warning">Not available in this iPhone browser build. The Android app is unchanged.</div>${actionButton("navigate", "Back to settings", { screen: "settings" }, "arcane-button secondary")}`, "unsupported-card")}
  </main>`;
}

function screenContent(state) {
  if (state.screen === "onboarding") return onboardingScreen(state);
  if (!ANDROID_PAGES.has(state.screen)) state.screen = "home";
  switch (state.screen) {
    case "home": return homeScreen(state);
    case "devices": return devicesScreen(state);
    case "spells": return spellsScreen(state);
    case "spell-detail": return spellDetailScreen(state);
    case "casting": return castingScreen(state);
    case "first-cast": return firstCastScreen(state);
    case "first-cast-demo": return firstCastDemoScreen(state);
    case "tutorial": return tutorialScreen(state);
    case "profile": return profileScreen(state);
    case "settings": return settingsScreen(state);
    case "restore": return restoreScreen(state);
    case "achievements": return progressScreen(state);
    case "duel": return duelHubScreen();
    case "local-duel": return localDuelScreen(state);
    case "wifi-duel":
    case "quick-draw":
    case "challenge":
    case "practice-duel": return gameScreen(state, state.screen);
    case "hue":
    case "lifx":
    case "tv":
    case "lighting": return unsupportedScreen(state);
    default: return homeScreen(state);
  }
}

export function renderApp(rootElement, state, dispatchAction) {
  const content = state.screen === "onboarding"
    ? onboardingScreen(state)
    : `${appHeader(state)}${state.notice ? `<div class="arcane-global-notice" role="status">${escapeHtml(state.notice)}</div>` : ""}${screenContent(state)}${bottomNavigation(state)}`;
  rootElement.innerHTML = `<div class="android-app-shell">${content}</div><div class="screen-reader-status" aria-live="polite">${escapeHtml(state.notice || state.connection?.message || "")}</div>`;

  rootElement.onclick = (event) => {
    const button = event.target.closest("button[data-action]");
    if (!button || !rootElement.contains(button)) return;
    const { action, ...dataset } = button.dataset;
    const fields = {};
    for (const [key, value] of Object.entries(dataset)) {
      if (key === "action") continue;
      fields[key.replace(/-([a-z])/g, (_, letter) => letter.toUpperCase())] = value;
    }
    void dispatchAction({ type: action, ...fields });
  };

  rootElement.onsubmit = (event) => {
    const form = event.target.closest("form[data-submit]");
    if (!form || !rootElement.contains(form)) return;
    event.preventDefault();
    void dispatchAction({ type: form.dataset.submit, values: Object.fromEntries(new FormData(form)) });
  };

  rootElement.onchange = (event) => {
    const input = event.target.closest("[data-change-action]");
    if (!input || !rootElement.contains(input)) return;
    const value = input.type === "checkbox" ? input.checked : input.value;
    void dispatchAction({ type: input.dataset.changeAction, key: input.name || input.dataset.key, value });
  };

  rootElement.oninput = (event) => {
    const input = event.target.closest(".spell-search");
    if (!input || !rootElement.contains(input)) return;
    state.searchQuery = input.value;
    const region = rootElement.querySelector(".spell-list-region");
    if (region) region.innerHTML = spellRows(state);
    const count = rootElement.querySelector(".spell-count-row");
    if (count) count.querySelector("span").textContent = `${rootElement.querySelectorAll(".android-spell-row").length} MOVEMENT GUIDES`;
  };
}
