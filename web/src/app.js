import { renderApp } from "./ui.js";
import { SimulatedWandTransport } from "./demo-transport.js";
import { ProgressStore, progressSummary } from "./progress-store.js";
import { displaySpellName, findSpell, SPELLS } from "./spell-catalog.js";
import { BrowserWandTransport, getBrowserBleAvailability } from "./wand-transport.js";

const root = document.querySelector("#app");
if (!root) throw new Error("The ReCaster app root is missing.");

const progressStore = new ProgressStore();
const realTransport = new BrowserWandTransport();
const demoTransport = new SimulatedWandTransport();
const browser = getBrowserBleAvailability();
const lastCasts = { wand: null, demo: null };

const state = {
  screen: "home",
  mode: "wand",
  browser: { available: browser.available, reason: browser.reason },
  capabilities: { liveGesturePractice: false, boxes: false, dueling: false, hue: false },
  connection: {
    status: browser.available ? "disconnected" : "unsupported",
    message: browser.available ? "Connect your wand when ready." : browser.reason,
    name: "",
    battery: null,
  },
  spells: SPELLS,
  selectedSpell: null,
  lastCast: null,
  progress: progressSummary(progressStore.load("wand")),
  practiceFeedback: "",
  notice: progressStore.warning,
};

function updateView() {
  renderApp(root, structuredClone(state), dispatchAction);
}

function applyConnection(connection) {
  state.connection = {
    status: connection.status,
    message: connection.message,
    name: connection.name ?? "",
    battery: connection.battery ?? null,
  };
  updateView();
}

function recordCast(name, source) {
  const canonicalName = displaySpellName(name);
  const mode = source === "simulated" ? "demo" : "wand";
  const progress = progressStore.record(mode, canonicalName);
  lastCasts[mode] = { name: canonicalName, at: new Date().toISOString(), source };
  state.lastCast = lastCasts[state.mode === "demo" ? "demo" : "wand"];
  state.progress = progressSummary(progress);
  state.notice = progressStore.warning;
  if (source === "wand") {
    state.notice = "";
    state.screen = "home";
  } else {
    state.practiceFeedback = `SIMULATED: ${canonicalName} was recorded in demo-only progress.`;
  }
  updateView();
}

realTransport.onState = (connection) => {
  if (state.mode === "wand") applyConnection(connection);
};
realTransport.onEvent = (event) => {
  if (state.mode !== "wand") return;
  if (event.type === "spell") recordCast(event.name, "wand");
  else if (event.type === "malformed") {
    state.notice = "A wand notification could not be decoded. No cast was recorded.";
    updateView();
  }
};

demoTransport.onState = (connection) => {
  if (state.mode === "demo") applyConnection(connection);
};
demoTransport.onEvent = (event) => {
  if (state.mode === "demo" && event.type === "spell" && event.simulated) recordCast(event.name, "simulated");
};

function reloadProgress() {
  state.progress = progressSummary(progressStore.load(state.mode === "demo" ? "demo" : "wand"));
  if (progressStore.warning) state.notice = progressStore.warning;
}

async function dispatchAction(action) {
  if (!action || typeof action.type !== "string") return;
  state.notice = "";

  switch (action.type) {
    case "navigate":
      if (["home", "wand", "spells", "practice", "progress"].includes(action.screen)) {
        state.screen = action.screen;
        reloadProgress();
      }
      break;
    case "connect":
      try {
        if (state.mode === "demo") await demoTransport.connect();
        else await realTransport.connect();
      } catch (error) {
        state.connection = {
          status: state.mode === "demo" ? "error" : (state.browser.available ? "error" : "unsupported"),
          message: error?.message || "Connection failed.",
          name: "",
          battery: null,
        };
        state.notice = error?.message || "Connection failed.";
        updateView();
      }
      return;
    case "disconnect":
      if (state.mode === "demo") await demoTransport.disconnect();
      else realTransport.disconnect();
      break;
    case "set-mode":
      if (action.mode === "demo" && state.mode !== "demo") {
        realTransport.disconnect({ notify: false });
        state.mode = "demo";
        state.connection = { status: "disconnected", message: "SIMULATED mode. No wand is connected.", name: "", battery: null };
        state.lastCast = lastCasts.demo;
      } else if (action.mode === "wand" && state.mode !== "wand") {
        await demoTransport.disconnect();
        state.mode = "wand";
        state.lastCast = lastCasts.wand;
        state.connection = browser.available
          ? { status: "disconnected", message: "Tap connect to choose a wand.", name: "", battery: null }
          : { status: "unsupported", message: browser.reason, name: "", battery: null };
      }
      state.practiceFeedback = "";
      reloadProgress();
      break;
    case "open-spell": {
      const spell = findSpell(action.name);
      if (spell) {
        state.selectedSpell = spell;
        state.screen = "spell-detail";
      }
      break;
    }
    case "demo-cast":
      if (state.mode !== "demo") {
        state.notice = "Switch to SIMULATED demo mode before creating a demo cast.";
        break;
      }
      try {
        await demoTransport.cast(displaySpellName(action.name));
      } catch (error) {
        state.notice = error?.message || "Connect the SIMULATED wand first.";
      }
      break;
    case "demo-reconnect":
      if (state.mode !== "demo") {
        state.notice = "Demo reconnect is only available in SIMULATED mode.";
        break;
      }
      try {
        await demoTransport.reconnect();
      } catch (error) {
        state.notice = error?.message || "Demo reconnect failed.";
      }
      break;
    case "demo-practice":
      if (state.mode !== "demo") {
        state.notice = "Live wand gesture practice is not supported in this browser build. Switch to SIMULATED mode to practice.";
        break;
      }
      state.practiceFeedback = "SIMULATED practice only. No wand motion was read or matched.";
      try {
        await demoTransport.cast(displaySpellName(action.name || state.selectedSpell?.name || "Lumos"));
      } catch (error) {
        state.notice = error?.message || "Connect the SIMULATED wand first.";
      }
      break;
    case "back":
      state.screen = state.screen === "spell-detail" || state.screen === "practice" ? "spells" : "home";
      break;
    default:
      return;
  }
  updateView();
}

document.addEventListener("visibilitychange", () => {
  if (document.visibilityState === "visible" && state.connection.status === "reconnect-required") {
    state.notice = "For privacy and iOS reliability, reconnect explicitly after returning to this page.";
    updateView();
  }
});

window.addEventListener("beforeunload", () => {
  realTransport.destroy();
  void demoTransport.disconnect();
});

updateView();
