package entity

class Bot(
    name: String,
    points: Int = 0,
    isHost: Boolean = false,
    val isHard: Boolean = false
) : Player(name, points, isHost)