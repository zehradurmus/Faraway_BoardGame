package service

import java.util.EnumSet


enum class ActionType{
    UNDO,
    REDO,
    PLAY_REGION_CARD,
    PICK_SANCTUARY_CARD,
    SELECT_ADVANCED_CARD,
    END_TURN,
    SYSTEM;

    companion object {

        fun getActionTypeFromRefreshable(method: Refreshable.() -> Unit): ActionType{
            return when(method.toString()){
                "refreshAfterUndo"->UNDO
                "refreshAfterRedo"->REDO
                "refreshAfterPlayRegionCard"->PLAY_REGION_CARD
                "refreshAfterPickSanctauryCard"->PICK_SANCTUARY_CARD
                "refreshAfterAdvancedCardSelected"->SELECT_ADVANCED_CARD
                "refreshAfterEndTurn"->END_TURN
                else -> SYSTEM
            }
        }

    }

}


