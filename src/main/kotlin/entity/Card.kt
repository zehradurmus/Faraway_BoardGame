package entity
import kotlinx.serialization.Serializable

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