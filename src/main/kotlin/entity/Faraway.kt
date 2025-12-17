package entity

class Faraway {
    var undoStack: MutableList<Card> = mutableListOf()
    var redoStack: MutableList<Card> = mutableListOf()
}