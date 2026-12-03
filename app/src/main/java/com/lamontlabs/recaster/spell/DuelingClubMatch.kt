package com.lamontlabs.recaster.spell

import com.lamontlabs.recaster.ble.WandPlayer

data class DuelingClubMatch(
    val roundsPlayed: Int = 0,
    val playerOneWins: Int = 0,
    val playerTwoWins: Int = 0
) {
    init {
        require(roundsPlayed in 0..ROUNDS)
        require(playerOneWins >= 0 && playerTwoWins >= 0)
        require(playerOneWins + playerTwoWins <= roundsPlayed)
        require(playerOneWins <= ROUNDS && playerTwoWins <= ROUNDS)
    }

    val finished: Boolean
        get() = roundsPlayed == ROUNDS

    val trophyWinner: WandPlayer?
        get() = when {
            !finished -> null
            playerOneWins > playerTwoWins -> WandPlayer.ONE
            playerTwoWins > playerOneWins -> WandPlayer.TWO
            else -> null
        }

    fun recordRound(winner: WandPlayer?): DuelingClubMatch {
        if (finished) return this
        return copy(
            roundsPlayed = roundsPlayed + 1,
            playerOneWins = playerOneWins + if (winner == WandPlayer.ONE) 1 else 0,
            playerTwoWins = playerTwoWins + if (winner == WandPlayer.TWO) 1 else 0
        )
    }

    companion object {
        const val ROUNDS = 3
    }
}
