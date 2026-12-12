package com.lamontlabs.recaster

import com.lamontlabs.recaster.spell.SpellNames

/** Original scene artwork, keyed by the same canonical spell identifiers as the catalog. */
internal object PaintedSpellCatalog {
    private val art = mapOf(
        "Aberto" to R.drawable.art_aberto,
        "Accio" to R.drawable.art_accio,
        "Aguamenti" to R.drawable.art_aguamenti,
        "Alohomora" to R.drawable.art_alohomora,
        "Appare Vestigium" to R.drawable.art_appare_vestigium,
        "Arania Exumai" to R.drawable.art_arania_exumai,
        "Ascendio" to R.drawable.art_ascendio,
        "Bombarda" to R.drawable.art_bombarda,
        "Brachiabindo" to R.drawable.art_brachiabindo,
        "Cantis" to R.drawable.art_cantis,
        "Colloportus" to R.drawable.art_colloportus,
        "Colloshoo" to R.drawable.art_colloshoo,
        "Colovaria" to R.drawable.art_colovaria,
        "Confringo" to R.drawable.art_confringo,
        "Confundo" to R.drawable.art_confundo,
        "Depulso" to R.drawable.art_depulso,
        "Descendo" to R.drawable.art_descendo,
        "Evanesco" to R.drawable.art_evanesco,
        "Everte Statum" to R.drawable.art_everte_statum,
        "Expecto Patronum" to R.drawable.art_expecto_patronum,
        "Expelliarmus" to R.drawable.art_expelliarmus,
        "Expulso" to R.drawable.art_expulso,
        "Finestra" to R.drawable.art_finestra,
        "Finite" to R.drawable.art_finite,
        "Flagrate" to R.drawable.art_flagrate,
        "Flipendo" to R.drawable.art_flipendo,
        "Fulgari" to R.drawable.art_fulgari,
        "Glacius" to R.drawable.art_glacius,
        "Herbivicus" to R.drawable.art_herbivicus,
        "Immobulus" to R.drawable.art_immobulus,
        "Impedimenta" to R.drawable.art_impedimenta,
        "Incarcerous" to R.drawable.art_incarcerous,
        "Incendio" to R.drawable.art_incendio,
        "Langlock" to R.drawable.art_langlock,
        "Locomotor" to R.drawable.art_locomotor,
        "Lumos" to R.drawable.art_lumos,
        "Lumos Maxima" to R.drawable.art_lumos_maxima,
        "Meteolojinx" to R.drawable.art_meteolojinx,
        "Nox" to R.drawable.art_nox,
        "Orchideous" to R.drawable.art_orchideous,
        "Pestis Incendium" to R.drawable.art_pestis_incendium,
        "Petrificus Totalus" to R.drawable.art_petrificus_totalus,
        "Piertotum Locomotor" to R.drawable.art_piertotum_locomotor,
        "Protego" to R.drawable.art_protego,
        "Quietus" to R.drawable.art_quietus,
        "Reducto" to R.drawable.art_reducto,
        "Reparo" to R.drawable.art_reparo,
        "Rictusempra" to R.drawable.art_rictusempra,
        "Riddikulus" to R.drawable.art_riddikulus,
        "Salvio Hexia" to R.drawable.art_salvio_hexia,
        "Scourgify" to R.drawable.art_scourgify,
        "Silencio" to R.drawable.art_silencio,
        "Sonorus" to R.drawable.art_sonorus,
        "Stupefy" to R.drawable.art_stupefy,
        "The Cheering Charm" to R.drawable.art_the_cheering_charm,
        "The Force Spell" to R.drawable.art_the_force_spell,
        "The Pepper-Breath Hex" to R.drawable.art_the_pepper_breath_hex,
        "The Sleeping Charm" to R.drawable.art_the_sleeping_charm,
        "Ventus" to R.drawable.art_ventus,
        "Verdimillious" to R.drawable.art_verdimillious,
        "Wingardium Leviosa" to R.drawable.art_wingardium_leviosa,
    ).mapKeys { SpellNames.key(it.key) }

    private val detailedArt = mapOf(
        "Lumos" to R.drawable.art_hd_lumos,
        "Expelliarmus" to R.drawable.art_hd_expelliarmus,
    ).mapKeys { SpellNames.key(it.key) }

    fun assetFor(name: String, detail: Boolean = false): Int? {
        val key = SpellNames.key(name)
        return (if (detail) detailedArt[key] else null) ?: art[key]
    }
    val remasteredKeys: Set<String> get() = detailedArt.keys
    val spellKeys: Set<String> get() = art.keys
}

