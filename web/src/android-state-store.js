const STORAGE_KEY = "recaster.web.android-experience.v1";
const SOURCES = ["physical", "simulated"];
const HOUSES = ["Gryffindor", "Hufflepuff", "Ravenclaw", "Slytherin"];

export const DEFAULT_EXPERIENCE = Object.freeze({
  onboardingComplete: false,
  wizard: {
    name: "",
    house: "Gryffindor",
    patronus: "Random",
    wandName: "",
    wandDesign: "Classic",
  },
  settings: {
    wandColor: "#d4af37",
    autoVideo: true,
    hardwareEffects: false,
    lightingPreview: true,
  },
  training: {
    physical: {},
    simulated: {},
  },
  records: {
    physical: { challenges: 0, correct: 0, attempted: 0, bestScore: 0, bestStreak: 0, quickWins: 0, duels: 0 },
    simulated: { challenges: 0, correct: 0, attempted: 0, bestScore: 0, bestStreak: 0, quickWins: 0, duels: 0 },
  },
});

function copyDefault() {
  return JSON.parse(JSON.stringify(DEFAULT_EXPERIENCE));
}

function isRecord(value) {
  return Boolean(value) && typeof value === "object" && !Array.isArray(value);
}

function boundedText(value, limit) {
  return String(value ?? "").replace(/[\u0000-\u001f\u007f]/g, "").trim().slice(0, limit);
}

function normalizeExperience(value) {
  const result = copyDefault();
  if (!isRecord(value)) return result;

  result.onboardingComplete = value.onboardingComplete === true;
  if (isRecord(value.wizard)) {
    result.wizard.name = boundedText(value.wizard.name, 40);
    result.wizard.house = HOUSES.includes(value.wizard.house) ? value.wizard.house : "Gryffindor";
    result.wizard.patronus = boundedText(value.wizard.patronus || "Random", 60);
    result.wizard.wandName = boundedText(value.wizard.wandName, 60);
    result.wizard.wandDesign = boundedText(value.wizard.wandDesign || "Classic", 32);
  }
  if (isRecord(value.settings)) {
    if (/^#[0-9a-f]{6}$/i.test(value.settings.wandColor || "")) result.settings.wandColor = value.settings.wandColor;
    result.settings.autoVideo = value.settings.autoVideo !== false;
    result.settings.hardwareEffects = value.settings.hardwareEffects === true;
    result.settings.lightingPreview = value.settings.lightingPreview !== false;
  }
  for (const source of SOURCES) {
    if (isRecord(value.training?.[source])) {
      for (const [name, stats] of Object.entries(value.training[source])) {
        if (!isRecord(stats)) continue;
        const attempts = Math.max(0, Math.min(1_000_000, Number(stats.attempts) || 0));
        const successes = Math.max(0, Math.min(attempts, Number(stats.successes) || 0));
        result.training[source][boundedText(name, 80)] = { attempts, successes };
      }
    }
    if (isRecord(value.records?.[source])) {
      for (const key of Object.keys(result.records[source])) {
        result.records[source][key] = Math.max(0, Math.min(1_000_000, Number(value.records[source][key]) || 0));
      }
    }
  }
  return result;
}

export class AndroidExperienceStore {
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

  load() {
    try {
      const raw = this.storage?.getItem(STORAGE_KEY);
      return raw ? normalizeExperience(JSON.parse(raw)) : copyDefault();
    } catch (error) {
      this.warning = `Saved profile data could not be read: ${error.message}`;
      return copyDefault();
    }
  }

  save(value) {
    const normalized = normalizeExperience(value);
    if (!this.storage) {
      this.warning = "Browser storage is unavailable; profile data will not persist after this page closes.";
      return false;
    }
    try {
      this.storage.setItem(STORAGE_KEY, JSON.stringify(normalized));
      this.warning = "";
      return true;
    } catch (error) {
      this.warning = `Profile data could not be saved: ${error.message}`;
      return false;
    }
  }

  update(mutator) {
    const next = this.load();
    mutator(next);
    this.save(next);
    return next;
  }

  recordPractice(spellName, source, success) {
    if (!SOURCES.includes(source)) throw new TypeError(`Unknown practice source: ${source}`);
    const name = boundedText(spellName, 80);
    if (!name) throw new TypeError("A spell name is required.");
    let stats;
    const experience = this.update((next) => {
      const previous = next.training[source][name] || { attempts: 0, successes: 0 };
      stats = {
        attempts: previous.attempts + 1,
        successes: previous.successes + (success ? 1 : 0),
      };
      next.training[source][name] = stats;
    });
    return { experience, stats };
  }

  recordChallenge(source, { score = 0, correct = 0, attempted = 0, streak = 0 } = {}) {
    if (!SOURCES.includes(source)) throw new TypeError(`Unknown record source: ${source}`);
    return this.update((next) => {
      const record = next.records[source];
      record.challenges += 1;
      record.correct += Math.max(0, Number(correct) || 0);
      record.attempted += Math.max(0, Number(attempted) || 0);
      record.bestScore = Math.max(record.bestScore, Number(score) || 0);
      record.bestStreak = Math.max(record.bestStreak, Number(streak) || 0);
    });
  }

  recordQuickDraw(source, won) {
    if (!SOURCES.includes(source)) throw new TypeError(`Unknown record source: ${source}`);
    return this.update((next) => {
      const record = next.records[source];
      record.duels += 1;
      if (won) record.quickWins += 1;
    });
  }

  reset() {
    try {
      this.storage?.removeItem(STORAGE_KEY);
      this.warning = "";
      return true;
    } catch (error) {
      this.warning = `Profile data could not be reset: ${error.message}`;
      return false;
    }
  }
}

export function physicalProgress(experience, spells) {
  const stats = experience?.training?.physical || {};
  const entries = spells.map((spell) => {
    const value = stats[spell.name] || { attempts: 0, successes: 0 };
    return {
      name: spell.name,
      attempts: value.attempts,
      successes: value.successes,
      mastered: value.successes >= 10,
      mastery: value.successes >= 10 ? 4 : value.successes >= 7 ? 3 : value.successes >= 4 ? 2 : value.successes >= 1 ? 1 : 0,
    };
  });
  const successes = entries.reduce((sum, spell) => sum + spell.successes, 0);
  const level = 1 + Math.floor(successes / 50);
  return {
    entries,
    successes,
    level,
    pointsInLevel: successes % 50,
    mastered: entries.filter((spell) => spell.mastered).length,
    estimatedUnlockedSpellCount: entries.length ? Math.min(entries.length, 5 + (level - 1) * 5) : 0,
  };
}

export { HOUSES, STORAGE_KEY };
