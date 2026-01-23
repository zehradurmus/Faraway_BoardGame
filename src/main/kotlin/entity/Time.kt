package entity

import kotlinx.serialization.Serializable

/**
 * Represents the time in the game.
 *
 * @property night true if it is night
 * @property duration duration of the time in game
 */
@Serializable
data class Time(
    val night: Boolean,
    val duration: Int
)