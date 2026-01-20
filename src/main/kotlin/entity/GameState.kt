package entity
import kotlinx.serialization.Serializable

@Serializable
data class GameState(var currentPlayer: Int, var round: Int, val isOnline: Boolean, var simSpeed: Int, var random: Boolean, var advanced: Boolean) {
    var regionCardsStack: MutableList<Card> = mutableListOf()
    var discardPile: MutableList<Card> = mutableListOf()
    var sanctuaryCardsStack: MutableList<Card> = mutableListOf()
    var newRegionsField: MutableList<Card> = mutableListOf()
    var playerList : MutableList<Player> = mutableListOf()
    var currentPhase : Phase = Phase.NOT_DEFINED

    // For better readability in Tests
    fun isTheSameAs(other: Any?): Boolean
        = (other is GameState) && (this === other)
}