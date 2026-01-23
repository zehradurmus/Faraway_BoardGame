package entity
import kotlinx.serialization.Serializable

/**
 * Represents the card used in the game.
 *
 * @property id the unique number of the card
 * @property sanctuary true if the card is a sanctuary
 * @property biome the biome of the card
 * @property time the time of the card
 * @property wonders the wonders on the card
 * @property clue true if the card gives a clue
 * @property quest an optional quest on the card or null if there is no quest
 */
@Serializable
data class Card(
    val id: Int,
    val sanctuary: Boolean,
    val biome: Biome,
    val time: Time,
    val wonders: Wonders,
    val clue: Boolean,
    val quest: Quest?
)