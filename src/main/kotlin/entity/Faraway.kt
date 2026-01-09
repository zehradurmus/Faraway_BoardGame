package entity
import kotlinx.serialization.Serializable

@Serializable
class Faraway (var gameState: GameState){
    var undoStack: MutableList<GameState> = mutableListOf()
    var redoStack: MutableList<GameState> = mutableListOf()
    val areBotsHard: Boolean = false
}