package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class MediaFilenameTest {
 @Test fun audio(){assertEquals(MediaAssociation("Lumos",SpellMediaKind.AUDIO),MediaFilename.match("sfx_lumos_cast_01.mp3"))}
 @Test fun longer(){assertEquals(MediaAssociation("Lumos Maxima",SpellMediaKind.AUDIO),MediaFilename.match("sfx_lumos_maxima_cast_05.mp3"))}
 @Test fun video(){assertEquals(MediaAssociation("Wingardium Leviosa",SpellMediaKind.VIDEO),MediaFilename.match("wingardium_leviosa_video_payoff.mp4"))}
 @Test fun unknown(){assertNull(MediaFilename.match("sfx_unknown_cast_01.mp3"))}
 @Test fun special(){assertNull(MediaFilename.match("spellcasting_mishap_1.mp4"))}
 @Test fun wrongExtension(){assertNull(MediaFilename.match("sfx_lumos_cast_01.exe"))}
}
