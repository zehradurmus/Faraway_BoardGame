package entity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents the type of a quest.
 */
@Serializable
enum class QuestType {
    @SerialName("clue")
    CLUE,

    @SerialName("night")
    NIGHT,

    @SerialName("wonders_animal")
    WONDERS_ANIMAL,

    @SerialName("wonders_mineral")
    WONDERS_MINERAL,

    @SerialName("wonders_plant")
    WONDERS_PLANT,

    @SerialName("biome_blue")
    BIOME_BLUE,

    @SerialName("biome_green")
    BIOME_GREEN,

    @SerialName("biome_yellow")
    BIOME_YELLOW,

    @SerialName("biome_red")
    BIOME_RED,

    @SerialName("biome_all")
    BIOME_ALL
}
