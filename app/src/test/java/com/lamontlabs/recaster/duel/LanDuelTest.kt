package com.lamontlabs.recaster.duel

import org.junit.Assert.*
import org.junit.Test
import java.net.Inet4Address
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class LanDuelTest {
    private fun ip(value: String) = InetAddress.getByName(value) as Inet4Address

    @Test fun inviteRoundTripsAndRejectsPublicOrMalformedEndpoints() {
        val original = DuelInvite.create(ip("192.168.4.10"), 37313)
        val decoded = DuelInvite.parse(original.encode())!!
        assertEquals(original.address, decoded.address)
        assertEquals(original.port, decoded.port)
        assertArrayEquals(original.key(), decoded.key())
        assertNull(DuelInvite.parse(original.encode().replace("192.168.4.10", "8.8.8.8")))
        assertNull(DuelInvite.parse(original.encode().replace("192.168.4.10", "localhost")))
        assertNull(DuelInvite.parse(original.encode().replace("37313", "70000")))
        assertFalse(original.toString().contains(original.encode()))
        assertTrue(sameWifiSubnet(ip("192.168.4.10"), ip("192.168.4.200"), 24))
        assertFalse(sameWifiSubnet(ip("192.168.4.10"), ip("192.168.5.10"), 24))
        assertTrue(sameWifiSubnet(ip("192.168.5.100"), ip("192.168.5.126"), 25))
        assertFalse(sameWifiSubnet(ip("192.168.5.100"), ip("192.168.5.127"), 32))
    }

    @Test fun originalDuelEndsAtFirstThreeWinsOrFiveRounds() {
        val host = WifiScores().record(DuelSide.HOST).record(DuelSide.GUEST)
            .record(DuelSide.HOST).record(DuelSide.HOST)
        assertTrue(host.finished)
        assertEquals(DuelSide.HOST, host.winner)
        assertEquals(4, host.rounds)
        assertEquals(host, host.record(DuelSide.GUEST))
        val guest = WifiScores().record(DuelSide.GUEST).record(DuelSide.HOST).record(DuelSide.HOST)
            .record(DuelSide.GUEST).record(DuelSide.GUEST)
        assertEquals(DuelSide.GUEST, guest.winner)
        assertEquals(5, guest.rounds)
        val timedOut = WifiScores().record(null).record(null).record(DuelSide.HOST)
            .record(null).record(DuelSide.GUEST)
        assertTrue(timedOut.finished)
        assertNull(timedOut.winner)
    }

    @Test fun roundsRejectEarlyLateWrongAndStaleCasts() {
        val round = WifiRound(number = 2, spell = 11, opensAt = 5000, closesAt = 9000)
        assertFalse(round.accepts(1, 11, 6000))
        assertFalse(round.accepts(2, 12, 6000))
        assertFalse(round.accepts(2, 11, 4999))
        assertTrue(round.accepts(2, 11, 5000))
        assertTrue(round.accepts(2, 11, 8999))
        assertFalse(round.accepts(2, 11, 9000))
    }

    @Test fun hostCandidatesMustBeObservedAndUnlocked() {
        assertEquals(setOf(spellIndex("Lumos")), duelSpellPool(
            listOf("lumos", "Nox", "unknown"), listOf("Lumos", "Accio")
        ))
        assertEquals(setOf(spellIndex("Lumos"), spellIndex("Nox")), duelSpellPool(listOf("Lumos", "Nox")))
        assertTrue(duelSpellPool(listOf("Lumos"), emptyList()).isEmpty())
    }

    @Test fun learningCreditOnlyOncePerRoundForCorrectInWindowCast() {
        val credit = DuelLearningCredit()
        val first = WifiRound(number = 1, spell = 11, opensAt = 5000, closesAt = 9000)
        assertFalse(credit.award(first, 11, 4999))
        assertFalse(credit.award(first, 12, 5000))
        assertFalse(credit.award(first, 11, 9000))
        assertTrue(credit.award(first, 11, 5000))
        assertFalse(credit.award(first, 11, 5100))
        assertTrue(credit.award(first.copy(number = 2), 11, 5100))
        assertFalse(credit.award(first, 11, 5200))
        credit.reset()
        assertTrue(credit.award(first, 11, 5200))
    }

    @Test fun authenticatedLoopbackExchangesRealReadyRoundCastAndResultFrames() {
        val executor = Executors.newSingleThreadExecutor()
        val key = ByteArray(16) { it.toByte() }
        try {
            ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { listener ->
                val host = executor.submit<Unit> {
                    listener.accept().use { socket ->
                        val wire = DuelWire.open(socket, DuelSide.HOST, key)
                        wire.send("A")
                        assertEquals("Y,7,11", wire.receive())
                        wire.send("G,1,11")
                        assertEquals("C,1,11", wire.receive())
                        wire.send("R,1,0,1,2")
                    }
                }
                Socket(InetAddress.getLoopbackAddress(), listener.localPort).use { socket ->
                    val wire = DuelWire.open(socket, DuelSide.GUEST, key)
                    assertEquals("A", wire.receive())
                    wire.send("Y,7,11")
                    assertEquals("G,1,11", wire.receive())
                    wire.send("C,1,11")
                    assertEquals("R,1,0,1,2", wire.receive())
                }
                host.get(5, TimeUnit.SECONDS)
            }
        } finally { executor.shutdownNow() }
    }

    @Test fun wrongInviteSecretIsRejectedBeforeAnyDuelCommands() {
        val executor = Executors.newSingleThreadExecutor()
        try {
            ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { listener ->
                val host = executor.submit<Unit> {
                    listener.accept().use { socket ->
                        assertThrows(IllegalArgumentException::class.java) {
                            DuelWire.open(socket, DuelSide.HOST, ByteArray(16) { 1 })
                        }
                    }
                }
                Socket(InetAddress.getLoopbackAddress(), listener.localPort).use { socket ->
                    assertThrows(java.io.EOFException::class.java) {
                        DuelWire.open(socket, DuelSide.GUEST, ByteArray(16) { 2 })
                    }
                }
                host.get(5, TimeUnit.SECONDS)
            }
        } finally { executor.shutdownNow() }
    }
}
