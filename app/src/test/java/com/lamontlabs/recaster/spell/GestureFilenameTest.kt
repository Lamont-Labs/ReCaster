package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class GestureFilenameTest{
 @Test fun simple(){assertEquals("Lumos",GestureFilename.match("Lumos.svg"))}
 @Test fun compound(){assertEquals("Wingardium Leviosa",GestureFilename.match("wingardium_leviosa.SVG"))}
 @Test fun distinct(){assertEquals("Lumos Maxima",GestureFilename.match("lumos-maxima.svg"))}
 @Test fun unknown(){assertNull(GestureFilename.match("unknown.svg"))}
 @Test fun traversal(){assertNull(GestureFilename.match("../Lumos.svg"))}
 @Test fun extension(){assertNull(GestureFilename.match("Lumos.svg.txt"))}
}
