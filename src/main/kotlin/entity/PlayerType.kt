package entity

import kotlinx.serialization.Serializable

@Serializable
enum class PlayerType {
    PLAYER,
    BOT_EASY,
    BOT_HARD
}