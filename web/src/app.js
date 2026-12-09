import { renderApp } from "./android-ui.js";
import { SimulatedWandTransport } from "./demo-transport.js";
import { ProgressStore, progressSummary } from "./progress-store.js";
import { displaySpellName, findSpell, SPELLS } from "./spell-catalog.js";
import { BrowserWandTransport, getBrowserBleAvailability } from "./wand-transport.js";
import { AndroidExperienceStore, physicalProgress } from "./android-state-store.js";

const root = document.querySelector("#app");
if (!root) throw new Error("The ReCaster app root is missing.");

const progressStore = new ProgressStore();
const experienceStore = new AndroidExperienceStore();
const realTransport = new BrowserWandTransport();
const demoTransport = new SimulatedWandTransport();
const browser = getBrowserBleAvailability();
const lastCasts = { wand: null, demo: null };
const savedExperience = experienceStore.load();

const state = {
  screen: savedExperience.onboardingComplete ? "home" : "onboarding",
  onboardingStep: 0,
  tutorialStep: 0,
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
  experience: savedExperience,
  androidProgress: physicalProgress(savedExperience, SPELLS),
  spellPath: "full",
  searchQuery: "",
  gameState: { target: "Lumos", message: "" },
  practiceFeedback: "",
  notice: progressStore.warning || experienceStore.warning,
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
  lastCasts[mode] = { name: canonicalName, at: new Date().toLocaleTimeString([], { hour: "numeric", minute: "2-digit" }), source };
  state.lastCast = lastCasts[state.mode === "demo" ? "demo" : "wand"];
  state.progress = progressSummary(progress);
  state.notice = progressStore.warning;
  if (source === "wand") {
    state.experienceStoreError = "";
    state.experience = experienceStore.recordPractice(canonicalName, "physical", true).experience;
    state.androidProgress = physicalProgress(state.experience, SPELLS);
    state.notice = "";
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
      if (["home", "first-cast", "first-cast-demo", "tutorial", "casting", "devices", "spells", "spell-detail", "profile", "settings", "restore", "achievements", "duel", "local-duel", "wifi-duel", "quick-draw", "challenge", "practice-duel", "hue", "lifx", "tv", "lighting"].includes(action.screen)) {
        state.screen = action.screen;
        reloadProgress();
      }
      break;
    case "skip-onboarding":
      state.experience.onboardingComplete = true;
      experienceStore.save(state.experience);
      state.screen = "home";
      break;
    case "save-onboarding-profile":
      state.experience.wizard.name = String(action.values?.name || "").trim().slice(0, 40);
      experienceStore.save(state.experience);
      state.onboardingStep = 1;
      break;
    case "choose-house":
      if (["Gryffindor", "Hufflepuff", "Ravenclaw", "Slytherin"].includes(action.house)) {
        state.experience.wizard.house = action.house;
        experienceStore.save(state.experience);
      }
      break;
    case "onboarding-next":
      state.onboardingStep = Math.min(3, state.onboardingStep + 1);
      break;
    case "onboarding-back":
      state.onboardingStep = Math.max(0, state.onboardingStep - 1);
      break;
    case "complete-onboarding":
      state.experience.onboardingComplete = true;
      experienceStore.save(state.experience);
      state.screen = action.destination === "spells" ? "spells" : "first-cast";
      break;
    case "save-profile":
      state.experience.wizard = {
        ...state.experience.wizard,
        name: String(action.values?.name || "").trim().slice(0, 40),
        house: ["Gryffindor", "Hufflepuff", "Ravenclaw", "Slytherin"].includes(action.values?.house) ? action.values.house : state.experience.wizard.house,
        wandName: String(action.values?.wandName || "").trim().slice(0, 60),
        wandDesign: String(action.values?.wandDesign || "Classic").slice(0, 32),
        patronus: String(action.values?.patronus || "Random").slice(0, 60),
      };
      experienceStore.save(state.experience);
      state.androidProgress = physicalProgress(state.experience, SPELLS);
      state.notice = experienceStore.warning || "Profile saved on this device.";
      break;
    case "reset-profile":
      state.experience.wizard = { name: "", house: "Gryffindor", patronus: "Random", wandName: "", wandDesign: "Classic" };
      experienceStore.save(state.experience);
      state.notice = experienceStore.warning || "Wizard profile reset.";
      break;
    case "update-setting":
      if (["autoVideo", "hardwareEffects", "lightingPreview"].includes(action.key)) {
        state.experience.settings[action.key] = action.value === true;
      } else if (action.key === "wandColor" && /^#[0-9a-f]{6}$/i.test(action.value || "")) {
        state.experience.settings.wandColor = action.value;
      }
      experienceStore.save(state.experience);
      state.notice = experienceStore.warning;
      break;
    case "reset-preferences":
      state.experience.settings = { wandColor: "#d4af37", autoVideo: true, hardwareEffects: false, lightingPreview: true };
      experienceStore.save(state.experience);
      state.notice = experienceStore.warning || "Preferences reset.";
      break;
    case "set-spell-path":
      state.spellPath = action.path === "progress" ? "progress" : "full";
      state.searchQuery = "";
      break;
    case "tutorial-next":
      state.tutorialStep = Math.min(4, state.tutorialStep + 1);
      break;
    case "tutorial-back":
      state.tutorialStep = Math.max(0, state.tutorialStep - 1);
      break;
    case "finish-tutorial":
      state.tutorialStep = 0;
      state.screen = "home";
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
    case "start-practice": {
      const spellName = displaySpellName(action.name || state.selectedSpell?.name || "Lumos");
      if (state.mode === "demo") {
        const result = experienceStore.recordPractice(spellName, "simulated", true);
        state.experience = result.experience;
        state.practiceFeedback = `SIMULATED practice recorded for ${spellName}. No wand motion was read.`;
        progressStore.record("demo", spellName);
        state.progress = progressSummary(progressStore.load("demo"));
      } else if (state.connection.status === "connected") {
        state.notice = "Wand connected. Android live motion scoring is not supported in this browser build; no practice result was recorded.";
      } else {
        state.notice = "Connect a wand for physical practice. The browser build does not score wand motion yet.";
      }
      state.androidProgress = physicalProgress(state.experience, SPELLS);
      break;
    }
    case "game-cast": {
      if (state.mode !== "demo") {
        state.notice = "Start SIMULATED mode before recording a game result.";
        break;
      }
      const name = displaySpellName(action.name || state.gameState.target || "Lumos");
      recordCast(name, "simulated");
      if (action.kind === "quick-draw") {
        state.experience = experienceStore.recordQuickDraw("simulated", true);
      } else {
        state.experience = experienceStore.recordChallenge("simulated", { score: 100, correct: 1, attempted: 1, streak: 1 });
      }
      state.gameState = { target: name, message: `SIMULATED success · ${name}` };
      state.notice = "SIMULATED result saved separately from physical wand records.";
      break;
    }
    case "game-miss":
      if (state.mode === "demo") {
        if (action.kind === "quick-draw") state.experience = experienceStore.recordQuickDraw("simulated", false);
        else state.experience = experienceStore.recordChallenge("simulated", { score: 0, correct: 0, attempted: 1, streak: 0 });
        state.gameState = { target: "Lumos", message: "SIMULATED miss recorded. No wand hardware was involved." };
        state.notice = "SIMULATED result saved separately from physical wand records.";
      }
      break;
    case "start-demo-duel":
      state.mode = "demo";
      state.connection = { status: "disconnected", message: "SIMULATED mode. No wand is connected.", name: "MCW-DEMO (SIMULATED)", battery: null };
      state.gameState = { target: "Lumos", message: "SIMULATED round. No physical wand is involved." };
      state.screen = "practice-duel";
      break;
    case "back":
      state.screen = state.screen === "spell-detail" ? "spells" : "home";
      break;
    default:
      return;
  }
  if (state.experience) state.androidProgress = physicalProgress(state.experience, SPELLS);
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
