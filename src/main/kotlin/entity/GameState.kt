package entity
import kotlinx.serialization.Serializable

/**
 * Stores the full state of the game.
 *
 * @property currentPlayer index of the current player
 * @property round current round number
 * @property isOnline true if the game is online
 * @property simSpeed speed of the game simulation
 * @property random true if random mode is active
 * @property advanced true if mode is advanced
 */
@Serializable
data class GameState(var currentPlayer: Int, var round: Int, val isOnline: Boolean, var simSpeed: Long,
                     var random: Boolean, var advanced: Boolean) {

    /** Stack of region cards. */
    var regionCardsStack: MutableList<Card> = mutableListOf()

    /** Discard pile for used cards. */
    var discardPile: MutableList<Card> = mutableListOf()

    /** Stack of sanctuary cards. */
    var sanctuaryCardsStack: MutableList<Card> = mutableListOf()

    /** Cards that are placed in new regions. */
    var newRegionsField: MutableList<Card> = mutableListOf()

    /** List of all players in the game. */
    var playerList : MutableList<Player> = mutableListOf()

    /** Current phase of the game. */
    var currentPhase : Phase = Phase.NONE
    var winner: String = ""


    /**
     * Checks if this object is the same instance as another one.
     *
     * Used for better readability in tests.
     */
    fun isTheSameAs(other: Any?): Boolean
        = (other is GameState) && (this === other)
}