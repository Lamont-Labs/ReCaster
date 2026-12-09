import test from "node:test";
import assert from "node:assert/strict";
import { ProgressStore, progressSummary, STORAGE_KEYS } from "../src/progress-store.js";

class MemoryStorage {
  #values = new Map();

  getItem(key) { return this.#values.get(key) ?? null; }
  setItem(key, value) { this.#values.set(key, value); }
}

test("real and simulated casts are saved under separate local keys", () => {
  const storage = new MemoryStorage();
  const store = new ProgressStore(storage);
  store.record("wand", "Lumos", "2026-12-09T12:00:00.000Z");
  store.record("demo", "Nox", "2026-12-09T12:01:00.000Z");

  const real = progressSummary(store.load("wand"));
  const demo = progressSummary(store.load("demo"));
  assert.equal(real.totalCasts, 1);
  assert.equal(real.bySpell[0].name, "Lumos");
  assert.equal(demo.totalCasts, 1);
  assert.equal(demo.bySpell[0].name, "Nox");
  assert.notEqual(STORAGE_KEYS.wand, STORAGE_KEYS.demo);
});

test("progress keeps counts and a bounded recent list", () => {
  const store = new ProgressStore(new MemoryStorage());
  for (let index = 0; index < 10; index += 1) {
    store.record("wand", "Lumos", `2026-12-09T12:00:${String(index).padStart(2, "0")}.000Z`);
  }
  const summary = progressSummary(store.load("wand"));
  assert.equal(summary.totalCasts, 10);
  assert.equal(summary.uniqueSpells, 1);
  assert.equal(summary.bySpell[0].count, 10);
  assert.equal(summary.recent.length, 8);
});
