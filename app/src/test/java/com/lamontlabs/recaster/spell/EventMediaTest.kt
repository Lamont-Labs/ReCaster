package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class EventMediaTest{
 @Test fun mishap(){assertEquals(MagicEvent.MISHAP,EventMedia.match("spellcasting_mishap_2.mp4"))}
 @Test fun celebration(){assertEquals(MagicEvent.CELEBRATION,EventMedia.match("payoff_maxlevel.mp4"))}
 @Test fun intro(){assertEquals(MagicEvent.DUEL_INTRO,EventMedia.match("tutorial_end_transition.mp4"))}
 @Test fun awake(){assertEquals(MagicEvent.WAND_AWAKE,EventMedia.match("sfx_wandawake_long.mp3"))}
 @Test fun movement(){assertEquals(MagicEvent.WAND_MOVEMENT,EventMedia.match("sfx_wandmovement_generalloop.mp3"))}
 @Test fun house(){assertEquals(MagicEvent.HOUSE_RAVENCLAW,EventMedia.match("ui_choose_house_ravenclaw.mp3"))}
 @Test fun invalid(){assertNull(EventMedia.match("../payoff_maxlevel.mp4"))}
}
