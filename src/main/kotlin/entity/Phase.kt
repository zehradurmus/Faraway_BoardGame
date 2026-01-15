package entity

import kotlinx.serialization.Serializable

@Serializable
enum class Phase {
    EXPLORING_REGION,
    FINDING_SANCTUARIES,
    ENDING_EXPLORATION,
    NOT_DEFINED
}