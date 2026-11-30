package com.lamontlabs.recaster.spell
import com.lamontlabs.recaster.ble.EffectEncoder
import org.junit.Assert.*
import org.junit.Test
class SpellCatalogTest {
 @Test fun uniqueNames(){assertEquals(SpellCatalog.entries.size,SpellCatalog.entries.map{it.name.lowercase()}.distinct().size)}
 @Test fun lookup(){assertEquals("Lumos",SpellCatalog.find(" lumos ")?.name);assertNull(SpellCatalog.find("unknown"))}
 @Test fun validEffects(){SpellCatalog.entries.forEach{assertTrue(EffectEncoder.frames(it.effects).isNotEmpty())}}
 @Test fun provenance(){assertTrue(SpellCatalog.entries.none{it.gestureVerified})}
}
