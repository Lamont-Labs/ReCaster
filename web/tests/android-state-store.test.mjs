import test from "node:test";
import assert from "node:assert/strict";
import { AndroidExperienceStore, physicalProgress, STORAGE_KEY } from "../src/android-state-store.js";

function memoryStorage(initial = {}) {
  const values = new Map(Object.entries(initial));
  return {
    getItem(key) { return values.get(key) ?? null; },
    setItem(key, value) { values.set(key, String(value)); },
    removeItem(key) { values.delete(key); },
  };
}

test("wizard profile and preferences persist locally without credentials", () => {
  const storage = memoryStorage();
  const store = new AndroidExperienceStore(storage);
  const value = store.load();
  value.wizard.name = "Ginny";
  value.wizard.house = "Gryffindor";
  value.settings.wandColor = "#d4af37";
  store.save(value);
  const restored = new AndroidExperienceStore(storage).load();
  assert.equal(restored.wizard.name, "Ginny");
  assert.equal(restored.wizard.house, "Gryffindor");
  assert.equal(restored.settings.wandColor, "#d4af37");
  assert.equal(storage.getItem(STORAGE_KEY).includes("password"), false);
});

test("physical and simulated practice totals remain separate", () => {
  const store = new AndroidExperienceStore(memoryStorage());
  store.recordPractice("Lumos", "physical", true);
  store.recordPractice("Lumos", "simulated", true);
  store.recordPractice("Lumos", "simulated", false);
  const experience = store.load();
  assert.deepEqual(experience.training.physical.Lumos, { attempts: 1, successes: 1 });
  assert.deepEqual(experience.training.simulated.Lumos, { attempts: 2, successes: 1 });
});

test("progress uses ten successful practices for mastery and estimated levels do not gate inventory", () => {
  const experience = {
    training: {
      physical: { Lumos: { attempts: 10, successes: 10 }, Nox: { attempts: 49, successes: 49 } },
    },
  };
  const result = physicalProgress(experience, [{ name: "Lumos" }, { name: "Nox" }, { name: "Accio" }]);
  assert.equal(result.mastered, 2);
  assert.equal(result.level, 2);
  assert.equal(result.estimatedUnlockedSpellCount, 3);
  assert.equal(result.entries.length, 3);
});

test("corrupt local profile data falls back safely and reports the parse failure", () => {
  const store = new AndroidExperienceStore(memoryStorage({ [STORAGE_KEY]: "{" }));
  assert.equal(store.load().wizard.house, "Gryffindor");
  assert.match(store.warning, /could not be read/i);
});
