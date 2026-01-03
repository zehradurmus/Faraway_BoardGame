package entity
import kotlinx.serialization.Serializable

@Serializable
open class Player (val name : String, var points:Int = 0, val isHost: Boolean){
    var handCards : MutableList<Card> = mutableListOf()
    var playerRegionCards : MutableList<Card> = mutableListOf()
    var playerSanctuaryCards : MutableList<Card> = mutableListOf()
    var selectableSanctuaryCards : MutableList<Card> = mutableListOf()
}