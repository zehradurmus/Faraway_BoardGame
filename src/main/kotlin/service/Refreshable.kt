package service

/**
 * This interface provides a mechanism for the service layer classes to communicate
 * (usually to the GUI classes) that certain changes have been made to the entity
 * layer, so that the user interface can be updated accordingly.
 *
 * Default (empty) implementations are provided for all methods, so that implementing
 * GUI classes only need to react to events relevant to them.
 *
 * @see AbstractRefreshingService
 */
interface Refreshable {

    /**
     * Called after a saved game has been loaded.
     * The GUI should display all game elements according to the loaded state.
     */
    fun refreshAfterLoadGame(){}

    /**
     * Called after an undo operation.
     * The GUI should revert the visible game state to reflect the previous action.
     */
    fun refreshAfterUndo(){}

    /**
     * Called after a new game has started.
     * The GUI should initialize all game elements and display them.
     */
    fun refreshAfterStartGame(){}

    /**
     * Called after a redo operation.
     * The GUI should update to reflect the action that were reapplied.
     */
    fun refreshAfterRedo(){}

    /**
     * Called after a player plays a region card.
     * The GUI should update the player's played region cards.
     */
    fun refreshAfterPlayRegionCard(){}

    /**
     * Called after a player picks a sanctuary card.
     * The GUI should update the player's sanctuary area.
     */
    fun refreshAfterPickSanctauryCard(){}

    /**
     * Called after a player picks a region card.
     * The GUI should update the player's hand and the region card stacks.
     */
    fun refreshAfterPickRegionCard(){}
    /**
     * Called after a player picks a region card.
     * The GUI should update the player's hand and the region card stacks.
     */
    fun refreshAfterAdvancedCardSelected(){}
    /**
     * Called after the game ends.
     * The GUI should display the final points and the winner.
     */
    fun refreshAfterGameEnd(){}

    /**
     * Called at the end of a player's turn.
     * The GUI should hide the previous player's hand,
     * and reveal the next player's hand.
     */
    fun refreshAfterEndTurn(){}

    /**
     * Called after selectable Sanctuary cards have been added
     * for the current player.
     *The GUI displays the available cards.
     */
    fun refreshAfterSanctuaryCardsSelected(){}

    /** Called when an online room was successfully created by this client (host). */
    fun refreshAfterOnlineRoomCreated(roomCode: String, players: List<String>) {}

    /** Called when this client successfully joined an online room. */
    fun refreshAfterJoinedOnlineRoom(roomCode: String, players: List<String>) {}

}