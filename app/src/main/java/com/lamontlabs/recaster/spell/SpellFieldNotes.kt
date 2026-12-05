package com.lamontlabs.recaster.spell

data class SpellFieldNote(
    val pronunciation: String?,
    val overview: String,
    val notableUse: String?,
    val originalDeviceUse: String?,
    val referenceUnlockLevel: Int,
    val communityGestureReferenceAvailable: Boolean,
    val sourceUrls: List<String>
)

/**
 * Short, independently written field notes. Story appearances and the original app's device
 * effects are intentionally separate. An original device effect does not establish ReCaster
 * support. Unlock/gesture availability is community reference data, not a hardware guarantee.
 */
object SpellFieldNotes {
    private const val CANON = "https://www.harrypotter.com/"
    private const val FACT = CANON + "fact-file/spells/"
    private const val FEATURES = CANON + "features/"
    private const val GUIDE = FEATURES + "your-guide-to-the-best-spells-in-harry-potter"
    private const val LESSER = FEATURES + "a-handy-guide-to-the-lesser-known-spells-in-the-wizarding-world"
    private const val ARMY = FEATURES + "the-most-important-spells-harry-taught-da"
    private const val PRONUNCIATION = FEATURES + "the-trickiest-harry-potter-pronunciations"
    private const val FIRST_YEAR = FEATURES + "magical-spells-we-first-learned-in-philosophers-stone"
    private const val SUPPORT = "https://checkout.harrypottermagiccasterwand.com/pages/"
    private const val LIGHTS = SUPPORT + "cast-smart-light-spells"
    private const val DEVICES = SUPPORT + "how-to-connect-muggle-devices"
    private const val CASTING = SUPPORT + "cast-spells-with-the-magic-caster-wand"

    const val COMMUNITY_DUEL_TAG_SOURCE =
        "https://github.com/Blues-Hailfire/OpenCaster/blob/ccb6449835f15a1206e4352e041cc2051ffcc3fb/media/spellbook.json"

    // The manifest's factual Dueling tags, not an official complete roster. An absent tag
    // does not mean a spell was unavailable in original duels.
    val communityDuelTags: Set<String> = setOf(
        "Brachiabindo", "Confringo", "Expelliarmus", "Expulso", "Fulgari", "Incarcerous",
        "Pestis Incendium", "Petrificus Totalus", "Piertotum Locomotor", "Protego",
        "Reducto", "Stupefy", "The Force Spell"
    )
    private val duelKeys = communityDuelTags.map(SpellNames::key).toSet()
    fun isCommunityDuelTagged(name: String): Boolean = SpellNames.key(name) in duelKeys

    private fun note(
        name: String,
        overview: String,
        source: String,
        pronunciation: String? = null,
        notable: String? = null,
        device: String? = null,
        otherSources: List<String> = emptyList()
    ): Pair<String, SpellFieldNote> {
        val entry = requireNotNull(SpellCatalog.find(name))
        return SpellNames.key(entry.name) to SpellFieldNote(
            pronunciation = pronunciation,
            overview = overview,
            notableUse = notable,
            originalDeviceUse = device,
            referenceUnlockLevel = entry.referenceLevel,
            communityGestureReferenceAvailable = entry.gestureReferenceAvailable,
            sourceUrls = (listOf(source) + otherSources).distinct()
        )
    }

    private val notes = mapOf(
        note("Colovaria", "Changes the color of its target.", LESSER,
            pronunciation = "koh-loh-VAIR-ee-uh",
            notable = "In Order of the Phoenix, the Charms O.W.L. includes turning a rat orange.",
            device = "Changes the color of linked smart lights.", otherSources = listOf(LIGHTS)),
        note("Expelliarmus", "Knocks a wand out of an opponent’s grip rather than stunning them.",
            FEATURES + "expelliarmus-exploring-harry-potters-signature-spell",
            pronunciation = "eks-pel-ee-AR-mus",
            notable = "Harry disarms Snape in the Shrieking Shack in Prisoner of Azkaban."),
        note("Finite", "Ends minor magical effects; it is not a cure for every curse.",
            FACT + "the-general-counter-spell", pronunciation = "fih-NEE-tay",
            device = "Switches off an enabled Philips Hue smart plug.", otherSources = listOf(LIGHTS)),
        note("Lumos", "Lights the tip of the wand so you can see in the dark.",
            FACT + "the-wand-lighting-charm", pronunciation = "LOO-mos",
            notable = "The first guided spell in the original wand ceremony.",
            device = "Lights the wand tip and switches on paired smart lights.",
            otherSources = listOf(CASTING, LIGHTS, SUPPORT + "set-up-your-magic-caster-wand")),
        note("Lumos Maxima", "A stronger burst of wand light than ordinary Lumos.",
            CANON + "news/fantastic-beasts-trailer-and-review", pronunciation = "LOO-mos MAK-sih-muh",
            notable = "Newt casts it in the first Fantastic Beasts trailer.",
            device = "Lights more of the wand than Lumos and turns on linked smart lights.",
            otherSources = listOf(LIGHTS, CASTING)),
        note("Nox", "Puts out the light at the end of the wand.", FACT + "the-wand-extinguishing-charm",
            pronunciation = "NOKS",
            notable = "In Prisoner of Azkaban, Harry and Hermione darken their wands as they approach the Shrieking Shack.",
            device = "Turns off a connected smart light or the wand tip.", otherSources = listOf(LIGHTS)),
        note("Petrificus Totalus", "Temporarily locks a person’s body in place, leaving their eyes free to move.",
            FACT + "the-full-body-bind", pronunciation = "peh-TRIF-ih-kus toh-TAH-lus",
            notable = "Hermione uses it on Neville when he tries to stop the trio leaving Gryffindor Tower.",
            otherSources = listOf(FIRST_YEAR)),
        note("Stupefy", "Stuns a target into unconsciousness; a Shield Charm can deflect it.", ARMY,
            pronunciation = "STOO-pih-fy",
            notable = "Harry teaches Dumbledore’s Army how to stun and defend against the spell."),
        note("Meteolojinx", "A storm-themed entry in the original Magic Caster spellbook.", DEVICES,
            device = "Plays a thunderstorm on the original TV companion."),
        note("Expecto Patronum", "Summons a protective Patronus to drive away Dementors.",
            FACT + "the-patronus-charm", pronunciation = "eks-PEK-toh puh-TROH-num",
            notable = "Harry's stag drives off the Dementors by the lake in Prisoner of Azkaban.",
            device = "Shows an animation of your selected Patronus on the original TV companion.",
            otherSources = listOf(PRONUNCIATION, DEVICES)),
        note("Incendio", "Conjures fire.", FEATURES + "useful-spells-it-would-be-nice-to-have-for-winter",
            pronunciation = "in-SEN-dee-oh",
            device = "Plays a fireplace animation on the original TV companion.", otherSources = listOf(DEVICES)),
        note("Locomotor", "Makes a named object move, a useful trick for a heavy load.",
            FACT + "the-locomotion-charm",
            notable = "Tonks uses the charm to help move Harry’s school trunk in Order of the Phoenix.",
            device = "Switches on an enabled Philips Hue smart plug.", otherSources = listOf(LIGHTS)),
        note("Orchideous", "Conjures a bouquet from the wand.", LESSER,
            notable = "Ollivander uses it during the wand inspection in Goblet of Fire.",
            device = "Pulses linked smart lights through different colors.", otherSources = listOf(LIGHTS)),
        note("Scourgify", "A household charm for cleaning a surface or object.",
            FEATURES + "what-is-the-most-underrated-spell-in-the-wizarding-world-the-debate",
            device = "Returns linked colored lights to white.", otherSources = listOf(LIGHTS)),
        note("Ventus", "A red-light effect in the original Magic Caster spellbook.", LIGHTS,
            device = "Turns linked smart lights red."),
        note("Accio", "Calls an object to the caster, even across a distance.", FACT + "the-summoning-charm",
            pronunciation = "AH-kee-oh",
            notable = "Harry summons his broom to face the dragon in the first Triwizard task.",
            otherSources = listOf(PRONUNCIATION, GUIDE)),
        note("Aberto", "An opening charm for doors and other objects.", LESSER,
            notable = "Queenie uses it at MACUSA in Fantastic Beasts and Where to Find Them."),
        note("Aguamenti", "Creates a stream of water from the wand.", FACT + "the-water-conjuring-charm"),
        note("Alohomora", "Opens a lock, though not every magically protected door will yield.", GUIDE,
            notable = "Hermione opens the door to Fluffy’s corridor while avoiding Filch in Philosopher’s Stone.",
            otherSources = listOf(FIRST_YEAR)),
        note("Arania Exumai", "Drives away spiders, including the giant Acromantulas.",
            FACT + "the-spider-banishing-charm",
            notable = "Harry uses it when an Acromantula grabs Ron in the Chamber of Secrets film."),
        note("Ascendio", "Propels the caster upward, even when starting underwater.", FACT + "the-ascension-charm",
            notable = "Harry uses it to reach the surface during the second Triwizard task in the film."),
        note("Bombarda", "Blasts through an obstruction with a noisy burst of magic.",
            FACT + "the-bombardment-spell"),
        note("Colloportus", "Magically locks a door; Alohomora can undo it.", FACT + "the-locking-charm"),
        note("Confringo", "Makes the target explode; nearby objects can be caught in the blast.",
            FACT + "the-blasting-curse"),
        note("Confundo", "Confuses a target’s judgment and can fool some enchanted objects.",
            FACT + "the-confundus-charm"),
        note("Immobulus", "Stops a target’s movement.", FACT + "the-freezing-charm"),
        note("Impedimenta", "Slows or stalls an attacker, buying time to get away.", FACT + "the-impediment-jinx"),
        note("Piertotum Locomotor", "Animates statues or armor so they can move.",
            FACT + "the-animation-charm",
            notable = "McGonagall calls Hogwarts’ statues and armor to defend the castle."),
        note("Protego", "Raises a magical shield that can repel or weaken an incoming spell.",
            FACT + "the-shield-charm"),
        note("Reducto", "Breaks a solid object into pieces.", FACT + "the-reductor-curse",
            notable = "Dumbledore’s Army shatters shelves in the Hall of Prophecy."),
        note("Reparo", "Mends broken objects, but fixing a magical object’s shell does not necessarily restore its magic.",
            FACT + "the-mending-charm"),
        note("Riddikulus", "Makes a Boggart’s frightening shape look absurd.", PRONUNCIATION,
            pronunciation = "rih-DIH-kuh-lus"),
        note("Wingardium Leviosa", "Lifts an object into the air.", FACT + "the-levitation-charm",
            pronunciation = "win-GAR-dee-um lev-ee-OH-suh",
            notable = "Hermione levitates her feather in Professor Flitwick’s first-year Charms lesson.",
            otherSources = listOf(FIRST_YEAR))
    )

    fun find(name: String): SpellFieldNote? = notes[SpellNames.key(name)]
}
