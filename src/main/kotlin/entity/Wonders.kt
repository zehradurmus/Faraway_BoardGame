package entity

import kotlinx.serialization.Serializable

/**
 * Represents the wonders collected by a player or needed for a quest.
 *
 * @property mineral number of mineral wonders
 * @property animal number of animal wonders
 * @property plant number of plant wonders
 */
@Serializable
data class Wonders(
    val mineral: Int,
    val animal: Int,
    val plant: Int
)