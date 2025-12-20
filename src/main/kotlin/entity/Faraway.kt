package entity
import kotlinx.serialization.Serializable

@Serializable
class Faraway {
    var gameState: GameState? = null
    var undoStack: MutableList<GameState> = mutableListOf()
    var redoStack: MutableList<GameState> = mutableListOf()
}