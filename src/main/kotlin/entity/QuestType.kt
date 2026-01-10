package entity
import kotlinx.serialization.Serializable

@Serializable
enum class QuestType {
    clue,
    night,
    wonders_animal,
    wonders_mineral,
    wonders_plant,
    biome_blue,
    biome_green,
    biome_yellow,
    biome_red,
    biome_all
}
