const escapeHtml = (value) => String(value ?? "").replace(/[&<>"']/g, (character) => ({
  "&": "&amp;",
  "<": "&lt;",
  ">": "&gt;",
  '"': "&quot;",
  "'": "&#39;",
}[character]));

let spellFilter = "";

function actionButton(type, label, fields = {}, className = "button") {
  const attrs = Object.entries(fields)
    .map(([key, value]) => `data-${escapeHtml(key.replace(/[A-Z]/g, (letter) => `-${letter.toLowerCase()}`))}="${escapeHtml(value)}"`)
    .join(" ");
  return `<button type="button" class="${className}" data-action="${escapeHtml(type)}" ${attrs}>${label}</button>`;
}

function buttonText(type, label, fields = {}, className = "button") {
  return actionButton(type, escapeHtml(label), fields, className);
}

function navButton(screen, label, symbol, activeScreen) {
  const current = activeScreen === screen || (screen === "spells" && ["spell-detail", "practice"].includes(activeScreen));
  return `<button class="nav-item" type="button" data-action="navigate" data-screen="${screen}" aria-current="${current ? "page" : "false"}"><span class="nav-symbol" aria-hidden="true">${symbol}</span><span>${label}</span></button>`;
}

function statusCard(connection) {
  const status = String(connection?.status ?? "unknown");
  const connected = /connected|ready/i.test(status) && !/disconnected|not connected/i.test(status);
  const error = /error|failed|unavailable|unsupported/i.test(status);
  const battery = connection?.battery;
  const batteryText = Number.isFinite(battery) ? `${Math.max(0, Math.min(100, battery))}%` : "";
  const name = connection?.name ? ` · ${escapeHtml(connection.name)}` : "";
  return `<section class="status-card" aria-label="Wand connection status">
    <span class="status-orb ${connected ? "connected" : error ? "error" : ""}" aria-hidden="true"></span>
    <div><p class="status-title">${escapeHtml(connection?.status || "Not connected")}</p><p class="status-copy">${escapeHtml(connection?.message || "Your wand is ready when you are.")}${name}</p></div>
    ${batteryText ? `<span class="status-tail" aria-label="Battery ${batteryText}">${batteryText}</span>` : ""}
  </section>`;
}

function modePill(mode) {
  return mode === "demo"
    ? `<span class="mode-pill demo" aria-label="Simulated demo mode active">SIMULATED</span>`
    : `<span class="mode-pill">WAND MODE</span>`;
}

function notice(state) {
  if (!state?.notice) return "";
  const error = /could not|failed|error|unavailable/i.test(state.notice);
  return `<div class="notice ${error ? "error" : ""}" role="status">${escapeHtml(state.notice)}</div>`;
}

function topbar(state) {
  return `<header class="topbar">
    <div class="brand" aria-label="ReCaster"><span class="brand-mark" aria-hidden="true">R</span><span class="brand-name">ReCaster</span></div>
    ${modePill(state.mode)}
  </header>`;
}

function homeScreen(state) {
  const cast = state.lastCast;
  const lastCast = cast
    ? `<section class="card"><p class="section-label">Last cast · ${cast.source === "simulated" ? "SIMULATED" : "wand"}</p><h3>${escapeHtml(cast.name)}</h3><p class="subtle">${escapeHtml(cast.at || "")}</p></section>`
    : `<section class="card"><p class="section-label">Your first chapter</p><h3>No casts recorded yet</h3><p class="subtle">Your personal spell history stays on this device.</p></section>`;
  const switchMode = `<div class="mode-switch" role="group" aria-label="Choose wand or demo mode">
    <button type="button" data-action="set-mode" data-mode="wand" aria-pressed="${state.mode !== "demo"}">My wand</button>
    <button type="button" data-action="set-mode" data-mode="demo" aria-pressed="${state.mode === "demo"}">Demo</button>
  </div>`;
  const intro = state.mode === "demo"
    ? `<p>Explore movement references and try simulated casts. Demo activity never touches your wand history.</p>`
    : `<p>Your personal companion for the Magic Caster Wand you already own. No account, no server — just your wand and your spellbook.</p>`;
  return `<main class="main-content">
    <section class="hero-panel">
      <p class="eyebrow">A little magic, close at hand</p>
      <h1 class="hero-title">Welcome back<br>to your spellbook.</h1>
      ${intro}
      ${switchMode}
    </section>
    ${state.mode === "wand" ? statusCard(state.connection) : `<section class="card"><div class="notice warning" role="status"><strong>SIMULATED</strong> · Demo casts and counts are separate from your wand.</div>${statusCard(state.connection)}<div class="button-row">${/connected|ready/i.test(state.connection?.status || "") ? buttonText("disconnect", "Disconnect simulated wand", {}, "button danger") : buttonText("connect", "Connect simulated wand", {}, "button secondary")}</div></section>`}
    ${notice(state)}
    <div class="grid-two">
      <button type="button" class="quick-card" data-action="navigate" data-screen="wand"><span class="quick-title">Wand setup</span><span class="quick-meta">Connection &amp; status</span><span class="quick-arrow" aria-hidden="true">→</span></button>
      <button type="button" class="quick-card" data-action="navigate" data-screen="spells"><span class="quick-title">Spellbook</span><span class="quick-meta">${Array.isArray(state.spells) ? state.spells.length : 0} movement references</span><span class="quick-arrow" aria-hidden="true">→</span></button>
    </div>
    <div class="spacer-12"></div>
    ${lastCast}
  </main>`;
}

function wandScreen(state) {
  const browser = state.browser || {};
  const canConnect = Boolean(browser.available);
  const status = escapeHtml(state.connection?.status || "Not connected");
  const connectionCopy = escapeHtml(state.connection?.message || "Connect only when you are ready to use your wand.");
  const isConnected = /connected|ready/i.test(state.connection?.status || "") && !/disconnected|not connected/i.test(state.connection?.status || "");
  let browserMessage = "";
  if (!canConnect && state.mode !== "demo") {
    browserMessage = `<section class="notice warning" role="note">
      <strong>Wand Browser is required for a live connection.</strong><br>
      ${escapeHtml(browser.reason || "This browser cannot use the wand's Bluetooth connection.")}
      <p style="margin:9px 0 0">Open the HTTPS ReCaster link directly in Wand Browser as a top-level page. You can still explore in Demo mode.</p>
    </section>`;
  }
  return `<main class="main-content">
    <div class="page-heading"><p class="eyebrow">Your hardware</p><h1>Wand setup</h1><p class="lede">Pair this browser session with your existing Magic Caster Wand. ReCaster never reconnects in the background.</p></div>
    ${notice(state)}
    ${browserMessage}
    <section class="card">
      <p class="section-label">Current connection</p>
      ${statusCard(state.connection)}
      <p class="subtle">${connectionCopy}</p>
      <div class="button-row">
        ${isConnected
          ? buttonText("disconnect", state.mode === "demo" ? "Disconnect simulated wand" : "Disconnect", {}, "button danger")
          : buttonText("connect", state.mode === "demo" ? "Connect simulated wand" : "Connect to wand", {}, "button")}
        ${state.mode === "demo" ? buttonText("demo-reconnect", "Reconnect demo", {}, "button secondary") : ""}
      </div>
    </section>
    <div class="spacer-12"></div>
    <section class="card">
      <p class="section-label">A note about sessions</p>
      <h3>Reconnect by choice.</h3>
      <p class="lede">Backgrounding this page or reloading ends the hardware session. Return here and tap Connect to start a fresh session.</p>
    </section>
    ${state.mode === "demo" ? `<div class="notice warning" role="status"><strong>SIMULATED</strong> · These controls do not connect to or write to a wand.</div>` : ""}
    <div class="spacer-12"></div>
    ${buttonText("set-mode", "Explore demo instead", { mode: "demo" }, "button tertiary")}
    ${!canConnect && state.mode !== "demo" ? `<p class="subtle" style="margin-top:12px"><a href="https://apps.apple.com/app/wand-browser/id6826445524" target="_blank" rel="noopener noreferrer">Find Wand Browser in the App Store</a></p>` : ""}
  </main>`;
}

function spellRows(spells) {
  const normalizedFilter = spellFilter.trim().toLowerCase();
  const filtered = spells.filter((spell) => `${spell.name} ${spell.category}`.toLowerCase().includes(normalizedFilter));
  if (!spells.length) {
    return `<div class="card progress-empty"><div class="progress-empty-mark" aria-hidden="true">—</div><h3>Your spellbook is quiet</h3><p class="subtle">Movement references will appear here when available.</p></div>`;
  }
  if (!filtered.length) {
    return `<div class="card progress-empty"><div class="progress-empty-mark" aria-hidden="true">?</div><h3>No spell found</h3><p class="subtle">Try another name or category.</p></div>`;
  }
  return `<div class="spell-list">${filtered.map((spell) =>
    `<button type="button" class="spell-row" data-action="open-spell" data-name="${escapeHtml(spell.name)}">
      <span class="spell-row-main"><span class="spell-name">${escapeHtml(spell.name)}</span><span class="spell-meta">${escapeHtml(spell.category || "Spell")} · Reference level ${escapeHtml(spell.referenceLevel ?? "—")}</span></span>
      <span class="spell-arrow" aria-hidden="true">›</span>
    </button>`).join("")}</div>`;
}

function spellsScreen(state) {
  const spells = Array.isArray(state.spells) ? state.spells : [];
  const visibleCount = spells.filter((spell) => `${spell.name} ${spell.category}`.toLowerCase().includes(spellFilter.trim().toLowerCase())).length;
  return `<main class="main-content">
    <div class="page-heading"><p class="eyebrow">Your movement library</p><h1>Spellbook</h1><p class="lede">Find a spell, then open its single movement reference. References are visual guides, not a promise of recognition.</p></div>
    ${notice(state)}
    <div class="list-tools">
      <label class="search-wrap"><span class="sr-only">Search spells</span><span class="search-icon" aria-hidden="true">⌕</span><input class="search-input" type="search" placeholder="Search your spellbook" value="${escapeHtml(spellFilter)}" autocomplete="off"></label>
      <span class="spell-count" aria-live="polite">${visibleCount} of ${spells.length}</span>
    </div>
    ${spellRows(spells)}
  </main>`;
}

function suggestionGraphic(points) {
  if (!Array.isArray(points) || points.length < 2) return "";
  const coordinates = points
    .filter((point) => Array.isArray(point) && point.length >= 2 && Number.isFinite(Number(point[0])) && Number.isFinite(Number(point[1])))
    .map(([x, y]) => `${(50 + Number(x) * 27).toFixed(2)},${(50 + Number(y) * 27).toFixed(2)}`);
  if (coordinates.length < 2) return "";
  const path = coordinates.map((point, index) => `${index ? "L" : "M"} ${point}`).join(" ");
  const [firstX, firstY] = coordinates[0].split(",");
  return `<svg class="suggestion-svg" viewBox="0 0 100 100" role="img" aria-label="ReCaster visual suggestion path">
    <path d="${path}" fill="none" stroke="#e9c77b" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" vector-effect="non-scaling-stroke"/>
    <circle cx="${firstX}" cy="${firstY}" r="2.7" fill="#e9c77b"/>
  </svg>`;
}

function guideContent(guide) {
  if (!guide || guide.kind === "missing") {
    return `<section class="guide-panel"><div class="guide-frame"><p class="subtle">No movement guide is available for this spell.</p></div></section>`;
  }
  const licensed = guide.kind === "licensed";
  const image = licensed && guide.image
    ? `<img src="${escapeHtml(guide.image)}" alt="Licensed movement diagram for this spell" loading="lazy">`
    : suggestionGraphic(guide.points);
  const origin = licensed
    ? `<span class="tag">Licensed diagram</span>`
    : `<span class="tag gold">ReCaster suggestion · not verified</span>`;
  return `<section class="guide-panel">
    <div class="button-row" style="justify-content:space-between; margin:0 2px 12px">${origin}<span class="tag">Level ${escapeHtml(guide.referenceLevel ?? "")}</span></div>
    <div class="guide-frame">${image || `<p class="subtle">Movement path unavailable.</p>`}</div>
    <p class="guide-instruction">${escapeHtml(guide.instruction || "")}</p>
    ${guide.attribution ? `<p class="guide-credit">${escapeHtml(guide.attribution)}</p>` : ""}
    ${!licensed ? `<p class="guide-credit">This is a ReCaster visual suggestion, not an original, official, or verified wand gesture.</p>` : ""}
  </section>`;
}

function spellDetailScreen(state) {
  const spell = state.selectedSpell;
  if (!spell) {
    return `<main class="main-content"><div class="detail-top">${buttonText("back", "← Spellbook", {}, "back-button")}</div><section class="card progress-empty"><h2>Spell unavailable</h2><p class="subtle">That reference could not be opened. Return to the spellbook and choose another.</p>${buttonText("navigate", "Back to spellbook", { screen: "spells" }, "button secondary")}</section></main>`;
  }
  return `<main class="main-content">
    <div class="detail-top">${buttonText("back", "← Spellbook", {}, "back-button")}</div>
    <p class="eyebrow">${escapeHtml(spell.category || "Spell")} · Reference level ${escapeHtml(spell.referenceLevel ?? "—")}</p>
    <h1 class="spell-title">${escapeHtml(spell.name)}</h1>
    <p class="lede">One movement reference, for this spell.</p>
    ${notice(state)}
    ${guideContent({ ...spell.guide, referenceLevel: spell.referenceLevel })}
    <div class="button-row">
      ${state.mode === "demo" && /connected|ready/i.test(state.connection?.status || "") ? buttonText("demo-cast", "Try simulated cast", { name: spell.name }, "button") : ""}
      ${buttonText("navigate", "Open gesture practice", { screen: "practice" }, state.mode === "demo" ? "button secondary" : "button tertiary")}
    </div>
    ${state.mode === "demo" ? `<p class="subtle" style="margin-top:12px"><strong>SIMULATED</strong> · This cast only affects demo progress.</p>` : ""}
  </main>`;
}

function practiceScreen(state) {
  const selected = state.selectedSpell?.name || state.spells?.[0]?.name || "";
  const selectedSpell = state.selectedSpell || state.spells?.[0] || null;
  const liveStatus = "Live iPhone motion practice is not enabled.";
  const practiceButton = state.mode !== "demo"
    ? buttonText("set-mode", "Switch to SIMULATED practice", { mode: "demo" }, "button")
    : /connected|ready/i.test(state.connection?.status || "")
      ? buttonText("demo-practice", "Run simulated practice", { name: selected }, "button")
      : buttonText("connect", "Connect simulated wand", {}, "button");
  return `<main class="main-content">
    <div class="detail-top">${buttonText("back", "← Back", {}, "back-button")}</div>
    <div class="card practice-card">
      <span class="tag gold">SIMULATED · DEMO ONLY</span>
      <div class="practice-mark" aria-hidden="true">R</div>
      <p class="eyebrow">Gesture practice</p>
      <h1 style="font-size:42px">A practice space,<br>not motion capture.</h1>
      <p class="lede">${escapeHtml(liveStatus)} Android requires an ATT MTU of at least 235 bytes for motion; Wand Browser exposes no negotiated MTU API. We will not send motion-streaming commands until capability is measured on a real iPhone and wand.</p>
      ${state.practiceFeedback ? `<p class="notice" role="status">${escapeHtml(state.practiceFeedback)}</p>` : ""}
      <p class="subtle">Current reference: ${escapeHtml(selected || "Choose a spell below")}</p>
      ${selectedSpell ? guideContent({ ...selectedSpell.guide, referenceLevel: selectedSpell.referenceLevel }) : `<p class="subtle">Choose a spell from the spellbook to load its visual reference.</p>`}
      <div class="button-row" style="justify-content:center">${practiceButton}</div>
      ${state.mode === "demo" ? `<p class="subtle" style="margin-top:12px"><strong>SIMULATED</strong> · Practice feedback and casts are demo data only.</p>` : ""}
    </div>
  </main>`;
}

function formatDate(value) {
  if (!value) return "Time not recorded";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return escapeHtml(value);
  return escapeHtml(new Intl.DateTimeFormat(undefined, { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" }).format(date));
}

function progressScreen(state) {
  const progress = state.progress || {};
  const modeLabel = state.mode === "demo" ? "Demo progress · local to this device" : "Wand progress · local to this device";
  const rows = Array.isArray(progress.bySpell) ? progress.bySpell : [];
  const recent = Array.isArray(progress.recent) ? progress.recent : [];
  const content = rows.length
    ? `<div class="progress-list">${rows.map((item) => `<div class="progress-row"><span class="progress-count">${escapeHtml(item.count ?? 0)}</span><div class="spell-row-main"><span class="spell-name">${escapeHtml(item.name)}</span><span class="spell-meta">Last cast ${formatDate(item.lastCastAt)}</span></div></div>`).join("")}</div>`
    : `<div class="card progress-empty"><div class="progress-empty-mark" aria-hidden="true">✧</div><h3>Your page is still unwritten</h3><p class="subtle">Casts recorded in ${state.mode === "demo" ? "Demo" : "Wand"} mode will appear here. There is no account or server.</p></div>`;
  return `<main class="main-content">
    <div class="page-heading"><p class="eyebrow">A personal record</p><h1>Progress</h1><p class="lede">${escapeHtml(modeLabel)}. Wand and simulated activity are kept apart.</p></div>
    ${state.mode === "demo" ? `<div class="notice warning" role="status"><strong>SIMULATED</strong> · These counts never include live wand casts.</div>` : ""}
    ${notice(state)}
    <div class="stat-pair">
      <div class="stat-box"><span class="stat-value">${escapeHtml(progress.totalCasts ?? 0)}</span><span class="stat-caption">Total casts</span></div>
      <div class="stat-box"><span class="stat-value">${escapeHtml(progress.uniqueSpells ?? rows.length)}</span><span class="stat-caption">Spells cast</span></div>
    </div>
    <p class="section-label">By spell</p>
    ${content}
    ${recent.length ? `<div class="divider"></div><p class="section-label">Recently cast</p><div class="progress-list">${recent.map((item) => `<div class="progress-row"><div class="spell-row-main"><span class="spell-name">${escapeHtml(item.name)}</span><span class="spell-meta">${formatDate(item.at)}</span></div></div>`).join("")}</div>` : ""}
  </main>`;
}

function renderScreen(state) {
  switch (state.screen) {
    case "wand": return wandScreen(state);
    case "spells": return spellsScreen(state);
    case "spell-detail": return spellDetailScreen(state);
    case "practice": return practiceScreen(state);
    case "progress": return progressScreen(state);
    case "home":
    default: return homeScreen(state);
  }
}

export function renderApp(rootElement, state, dispatchAction) {
  const appState = state || {};
  const activeScreen = appState.screen || "home";
  rootElement.innerHTML = `<div class="app-shell">
    ${topbar(appState)}
    ${renderScreen(appState)}
  </div>
  <nav class="bottom-nav" aria-label="Main navigation">
    ${navButton("home", "Home", "⌂", activeScreen)}
    ${navButton("wand", "Wand", "◇", activeScreen)}
    ${navButton("spells", "Spellbook", "⌖", activeScreen)}
    ${navButton("progress", "Progress", "◷", activeScreen)}
  </nav>
  <div class="sr-only" aria-live="polite" aria-atomic="true">${escapeHtml(appState.notice || appState.connection?.message || "")}</div>`;

  rootElement.querySelectorAll(".guide-frame img").forEach((image) => {
    image.addEventListener("error", () => {
      const fallback = document.createElement("p");
      fallback.className = "subtle";
      fallback.setAttribute("role", "status");
      fallback.textContent = "This movement diagram is currently unavailable.";
      image.replaceWith(fallback);
    }, { once: true });
  });

  rootElement.onclick = (event) => {
    const button = event.target.closest("button[data-action]");
    if (!button || !rootElement.contains(button)) return;
    const { action, ...dataset } = button.dataset;
    const fields = {};
    for (const [key, value] of Object.entries(dataset)) {
      if (key === "action") continue;
      fields[key.replace(/-([a-z])/g, (_, letter) => letter.toUpperCase())] = value;
    }
    dispatchAction({ type: action, ...fields });
  };

  const search = rootElement.querySelector(".search-input");
  if (search) {
    search.addEventListener("input", () => {
      spellFilter = search.value;
      const count = rootElement.querySelector(".spell-count");
      const spellItems = Array.isArray(appState.spells) ? appState.spells : [];
      const filtered = spellItems.filter((spell) => `${spell.name} ${spell.category}`.toLowerCase().includes(spellFilter.trim().toLowerCase()));
      if (count) count.textContent = `${filtered.length} of ${spellItems.length}`;
      const list = rootElement.querySelector(".spell-list");
      if (list) {
        const holder = document.createElement("div");
        holder.innerHTML = spellRows(spellItems);
        list.replaceWith(holder.firstElementChild);
      }
    });
  }
}
