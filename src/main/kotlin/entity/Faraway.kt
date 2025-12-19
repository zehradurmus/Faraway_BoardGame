package entity

class Faraway {
    var undoStack: MutableList<GameState> = mutableListOf()
    var redoStack: MutableList<GameState> = mutableListOf()
}