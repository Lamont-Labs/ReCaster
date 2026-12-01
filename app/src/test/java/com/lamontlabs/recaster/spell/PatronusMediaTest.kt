package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class PatronusMediaTest{
 @Test fun guardian(){assertEquals("snowy owl",PatronusMedia.guardian("sfx_patronus_snowy_owl.mp4"))}
 @Test fun selection(){assertEquals("snowy owl",PatronusMedia.select("Snowy-Owl",listOf("owl","snowy owl")))}
 @Test fun noFallback(){assertNull(PatronusMedia.select("stag",listOf("doe")))}
 @Test fun invalid(){assertNull(PatronusMedia.guardian("sfx_patronus_../owl.mp4"));assertNull(PatronusMedia.guardian("sfx_patronus_owl.exe"))}
}
