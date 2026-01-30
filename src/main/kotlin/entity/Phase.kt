package entity

import kotlinx.serialization.Serializable

/**
 * Represents the current phase of the game.
 */
@Serializable
enum class Phase {
    ADVANCED_MODE_PICK,
    EXPLORING_REGION,
    FINDING_SANCTUARIES,
    ENDING_EXPLORATION,
    NONE
}