package com.lamontlabs.recaster

import java.util.Locale

internal data class SpellIllustrationDesign(
    val normalizedName: String,
    val seed: Int,
    val familyHue: Float,
    val motif: String
) {
    val signature: String
        get() = "$motif:$seed:${familyHue.toInt()}"
}

/**
 * Stable, artwork-independent identifiers for the visual decisions used by
 * [SpellIllustration]. Keeping this pure Kotlin makes the catalog check cheap
 * to run as a regular JVM unit test.
 */
internal object SpellIllustrationSignatures {
    fun design(name: String): SpellIllustrationDesign? {
        val normalized = name.lowercase(Locale.ROOT)
        if (normalized.isBlank()) return null

        val seed = normalized.hashCode() and Int.MAX_VALUE
        val familyHue = when {
            normalized.contains("lumos") || normalized == "nox" -> 43f
            normalized.contains("expecto") || normalized.contains("patronum") -> 177f
            normalized.contains("incendio") || normalized.contains("confringo") ||
                normalized.contains("bombarda") || normalized.contains("stupefy") -> 12f
            normalized.contains("protego") || normalized.contains("salvio") -> 202f
            normalized.contains("accio") || normalized.contains("wingardium") -> 266f
            else -> (seed % 360).toFloat()
        }

        return SpellIllustrationDesign(
            normalizedName = normalized,
            seed = seed,
            familyHue = familyHue,
            motif = motifFor(normalized)
        )
    }

    fun signature(name: String): String? = design(name)?.signature

    fun motifFor(normalizedName: String): String = when {
        normalizedName == "nox" -> "nox"
        normalizedName.contains("lumos") -> "lumos"
        normalizedName.contains("accio") -> "accio"
        normalizedName.contains("expecto") || normalizedName.contains("patronum") -> "spirit"
        normalizedName.contains("protego") || normalizedName.contains("salvio") -> "shield"
        normalizedName.contains("incendio") || normalizedName.contains("confringo") ||
            normalizedName.contains("bombarda") || normalizedName.contains("stupefy") -> "flame"
        normalizedName.contains("wingardium") -> "feather"
        normalizedName.contains("expelliarmus") -> "disarm"
        else -> "procedural"
    }

    fun validate(
        names: Iterable<String>,
        signatureFor: (String) -> String? = ::signature
    ): List<String> {
        val signaturesByName = mutableListOf<Pair<String, String>>()
        val problems = mutableListOf<String>()

        names.forEach { name ->
            val signature = signatureFor(name)?.takeIf { it.isNotBlank() }
            if (signature == null) {
                problems += "Missing illustration signature for '$name'"
            } else {
                signaturesByName += name to signature
            }
        }

        signaturesByName
            .groupBy { it.second }
            .filterValues { it.size > 1 }
            .values
            .forEach { duplicates ->
                problems += "Repeated illustration signature for ${duplicates.joinToString { it.first }}"
            }

        return problems
    }
}
