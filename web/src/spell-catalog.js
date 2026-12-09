const rows = [
  ["Aberto", "Charm", 15, true],
  ["Accio", "Charm", 32, true],
  ["Aguamenti", "Charm", 6, true],
  ["Alohomora", "Charm", 22, true],
  ["Appare Vestigium", "Spell", 31, true],
  ["Arania Exumai", "Charm", 16, true],
  ["Ascendio", "Charm", 8, true],
  ["Bombarda", "Charm", 15, true],
  ["Brachiabindo", "Jinx", 11, true],
  ["Cantis", "Charm", 24, true],
  ["Colloportus", "Charm", 10, true],
  ["Colloshoo", "Jinx", 37, true],
  ["Colovaria", "Charm", 1, true],
  ["Confringo", "Curse", 30, true],
  ["Confundo", "Charm", 29, true],
  ["Depulso", "Charm", 42, false],
  ["Descendo", "Charm", 44, false],
  ["Evanesco", "Spell", 30, true],
  ["Everte Statum", "Jinx", 43, false],
  ["Expecto Patronum", "Charm", 3, true],
  ["Expelliarmus", "Charm", 1, true],
  ["Expulso", "Spell", 21, true],
  ["Finestra", "Spell", 12, true],
  ["Finite", "Spell", 1, true],
  ["Flagrate", "Spell", 25, true],
  ["Flipendo", "Jinx", 39, true],
  ["Fulgari", "Jinx", 19, true],
  ["Glacius", "Jinx", 7, true],
  ["Herbivicus", "Charm", 23, true],
  ["Immobulus", "Charm", 4, true],
  ["Impedimenta", "Jinx", 28, true],
  ["Incarcerous", "Jinx", 13, true],
  ["Incendio", "Spell", 5, true],
  ["Langlock", "Hex", 46, false],
  ["Locomotor", "Charm", 40, false],
  ["Lumos", "Charm", 1, true],
  ["Lumos Maxima", "Charm", 1, false],
  ["Meteolojinx", "Charm", 2, true],
  ["Nox", "Charm", 1, true],
  ["Orchideous", "Spell", 20, true],
  ["Pestis Incendium", "Curse", 38, false],
  ["Petrificus Totalus", "Curse", 1, true],
  ["Piertotum Locomotor", "Charm", 35, true],
  ["Protego", "Charm", 9, true],
  ["Quietus", "Charm", 20, true],
  ["Reducto", "Charm", 17, true],
  ["Reparo", "Charm", 14, true],
  ["Rictusempra", "Charm", 40, true],
  ["Riddikulus", "Charm", 33, true],
  ["Salvio Hexia", "Charm", 26, true],
  ["Scourgify", "Charm", 36, true],
  ["Silencio", "Charm", 25, true],
  ["Sonorus", "Charm", 41, false],
  ["Stupefy", "Spell", 1, true],
  ["The Cheering Charm", "Charm", 6, true],
  ["The Force Spell", "Spell", 34, true],
  ["The Pepper-Breath Hex", "Hex", 45, false],
  ["The Sleeping Charm", "Charm", 35, true],
  ["Ventus", "Spell", 18, true],
  ["Verdimillious", "Spell", 27, true],
  ["Wingardium Leviosa", "Charm", 10, true],
];

const customSuggestions = {
  Depulso: {
    instruction: "Suggested push: rise from the start, then sweep across.",
    points: [[0, 0.78], [0, -0.35], [-0.55, -0.35], [0.55, -0.35]],
  },
  Descendo: {
    instruction: "Suggested descent: draw down, then finish with a short hook.",
    points: [[-0.55, -0.75], [-0.55, 0.45], [0, 0.45], [0, -0.1], [0, 0.45], [0.6, 0.45]],
  },
  "Everte Statum": {
    instruction: "Suggested cross-and-sweep pattern.",
    points: [[-0.72, 0.55], [0, -0.55], [0.72, 0.55], [0.35, 0.55], [0.35, -0.55], [-0.35, -0.55]],
  },
  Langlock: {
    instruction: "Suggested compact, angular lock shape.",
    points: [[-0.65, 0.62], [-0.65, -0.42], [0, -0.42], [0, 0.18], [0.65, 0.18], [0.65, -0.55]],
  },
  Locomotor: {
    instruction: "Suggested stepped zigzag with three turns.",
    points: [[-0.72, 0.55], [-0.36, -0.5], [0, 0.5], [0.36, -0.5], [0.72, 0.55]],
  },
  "Pestis Incendium": {
    instruction: "Suggested rising, flame-like zigzag.",
    points: [[-0.65, 0.62], [-0.32, -0.22], [0, 0.42], [0.28, -0.68], [0.68, 0.58]],
  },
  Sonorus: {
    instruction: "Suggested stepped wave path.",
    points: [[-0.72, 0], [-0.36, -0.48], [0, 0], [0.36, 0.48], [0.72, 0]],
  },
  "The Pepper-Breath Hex": {
    instruction: "Suggested broad zigzag gust.",
    points: [[-0.78, 0.26], [-0.44, -0.28], [-0.1, 0.28], [0.24, -0.28], [0.58, 0.26], [0.78, 0]],
  },
};

const lights = (red, green, blue, durationMs) => Array.from({ length: 4 }, (_, index) => ({
  type: "light",
  index,
  red,
  green,
  blue,
  durationMs,
}));

const androidEffects = {
  Lumos: lights(255, 240, 200, 400),
  Nox: lights(0, 0, 0, 300),
  Protego: [...lights(40, 120, 255, 200), { type: "delay", durationMs: 500 }, ...lights(0, 0, 0, 300)],
  Incendio: [...lights(255, 65, 0, 150), { type: "delay", durationMs: 400 }, ...lights(0, 0, 0, 300)],
  "Wingardium Leviosa": [...lights(160, 90, 255, 500), { type: "delay", durationMs: 500 }, ...lights(0, 0, 0, 500)],
};

function slug(name) {
  return name.toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, "");
}

function guideFor(name, sourceGestureAvailable) {
  const licensed = sourceGestureAvailable || name === "Lumos Maxima";
  if (licensed) {
    return {
      kind: "licensed",
      image: `assets/movement-guides/${slug(name)}.png`,
      instruction: "Follow the arrows from the marked start. This visual reference does not guarantee wand recognition.",
      attribution: "MIT-licensed movement diagram by eigger.",
    };
  }
  const suggestion = customSuggestions[name];
  if (!suggestion) return { kind: "missing", image: "", instruction: "No movement guide is available." };
  return {
    kind: "suggested",
    image: "",
    instruction: suggestion.instruction,
    points: suggestion.points,
    attribution: "ReCaster visual suggestion; not an original or verified wand gesture.",
  };
}

export const SPELLS = Object.freeze(rows.map(([name, category, referenceLevel, sourceGestureAvailable]) => ({
  name,
  category,
  referenceLevel,
  gestureReferenceAvailable: sourceGestureAvailable,
  description: ({
    Lumos: "Illuminate the wand.",
    Nox: "Extinguish the wand light.",
    Protego: "Practice a protective charm.",
    Incendio: "Practice a fire-themed charm.",
    "Wingardium Leviosa": "Practice a levitation charm.",
  })[name] || "Documented spell; effects not yet reconstructed.",
  effects: androidEffects[name] || [],
  image: `assets/android-art/art_${slug(name)}.webp`,
  detailImage: ({
    Lumos: "assets/android-art/art_hd_lumos.webp",
    Expelliarmus: "assets/android-art/art_hd_expelliarmus.webp",
  })[name] || `assets/android-art/art_${slug(name)}.webp`,
  guide: guideFor(name, sourceGestureAvailable),
})));

const byNormalizedName = new Map(SPELLS.map((spell) => [normalizeSpellName(spell.name), spell]));

export function normalizeSpellName(raw) {
  return String(raw ?? "").trim().replace(/[_-]+/g, " ").replace(/\s+/g, " ").toLowerCase();
}

export function findSpell(raw) {
  return byNormalizedName.get(normalizeSpellName(raw)) ?? null;
}

export function displaySpellName(raw) {
  const spell = findSpell(raw);
  return spell?.name ?? String(raw ?? "").trim().replace(/[_-]+/g, " ").replace(/\s+/g, " ");
}

export { customSuggestions };
