package entity
import kotlinx.serialization.Serializable

@Serializable
class Faraway {
    var gameStates : MutableList<GameState> = mutableListOf()
    var undoStack: MutableList<GameState> = mutableListOf()
    var redoStack: MutableList<GameState> = mutableListOf()
}