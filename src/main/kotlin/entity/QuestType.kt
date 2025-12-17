package entity

import kotlinx.serialization.Serializable

@Serializable

enum class QuestType {
    clue,
    night,
    wondersAnimal,
    wondersMineral,
    wondersPlant,
    biomeBlue,
    biomeGreen,
    biomeYellow,
    biomeRed,
    biomeAll
}