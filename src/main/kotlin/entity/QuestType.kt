package entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class QuestType {

    @SerialName("clue")
    CLUE,

    @SerialName("night")
    NIGHT,

    @SerialName("wonders_animal")
    WONDERSANIMAL,

    @SerialName("wonders_mineral")
    WONDERSMINERAL,

    @SerialName("wonders_plant")
    WONDERSPLANT,

    @SerialName("biome_blue")
    BIOMEBLUE,

    @SerialName("biome_green")
    BIOMEGREEN,

    @SerialName("biome_yellow")
    BIOMEYELLOW,

    @SerialName("biome_red")
    BIOMERED,

    @SerialName("biome_all")
    BIOMEALL,

    @SerialName("biome_yellow_green")
    BIOMEYELLOWGREEN,

    @SerialName("biome_yellow_blue")
    BIOMEYELLOWBLUE,

    @SerialName("biome_yellow_red")
    BIOMEYELLOWRED,

    @SerialName("biome_none")
    BIOMENONE,

    @SerialName("wonder_triple_set")
    WONDERTRIPLESET
}
