package com.lamontlabs.recaster.spell
import com.lamontlabs.recaster.ble.EffectEncoder
import org.junit.Assert.*
import org.junit.Test
class SpellCatalogTest {
 @Test fun uniqueNames(){assertEquals(SpellCatalog.entries.size,SpellCatalog.entries.map{it.name.lowercase()}.distinct().size)}
 @Test fun lookup(){assertEquals("Lumos",SpellCatalog.find(" lumos ")?.name);assertNull(SpellCatalog.find("unknown"))}
 @Test fun validEffects(){SpellCatalog.entries.filter{it.effects.isNotEmpty()}.forEach{assertTrue(EffectEncoder.frames(it.effects).isNotEmpty())}}
 @Test fun inventory(){assertEquals(61,SpellCatalog.entries.size);assertEquals(52,SpellCatalog.entries.count{it.gestureReferenceAvailable});assertEquals(5,SpellCatalog.entries.count{it.effects.isNotEmpty()})}
 @Test fun provenance(){assertTrue(SpellCatalog.entries.none{it.gestureVerified})}
}
