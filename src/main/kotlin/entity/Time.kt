package entity

import kotlinx.serialization.Serializable

@Serializable
data class Time(
    val night: Boolean,
    val duration: Int
)