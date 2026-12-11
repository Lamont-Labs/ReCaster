package com.lamontlabs.recaster.spell

/** The profile shows the saved selection, never a random preview of a different guardian. */
internal sealed interface WizardPatronusArtwork {
    data class Portrait(val form: SpiritForm) : WizardPatronusArtwork
    data class Imported(val name: String) : WizardPatronusArtwork

    companion object {
        fun select(preference: String, importedNames: List<String>): WizardPatronusArtwork? {
            val key = PatronusMedia.key(preference)
            if (key.isEmpty() || key == "random") return null
            SpiritFormCatalog.find(preference)?.let { return Portrait(it) }
            return importedNames.firstOrNull { PatronusMedia.key(it) == key }?.let(::Imported)
        }
    }
}
