import test from "node:test";
import assert from "node:assert/strict";
import { access } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { SPELLS, findSpell, normalizeSpellName } from "../src/spell-catalog.js";

const webRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(webRoot, "..");
const movementGuideSource = path.join(repoRoot, "app", "src", "main", "assets", "movement-guides");

test("provides a guide for every Android spellbook entry", () => {
  assert.equal(SPELLS.length, 61);
  assert.equal(SPELLS.filter((spell) => spell.guide.kind === "licensed").length, 53);
  assert.equal(SPELLS.filter((spell) => spell.guide.kind === "suggested").length, 8);
  assert.equal(SPELLS.filter((spell) => spell.guide.kind === "missing").length, 0);
});

test("all licensed diagrams exist locally with the required attribution file", async () => {
  await Promise.all([
    ...SPELLS.filter((spell) => spell.guide.kind === "licensed")
      .map((spell) => access(path.join(movementGuideSource, path.basename(spell.guide.image)))),
    access(path.join(movementGuideSource, "LICENSE.txt")),
  ]);
});

test("spell matching uses Android-compatible separators and normalized names", () => {
  assert.equal(normalizeSpellName("  Wingardium_Leviosa "), "wingardium leviosa");
  assert.equal(findSpell("Wingardium_Leviosa")?.name, "Wingardium Leviosa");
  assert.equal(findSpell("unknown"), null);
});
