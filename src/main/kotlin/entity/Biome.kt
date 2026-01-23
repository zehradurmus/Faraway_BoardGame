package entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents the biome of a card.
 *
 * A biome shows the type of area the card belongs to.
 */
@Serializable
enum class Biome {
    @SerialName("blue")
    BLUE,

    @SerialName("green")
    GREEN,

    @SerialName("yellow")
    YELLOW,

    @SerialName("red")
    RED,

    @SerialName("none")
    NONE
}