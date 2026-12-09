const STORAGE_KEYS = Object.freeze({
  wand: "recaster.web.progress.wand.v1",
  demo: "recaster.web.progress.demo.v1",
});

function emptyProgress() {
  return { totalCasts: 0, spells: {}, recent: [] };
}

function isValidProgress(value) {
  return value
    && Number.isInteger(value.totalCasts)
    && value.totalCasts >= 0
    && value.spells
    && typeof value.spells === "object"
    && Array.isArray(value.recent);
}

export class ProgressStore {
  constructor(storage) {
    if (arguments.length > 0) {
      this.storage = storage;
    } else {
      try {
        this.storage = globalThis.localStorage;
      } catch {
        this.storage = null;
      }
    }
    this.warning = "";
  }

  load(mode) {
    const key = STORAGE_KEYS[mode];
    if (!key) throw new TypeError(`Unknown progress mode: ${mode}`);
    if (!this.storage) {
      this.warning = "Local storage is unavailable; progress will stay in memory for this page.";
      return emptyProgress();
    }
    try {
      const raw = this.storage.getItem(key);
      if (!raw) return emptyProgress();
      const value = JSON.parse(raw);
      if (!isValidProgress(value)) throw new Error("Invalid saved progress format.");
      return value;
    } catch (error) {
      this.warning = `Saved ${mode === "demo" ? "demo" : "wand"} progress could not be read: ${error.message}`;
      return emptyProgress();
    }
  }

  record(mode, name, timestamp = new Date().toISOString()) {
    const key = STORAGE_KEYS[mode];
    if (!key) throw new TypeError(`Unknown progress mode: ${mode}`);
    const progress = this.load(mode);
    const previous = progress.spells[name] ?? { count: 0, lastCastAt: "" };
    progress.spells[name] = { count: previous.count + 1, lastCastAt: timestamp };
    progress.totalCasts += 1;
    progress.recent = [{ name, at: timestamp }, ...progress.recent].slice(0, 8);
    if (!this.storage) {
      this.warning = "Local storage is unavailable; progress is stored only until this page closes.";
      return progress;
    }
    try {
      this.storage.setItem(key, JSON.stringify(progress));
    } catch (error) {
      this.warning = `Progress could not be saved locally: ${error.message}`;
    }
    return progress;
  }
}

export function progressSummary(progress) {
  const bySpell = Object.entries(progress.spells)
    .map(([name, data]) => ({ name, count: data.count, lastCastAt: data.lastCastAt }))
    .sort((a, b) => b.count - a.count || a.name.localeCompare(b.name));
  return {
    totalCasts: progress.totalCasts,
    uniqueSpells: bySpell.length,
    bySpell,
    recent: progress.recent,
  };
}

export { STORAGE_KEYS };
