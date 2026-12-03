package com.lamontlabs.recaster.spell

enum class MovementGuideOrigin {
    LICENSED_DIAGRAM,
    RECASTER_SUGGESTION
}

data class BuiltInMovementGuide(
    val spellName: String,
    val origin: MovementGuideOrigin,
    val imageAsset: String? = null,
    val points: List<ReferencePoint> = emptyList(),
    val instruction: String
)

object MovementGuideCatalog {
    const val sourceCommit = "2ed02ba5c0e3c9ef601fd8c5cd5530fd44576f96"
    const val sourceUrl =
        "https://github.com/eigger/hass-magic-caster-wand/tree/$sourceCommit/docs/gestures"
    const val licenseUrl =
        "https://github.com/eigger/hass-magic-caster-wand/blob/$sourceCommit/LICENSE"

    private val licensedSpellNames =
        (SpellCatalog.entries.filter { it.gestureReferenceAvailable }.map { it.name } +
            "Lumos Maxima").toSet()

    private data class Suggestion(
        val instruction: String,
        val points: List<ReferencePoint>
    )

    private fun points(vararg coordinates: Double): List<ReferencePoint> {
        require(coordinates.size >= 4 && coordinates.size % 2 == 0)
        return coordinates.toList().chunked(2).map { ReferencePoint(it[0], it[1]) }
    }

    private val suggestions = mapOf(
        "Depulso" to Suggestion(
            "Suggested push: rise from the start, then sweep across.",
            points(0.0, 0.78, 0.0, -0.35, -0.55, -0.35, 0.55, -0.35)
        ),
        "Descendo" to Suggestion(
            "Suggested descent: draw down, then finish with a short hook.",
            points(-0.55, -0.75, -0.55, 0.45, 0.0, 0.45, 0.0, -0.1, 0.0, 0.45, 0.6, 0.45)
        ),
        "Everte Statum" to Suggestion(
            "Suggested cross-and-sweep pattern.",
            points(-0.72, 0.55, 0.0, -0.55, 0.72, 0.55, 0.35, 0.55, 0.35, -0.55, -0.35, -0.55)
        ),
        "Langlock" to Suggestion(
            "Suggested compact, angular lock shape.",
            points(-0.65, 0.62, -0.65, -0.42, 0.0, -0.42, 0.0, 0.18, 0.65, 0.18, 0.65, -0.55)
        ),
        "Locomotor" to Suggestion(
            "Suggested stepped zigzag with three turns.",
            points(-0.72, 0.55, -0.36, -0.5, 0.0, 0.5, 0.36, -0.5, 0.72, 0.55)
        ),
        "Pestis Incendium" to Suggestion(
            "Suggested rising, flame-like zigzag.",
            points(-0.65, 0.62, -0.32, -0.22, 0.0, 0.42, 0.28, -0.68, 0.68, 0.58)
        ),
        "Sonorus" to Suggestion(
            "Suggested stepped wave path.",
            points(-0.72, 0.0, -0.36, -0.48, 0.0, 0.0, 0.36, 0.48, 0.72, 0.0)
        ),
        "The Pepper-Breath Hex" to Suggestion(
            "Suggested broad zigzag gust.",
            points(-0.78, 0.26, -0.44, -0.28, -0.1, 0.28, 0.24, -0.28, 0.58, 0.26, 0.78, 0.0)
        )
    )

    val all: List<BuiltInMovementGuide> by lazy {
        SpellCatalog.entries.mapNotNull { forSpell(it.name) }
    }

    fun forSpell(name: String): BuiltInMovementGuide? {
        val canonical = SpellCatalog.find(name)?.name ?: return null
        if (canonical in licensedSpellNames) {
            return BuiltInMovementGuide(
                spellName = canonical,
                origin = MovementGuideOrigin.LICENSED_DIAGRAM,
                imageAsset = "${assetSlug(canonical)}.png",
                instruction = "Follow the arrows from the marked start. This visual reference does not guarantee wand recognition."
            )
        }
        val suggestion = suggestions[canonical] ?: return null
        return BuiltInMovementGuide(
            spellName = canonical,
            origin = MovementGuideOrigin.RECASTER_SUGGESTION,
            points = suggestion.points,
            instruction = suggestion.instruction
        )
    }

    private fun assetSlug(name: String): String =
        name.lowercase(java.util.Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
}
