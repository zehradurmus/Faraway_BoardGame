package entity

import kotlinx.serialization.Serializable
/**
 * Represents the type of  player in the game.
 *
 * This is used to distinguish between human players and bot players
 * with different difficulty levels.
 */
@Serializable
enum class PlayerType {
    PLAYER,
    BOT_EASY,
    BOT_HARD
}