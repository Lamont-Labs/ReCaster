package com.lamontlabs.recaster.spell

import java.util.Locale

/** Each canonical catalog entry has its own bundled, offline painted scene. */
internal object PatronusPortraits {
    fun path(form: SpiritForm): String = "patronus/" +
        form.name.lowercase(Locale.ROOT).replace(' ', '_') + ".webp"
}
