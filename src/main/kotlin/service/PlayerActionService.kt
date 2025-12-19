package service
 import entity.*
 import kotlinx.serialization.Serializable

@Serializable
class PlayerActionService(private val rootService: RootService) : AbstractRefreshingService() {
    /**
     * Goes one step back in the game by restoring the last saved state
     * from the undo stack.
     *
     * - Check if the undo stack is not empty
     * - Push the current state onto the redo stack
     * - Pop the last state from the undo stack
     * - Restore it as the current game state
     * - Call refreshAfterUndo()
     *
     *
     * @throws IllegalStateException If the undo stack is empty.
     */
    fun undo() {}

    /**
     * Goes one step forward again if an undo was done before,
     * by restoring the next state from the redo stack.
     *
     * - Check if the redo stack is not empty
     * - Push the current state onto the undo stack
     * - Pop the next state from the redo stack
     * - Restore it as the current game state
     * - Call refreshAfterRedo()
     *
     *
     * @throws IllegalStateException If the redo stack is empty.
     */
    fun redo() {}

    /**
     * ends the current player's turn.
     * responsible for ending the turn of the current player after calling it,
     * it will check whether the player correctly ended his turn after performing a valid action playing a region card or
     * picking
     * a sanctuary card and a region card after end of exploration
     * it will determine the order of players (according to the order of exploration time of chosen cards)
     * it will put the last card on table under the region deck
     * it will check whether the game is finished :
     * -when round 8 is finished
     * @throws IllegalArgumentException if the current player has not taken a valid action ( playing a region card or
     * picking a sanctuary card and a region card after end of exploration)
     */
    fun endTurn() {}

    /**
     *determines if the player discovered a sanctuary after they played a region card and before they select which
     * sanctuary card to keep during the end of their turn (end of region exploration)
     *
     * @param sanctuaryCard card representing a sanctuary that the player finds.
     *
     * Pre-conditions:
     * Last played region card needs to have a higher rank than the previously played region card, which makes the player
     * eligible to pick a sanctuary card
     *
     * Post-conditions:
     * The drawn sanctuary cards are saved for the player to select later during the game.
     * No sanctuary card is added to the player's area because the final selection happens later on.
     * The GameState is updated to reflect the changes.
     *
     * @returns no value (Unit)
     *
     * @throws IllegalStateException If the player is not eligible to find a sanctuary this turn.
     * @throws IllegalArgumentException If `sanctuaryCard` is null.
     *
     */
    fun findSanctuaryCards(sanctuaryCard: Card){
     if (!sanctuaryCard.sanctuary) {
        throw IllegalArgumentException("not a sanctuary card")
    }
}

    /**
     * Allows the player to select and play a region card form their hand. The played card is then the next region the
     * exploration and may enable sanctuary discovery depending on its rank (exploration duration)
     *
     * @param regionCard the region card picked from the player's hand to be played this turn.
     *
     * Pre-conditions:
     * The GameState mus be 'ACTIVE'
     * The chosen card must exist in the player's hand
     *
     * Post-conditions:
     * The region card is added to player's 'played cards area' at the rightmost position.
     * The card is removed from the player's hand.
     * The GameState needs to reflect that the play is able to find a sanctuary if the region card's exploration duration is
     * higher than the region card played before.
     *
     * @returns no value (Unit)
     *
     * @throws IllegalStateException If the GameState is not `ACTIVE`.
     * @throws IllegalArgumentException If `regionCard` is not in the player's hand/null.
     */
   fun playRegionCards(regionCard: Card) {
   if (regionCard.sanctuary) {
    throw IllegalArgumentException("not a region card") }
   }
}