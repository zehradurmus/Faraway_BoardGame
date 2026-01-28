package entity
import kotlinx.serialization.Serializable

/**
 * Represents a player in the game.
 *
 * @property name name of the player
 * @property points current points of the player
 * @property isHost true if the player is the host
 * @property isBot true if the player is a bot
 * @property id unique id of the player
 * @property playedRegion the region card played by the player
 */
@Serializable
open class Player (val name : String, val type: PlayerType, var points:Int = 0, val isHost: Boolean = false,
                   val isBot: Boolean = false , val id: Int = -1, var playedRegion: Card?){

    /** Cards in the player hand. */
    var handCards : MutableList<Card> = mutableListOf()

    /** Region cards owned by the player. */
    var playerRegionCards : MutableList<Card> = mutableListOf()

    /** Sanctuary cards owned by the player. */
    var playerSanctuaryCards : MutableList<Card> = mutableListOf()

    /** Sanctuary cards the player can choose from. */
    var selectableSanctuaryCards : MutableList<Card> = mutableListOf()

    /** Hand cards for advanced mode. */
    var advancedHandCards : MutableList<Card> = mutableListOf()

    /** Stores the score values of the cards. */
    var cardsScore: MutableList<Int> = mutableListOf()
}