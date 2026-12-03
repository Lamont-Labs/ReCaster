package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class SpellFeedbackTest {
 @Test fun length(){assertEquals(11025,SpellFeedback.pcm(SpellFeedback.cue("Lumos")).size)}
 @Test fun envelope(){val p=SpellFeedback.pcm(SpellFeedback.cue("Incendio"));assertEquals(0,p.first().toInt());assertEquals(0,p.last().toInt());assertTrue(p.any{it.toInt()!=0});assertTrue(p.all{it.toInt() in -7000..7000})}
 @Test fun everySpellHasItsOwnOriginalCue(){assertEquals(SpellCatalog.entries.size,SpellCatalog.entries.map{SpellFeedback.cue(it.name)}.distinct().size)}
 @Test fun unknownNamesStillGetStableIndependentCues(){assertNotEquals(SpellFeedback.cue("unknown"),SpellFeedback.cue("Aguamenti"));assertEquals(SpellFeedback.cue("unknown"),SpellFeedback.cue("UNKNOWN"))}
 @Test fun deterministic(){assertArrayEquals(SpellFeedback.pcm(SpellFeedback.cue("Nox")),SpellFeedback.pcm(SpellFeedback.cue("Nox")))}
 @Test(expected=IllegalArgumentException::class) fun invalid(){SpellFeedback.pcm(FeedbackCue(0,440.0,880.0,3000))}
}
