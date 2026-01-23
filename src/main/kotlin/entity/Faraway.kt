package entity
import kotlinx.serialization.Serializable

/**
 * Main game class.
 *
 * @property gameState the current state of the game
 */
@Serializable
class Faraway (var gameState: GameState){

    /**
     * Stores previous game states for undo.
     */
    var undoStack: MutableList<GameState> = mutableListOf()

    /**
     * Stores game states for redo.
     */
    var redoStack: MutableList<GameState> = mutableListOf()

    /**
     * True if the bots use hard difficulty.
     */
    val areBotsHard: Boolean = false
}