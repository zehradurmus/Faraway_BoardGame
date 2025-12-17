package entity

import kotlinx.serialization.Serializable

@Serializable
data class Wonders(
    val mineral: Int,
    val animal: Int,
    val plant: Int
)