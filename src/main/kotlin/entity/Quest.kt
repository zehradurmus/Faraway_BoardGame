package entity

import kotlinx.serialization.Serializable

/**
 * Represents a quest in the game.
 *
 * @property fame fame points given by the quest
 * @property prerequisites wonders needed to complete the quest
 * @property types list of quest types
 */
@Serializable
data class Quest (var fame: Int,
                  val prerequisites: Wonders,
                  val types: List<QuestType>){

}