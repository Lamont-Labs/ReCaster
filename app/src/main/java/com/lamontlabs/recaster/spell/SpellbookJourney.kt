package com.lamontlabs.recaster.spell

/**
 * Warner's guide documents 5/10/20 successful casts by difficulty, but does not publish a
 * spell-by-spell table. These tiers interpret the ordered 0/1/2 fields in the community
 * OpenCaster manifest (commit ccb6449835f15a1206e4352e041cc2051ffcc3fb). Treat them as reference
 * metadata, not a verified official per-spell mastery table.
 */
enum class ReferenceDifficulty(val successfulCasts: Int) {
    BEGINNER(5), INTERMEDIATE(10), EXPERT(20);

    companion object {
        private val beginner = setOf("Alohomora", "Arania Exumai", "Colloshoo", "Everte Statum", "Expelliarmus", "Immobulus", "Lumos", "Nox", "Reparo", "Rictusempra", "Riddikulus", "The Cheering Charm", "Wingardium Leviosa").map(SpellNames::key).toSet()
        private val expert = setOf("Appare Vestigium", "Cantis", "Expecto Patronum", "Pestis Incendium", "Piertotum Locomotor", "The Force Spell", "The Sleeping Charm").map(SpellNames::key).toSet()

        fun forSpell(name: String): ReferenceDifficulty? {
            val spell = SpellCatalog.find(name) ?: return null
            return when (SpellNames.key(spell.name)) {
                in beginner -> BEGINNER
                in expert -> EXPERT
                else -> INTERMEDIATE
            }
        }
    }
}

enum class SpellSeal { LOCKED, MASTERED }

data class SpellJourneyStatus(
    val name: String,
    val requiredLevel: Int,
    val difficulty: ReferenceDifficulty,
    val successfulCasts: Int,
    val unlocked: Boolean
) {
    val goal: Int get() = difficulty.successfulCasts
    val masteryCasts: Int get() = if (unlocked) successfulCasts.coerceIn(0, goal) else 0
    val mastered: Boolean get() = unlocked && masteryCasts == goal
    val seal: SpellSeal? get() = when {
        !unlocked -> SpellSeal.LOCKED
        mastered -> SpellSeal.MASTERED
        else -> null
    }
}

data class SpellbookJourney(
    val level: Int,
    val learningXp: Int,
    val xpToNextLevel: Int?,
    val spells: List<SpellJourneyStatus>
) {
    val unlockedCount: Int get() = spells.count { it.unlocked }
    val masteryCount: Int get() = spells.count { it.mastered }
    val nextUnlocks: List<SpellJourneyStatus> get() = spells
        .filter { it.requiredLevel == level + 1 }
    /** Offline presentation only. Locked and mastered spells never appear as practice tasks. */
    val pendingMastery: List<SpellJourneyStatus> get() = spells
        .filter { it.unlocked && !it.mastered }
        .sortedWith(compareBy<SpellJourneyStatus>({ it.masteryCasts == 0 }, { it.goal - it.masteryCasts }, { it.name }))

    fun status(name: String): SpellJourneyStatus? {
        val key = SpellNames.key(name)
        return spells.firstOrNull { SpellNames.key(it.name) == key }
    }

    companion object {
        const val LEARNING_XP_PER_CAST = 10
        const val DOCUMENTED_INITIAL_MAX_LEVEL = 46

        // Explicitly a local estimate retained from ReCaster's prior level size. The official
        // thresholds and mastery bonus amounts are unavailable; no invented bonus is awarded.
        const val ESTIMATED_XP_PER_LEVEL = 50

        /**
         * Derive a read-only view from lifetime physical counters; do not rewrite saved data.
         * A locked spell cannot bootstrap access to itself. Old free-practice successes become
         * eligible when their reference level is reached, since the old counters have no timeline.
         */
        fun from(physicalStats: (String) -> PracticeStats): SpellbookJourney {
            val templates = SpellCatalog.entries.map { entry ->
                SpellJourneyStatus(
                    name = entry.name,
                    requiredLevel = entry.referenceLevel,
                    difficulty = requireNotNull(ReferenceDifficulty.forSpell(entry.name)),
                    successfulCasts = physicalStats(entry.name).successes,
                    unlocked = false
                )
            }.sortedWith(compareBy({ it.requiredLevel }, { it.name }))

            val maxXp = (DOCUMENTED_INITIAL_MAX_LEVEL - 1) * ESTIMATED_XP_PER_LEVEL
            var level = 1
            while (true) {
                val available = templates.map { it.copy(unlocked = it.requiredLevel in 1..level) }
                val xp = available.sumOf { it.masteryCasts * LEARNING_XP_PER_CAST }.coerceAtMost(maxXp)
                val reached = 1 + xp / ESTIMATED_XP_PER_LEVEL
                if (reached <= level) {
                    return SpellbookJourney(
                        level = level,
                        learningXp = xp,
                        xpToNextLevel = if (level == DOCUMENTED_INITIAL_MAX_LEVEL) null
                            else ESTIMATED_XP_PER_LEVEL - xp % ESTIMATED_XP_PER_LEVEL,
                        spells = available
                    )
                }
                level = reached
            }
        }
    }
}
