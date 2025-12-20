package entity
import kotlinx.serialization.Serializable

@Serializable
class Faraway {
    var undoStack: MutableList<GameState> = mutableListOf()
    var redoStack: MutableList<GameState> = mutableListOf()
}