package entity

import kotlinx.serialization.Serializable

@Serializable
data class Quest (var fame: Int,
                  val prerequisites: Wonders,
                  val types: List<QuestType>){

}