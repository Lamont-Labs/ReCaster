package com.lamontlabs.recaster.spell

enum class SpiritFormKind { QUADRUPED, BIRD, AQUATIC, REPTILE, INSECT }

data class SpiritForm(val name: String, val kind: SpiritFormKind)

object SpiritFormCatalog {
    private fun forms(kind: SpiritFormKind, vararg names: String) = names.map { SpiritForm(it, kind) }

    val all: List<SpiritForm> = listOf(
        *forms(SpiritFormKind.QUADRUPED,
            "Wolf", "Fox", "Red Fox", "Arctic Fox", "Coyote", "Dingo", "Jackal",
            "Brown Bear", "Polar Bear", "Black Bear", "Panda", "Raccoon", "Badger",
            "Otter", "Beaver", "Skunk", "Hare", "Rabbit", "Squirrel", "Lynx",
            "Bobcat", "Lion", "Tiger", "Leopard", "Cheetah", "Snow Leopard",
            "House Cat", "Dog", "Deer", "Elk", "Moose", "Reindeer", "Bison",
            "Horse", "Zebra", "Giraffe", "Elephant", "Rhinoceros", "Hippopotamus",
            "Kangaroo", "Koala", "Wombat", "Hedgehog", "Bat"
        ).toTypedArray(),
        *forms(SpiritFormKind.BIRD,
            "Eagle", "Falcon", "Hawk", "Owl", "Raven", "Crow", "Swan", "Heron",
            "Crane", "Kingfisher", "Albatross", "Penguin", "Parrot"
        ).toTypedArray(),
        *forms(SpiritFormKind.AQUATIC,
            "Dolphin", "Orca", "Humpback Whale", "Seal", "Sea Lion", "Shark",
            "Sea Turtle", "Stingray", "Octopus", "Seahorse", "Salmon"
        ).toTypedArray(),
        *forms(SpiritFormKind.REPTILE, "Crocodile", "Chameleon", "Tortoise", "Frog").toTypedArray(),
        *forms(SpiritFormKind.INSECT, "Dragonfly", "Butterfly", "Moth").toTypedArray()
    )

    init {
        require(all.size >= 70)
        require(all.map { it.name.lowercase() }.distinct().size == all.size)
    }

    fun find(name: String): SpiritForm? = all.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
}
