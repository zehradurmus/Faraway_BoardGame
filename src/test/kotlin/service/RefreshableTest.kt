package service

import kotlin.Boolean

/**
 *Test implementation of [Refreshable]
 */
class RefreshableTest : Refreshable {

    var refreshAfterStartGame : Boolean = false
    var refreshAfterLoadGame : Boolean = false
    var refreshAfterUndo : Boolean = false
    var refreshAfterRedo : Boolean = false
    var refreshAfterPlayRegionCard : Boolean = false
    var refreshAfterPickSanctauryCard : Boolean = false
    var refreshAfterPickRegionCard : Boolean = false
    var refreshAfterAdvancedCardSelected : Boolean = false
    var refreshAfterGameEnd : Boolean = false
    var refreshAfterEndTurn : Boolean = false
    /**
     *Resets all refresh flags to false
     */

    fun reset(){
        refreshAfterStartGame = false
        refreshAfterLoadGame = false
        refreshAfterUndo = false
        refreshAfterRedo = false
        refreshAfterPlayRegionCard = false
        refreshAfterPickSanctauryCard = false
        refreshAfterPickRegionCard = false
        refreshAfterAdvancedCardSelected = false
        refreshAfterGameEnd = false
        refreshAfterEndTurn = false
    }

    override fun refreshAfterStartGame() {
        refreshAfterStartGame = true
    }

    override fun refreshAfterLoadGame() {
        refreshAfterLoadGame = true
    }

    override fun refreshAfterRedo() {
        refreshAfterRedo = true
    }

    override fun refreshAfterUndo() {
        refreshAfterUndo = true
    }

    override fun refreshAfterPlayRegionCard() {
        refreshAfterPlayRegionCard = true
    }

    override fun refreshAfterPickSanctauryCard() {
        refreshAfterPickSanctauryCard = true
    }

    override fun refreshAfterAdvancedCardSelected() {
        refreshAfterAdvancedCardSelected = true
    }

    override fun refreshAfterEndTurn() {
        refreshAfterEndTurn = true
    }

    override fun refreshAfterGameEnd() {
        refreshAfterGameEnd = true
    }

    override fun refreshAfterPickRegionCard(){
        refreshAfterPickRegionCard = true
    }

    override fun refreshAfterSanctuaryCardsSelected() {
        refreshAfterAdvancedCardSelected = true
    }

}