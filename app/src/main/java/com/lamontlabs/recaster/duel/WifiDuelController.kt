package com.lamontlabs.recaster.duel

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lamontlabs.recaster.spell.SpellCatalog
import com.lamontlabs.recaster.spell.SpellNames
import java.net.Inet4Address
import java.net.Socket

internal enum class WifiPhase { IDLE, WAITING, REQUEST, LOBBY, ROUND, BETWEEN, FINISHED }
internal data class WifiDuelView(
    val phase: WifiPhase = WifiPhase.IDLE, val side: DuelSide? = null,
    val invite: String = "", val status: String = "", val scores: WifiScores = WifiScores(),
    val round: WifiRound? = null
)

internal fun spellIndex(name: String): Int? =
    SpellCatalog.entries.indexOfFirst { SpellNames.key(it.name) == SpellNames.key(name) }.takeIf { it >= 0 }

/** Guests describe locally observed capability; the host also applies its Spellbook gates. */
internal fun duelSpellPool(observed: Collection<String>, allowed: Collection<String>? = null): Set<Int> {
    val recognized = observed.mapNotNull(::spellIndex).toSet()
    return if (allowed == null) recognized else recognized.intersect(allowed.mapNotNull(::spellIndex).toSet())
}

internal class DuelLearningCredit {
    private var lastRound: Int = 0

    fun award(round: WifiRound, spell: Int, now: Long): Boolean {
        if (round.number <= lastRound || !round.accepts(round.number, spell, now)) return false
        lastRound = round.number
        return true
    }

    fun reset() { lastRound = 0 }
}

internal class WifiDuelController(
    private val main: Handler = Handler(Looper.getMainLooper()),
    private val now: () -> Long = SystemClock::elapsedRealtime
) {
    var view by mutableStateOf(WifiDuelView())
        private set

    private var link: DuelLink? = null
    private var generation = 0
    private var homePool: Set<Int>? = null
    private var remotePool: Set<Int>? = null
    private var shared: List<Int> = emptyList()
    private val learningCredit = DuelLearningCredit()
    private var timer: Runnable? = null

    val underway: Boolean get() = view.phase == WifiPhase.ROUND || view.phase == WifiPhase.BETWEEN

    fun host(ip: Inet4Address, prefix: Int) {
        connect(DuelSide.HOST).host(ip, prefix)
    }

    fun join(invite: DuelInvite, socket: () -> Socket) {
        connect(DuelSide.GUEST).join(invite, socket)
    }

    private fun connect(side: DuelSide): DuelLink {
        close()
        view = WifiDuelView(
            phase = WifiPhase.WAITING, side = side,
            status = if (side == DuelSide.HOST) "Opening a private Wi-Fi lobby…" else "Connecting to your friend…"
        )
        val session = generation
        fun post(action: () -> Unit) = main.post { if (session == generation) action() }
        return DuelLink(
            onInvite = { invite -> post { view = view.copy(invite = invite.encode(), status = "Waiting for a challenger…") } },
            onConnected = { post {
                view = view.copy(phase = WifiPhase.REQUEST, invite = "",
                    status = if (side == DuelSide.HOST) "Your friend is ready to join." else "Waiting for the host to accept…")
            } },
            onPayload = { payload -> post {
                try { receive(payload) } catch (_: IllegalArgumentException) { close("The duel link sent an invalid message.") }
            } },
            onClosed = { post { close("Wi-Fi duel ended. Check the invite and that both phones are on the same Wi-Fi.") } }
        ).also { link = it }
    }

    fun accept() {
        if (view.side != DuelSide.HOST || view.phase != WifiPhase.REQUEST) return
        link?.send("A")
        view = view.copy(phase = WifiPhase.LOBBY, status = "Both players choose I’m ready.")
    }

    fun ready(observed: Collection<String>, hostSpellbook: Collection<String>? = null) {
        if (view.phase != WifiPhase.LOBBY) return
        val available = duelSpellPool(observed, hostSpellbook.takeIf { view.side == DuelSide.HOST })
        if (available.isEmpty()) {
            view = view.copy(status = if (view.side == DuelSide.HOST && hostSpellbook != null)
                "Cast an unlocked Spellbook spell on your paired wand before getting ready."
            else "Cast a familiar spell with your paired wand before getting ready.")
            return
        }
        homePool = available
        if (view.side == DuelSide.GUEST) {
            link?.send("Y," + available.sorted().joinToString(","))
            view = view.copy(status = "You’re ready. Waiting for the host.")
        } else {
            view = view.copy(status = "You’re ready. Waiting for your friend.")
            maybeStart()
        }
    }

    private fun maybeStart() {
        if (view.side != DuelSide.HOST || view.phase != WifiPhase.LOBBY) return
        val local = homePool ?: return
        val peer = remotePool ?: return
        shared = local.intersect(peer).shuffled()
        if (shared.isEmpty()) {
            view = view.copy(status = "No learned spells overlap. Both players can cast the same spell, then tap I’m ready again.")
            link?.send("N")
            return
        }
        nextRound()
    }

    private fun nextRound() {
        if (view.side != DuelSide.HOST || view.scores.finished || shared.isEmpty()) return
        val number = view.scores.rounds + 1
        val spell = shared[(number - 1) % shared.size]
        link?.send("G,$number,$spell")
        startRound(number, spell)
        schedule(COUNTDOWN + WINDOW) { if (view.round?.number == number) resolve(null) }
    }

    private fun startRound(number: Int, spell: Int) {
        require(number == view.scores.rounds + 1 && spell in SpellCatalog.entries.indices)
        val opens = now() + COUNTDOWN
        view = view.copy(phase = WifiPhase.ROUND, round = WifiRound(number, spell, opens, opens + WINDOW), status = "")
    }

    /**
     * Called only for hardware-recognized primary-wand events.
     * Returns whether the local cast was correct and in-window, once per round.
     * This is learning credit, not confirmation of winning the network race.
     */
    fun castFromWand(name: String): Boolean {
        val round = view.round ?: return false
        if (view.phase != WifiPhase.ROUND) return false
        val side = view.side ?: return false
        val spell = spellIndex(name) ?: return false
        if (!learningCredit.award(round, spell, now())) return false
        if (side == DuelSide.HOST) {
            resolve(DuelSide.HOST)
        } else {
            link?.send("C,${round.number},$spell")
            view = view.copy(status = "Cast sent to the host.")
        }
        return true
    }

    private fun resolve(winner: DuelSide?) {
        if (view.side != DuelSide.HOST || view.phase != WifiPhase.ROUND) return
        val scores = view.scores.record(winner)
        val result = when (winner) { DuelSide.HOST -> 1; DuelSide.GUEST -> 2; null -> 0 }
        link?.send("R,${scores.rounds},${scores.host},${scores.guest},$result")
        finishRound(scores, winner)
        if (!scores.finished) schedule(2200) { if (view.phase == WifiPhase.BETWEEN) nextRound() }
    }

    private fun finishRound(scores: WifiScores, roundWinner: DuelSide?) {
        val result = if (scores.finished) when (scores.winner) {
            null -> "Five rounds complete. Neither player reached three wins."
            view.side -> "You won the duel!"
            else -> "Your friend won the duel."
        } else when (roundWinner) {
            null -> "No spell won this round."
            view.side -> "You won the round."
            else -> "Your friend won the round."
        }
        view = view.copy(
            phase = if (scores.finished) WifiPhase.FINISHED else WifiPhase.BETWEEN,
            scores = scores, round = null, status = result
        )
    }

    fun rematch() {
        if (view.side != DuelSide.HOST || view.phase != WifiPhase.FINISHED) return
        link?.send("M")
        resetRoundState()
    }

    private fun resetRoundState() {
        homePool = null; remotePool = null; shared = emptyList(); learningCredit.reset()
        view = view.copy(phase = WifiPhase.LOBBY, scores = WifiScores(), round = null, status = "Both players choose I’m ready.")
    }

    private fun receive(payload: String) {
        val p = payload.split(',')
        val side = view.side ?: return
        fun number(i: Int) = requireNotNull(p.getOrNull(i)?.toIntOrNull())
        when (p.first()) {
            "A" -> {
                require(p.size == 1 && side == DuelSide.GUEST && view.phase == WifiPhase.REQUEST)
                resetRoundState()
            }
            "Y" -> {
                require(side == DuelSide.HOST && p.size in 2..(1 + SpellCatalog.entries.size))
                // A duplicate ready pressed just before a round starts is harmless.
                if (view.phase != WifiPhase.LOBBY) return
                remotePool = p.drop(1).map {
                    requireNotNull(it.toIntOrNull()).also { n -> require(n in SpellCatalog.entries.indices) }
                }.toSet()
                maybeStart()
            }
            "N" -> {
                require(p.size == 1 && side == DuelSide.GUEST && view.phase == WifiPhase.LOBBY)
                view = view.copy(status = "No learned spells overlap. Cast the same spell as your friend and try I’m ready again.")
            }
            "G" -> {
                require(p.size == 3 && side == DuelSide.GUEST && view.phase in setOf(WifiPhase.LOBBY, WifiPhase.BETWEEN))
                val spell = number(2)
                require(homePool?.contains(spell) == true)
                startRound(number(1), spell)
            }
            "C" -> {
                require(p.size == 3 && side == DuelSide.HOST)
                if (view.phase == WifiPhase.ROUND && view.round?.accepts(number(1), number(2), now()) == true) {
                    resolve(DuelSide.GUEST)
                }
            }
            "R" -> {
                require(p.size == 5 && side == DuelSide.GUEST && view.phase == WifiPhase.ROUND)
                val winner = when (number(4)) { 0 -> null; 1 -> DuelSide.HOST; 2 -> DuelSide.GUEST; else -> errorWire() }
                val expected = view.scores.record(winner)
                require(expected == WifiScores(number(1), number(2), number(3)))
                finishRound(expected, winner)
            }
            "M" -> {
                require(p.size == 1 && side == DuelSide.GUEST && view.phase == WifiPhase.FINISHED)
                resetRoundState()
            }
            else -> errorWire()
        }
    }

    private fun errorWire(): Nothing = throw IllegalArgumentException("Unknown duel command")

    private fun schedule(delay: Long, action: () -> Unit) {
        timer?.let(main::removeCallbacks)
        val created = generation
        timer = Runnable { if (created == generation) action() }.also { main.postDelayed(it, delay) }
    }

    fun close(message: String = "") {
        generation++
        timer?.let(main::removeCallbacks); timer = null
        link?.close(); link = null
        homePool = null; remotePool = null; shared = emptyList(); learningCredit.reset()
        view = WifiDuelView(status = message)
    }

    companion object {
        private const val COUNTDOWN = 2500L
        private const val WINDOW = 20_000L
    }
}
