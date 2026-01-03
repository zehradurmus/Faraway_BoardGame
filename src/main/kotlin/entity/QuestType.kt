package entity

import kotlinx.serialization.Serializable

@Serializable

enum class QuestType {
    CLUE,
    NIGHT,
    WONDERSANIMAL,
    WONDERSMINERAL,
    WONDERSPLANT,
    BIOMEBLUE,
    BIOMEGREEN,
    BIOMEYELLOW,
    BIOMERED,
    BIOMEALL,
    BIOMEYELLOWGREEN,
    BIOMEYELLOWBLUE,
    BIOMEYELLOWRED,
    BIOMENONE,
    WONDERTRIPLESET

}