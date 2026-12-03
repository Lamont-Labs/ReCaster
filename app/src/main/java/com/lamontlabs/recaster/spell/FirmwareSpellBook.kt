package com.lamontlabs.recaster.spell

import android.content.Context

/**
 * Remembers spell names actually emitted by the wand firmware.
 * This is deliberately separate from the optional local motion-template library.
 */
class FirmwareSpellBook(initialNames: Iterable<String> = emptyList()) {
    private val observed = linkedSetOf<String>()

    init {
        initialNames.forEach(::observe)
    }

    fun observe(rawName: String): Boolean {
        val cleaned = SpellNames.display(rawName)
        if (cleaned.isBlank() || cleaned.length > 64 || cleaned.any { it.isISOControl() }) return false

        val name = SpellCatalog.find(cleaned)?.name ?: cleaned
        if (name in observed || observed.size >= MAX_OBSERVED_SPELLS) return false
        return observed.add(name)
    }

    fun names(): List<String> = observed.sorted()

    companion object {
        const val MAX_OBSERVED_SPELLS = 32
    }
}

class LocalFirmwareSpellStore(
    context: Context,
    preferencesName: String = "firmware_spell_book_v1"
) {
    private val preferences = context.applicationContext
        .getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
    private var book = FirmwareSpellBook(
        preferences.getStringSet(KEY_OBSERVED, emptySet()).orEmpty().toList()
    )

    fun names(): List<String> = book.names()

    @Synchronized
    fun bindTo(deviceIdentity: String?): Boolean {
        if (deviceIdentity.isNullOrBlank() || preferences.getString(KEY_DEVICE, null) == deviceIdentity) return false
        preferences.edit().clear().putString(KEY_DEVICE, deviceIdentity).apply()
        book = FirmwareSpellBook()
        return true
    }

    @Synchronized
    fun observe(name: String): Boolean {
        if (!book.observe(name)) return false
        preferences.edit().putStringSet(KEY_OBSERVED, book.names().toSet()).apply()
        return true
    }

    private companion object {
        const val KEY_DEVICE = "device_identity"
        const val KEY_OBSERVED = "names"
    }
}

object PhysicalSpellPool {
    fun available(firmwareObserved: Iterable<String>): List<String> =
        firmwareObserved.filter { it.isNotBlank() }.distinct().sorted()

    fun shared(firstWand: Iterable<String>, secondWand: Iterable<String>): List<String> {
        val secondByKey = secondWand.associateBy(SpellNames::key)
        return firstWand
            .filter { it.isNotBlank() && SpellNames.key(it) in secondByKey }
            .distinct()
            .sorted()
    }
}
