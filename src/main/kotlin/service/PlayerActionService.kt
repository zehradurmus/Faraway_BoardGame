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
     * - Push the current gameState onto the redo stack
     * - Pop the last state from the undo stack
     * - Restore it as the current gameState
     * - Load the new current gameState
     *
     * @throws IllegalStateException If the undo stack is empty.
     */
    fun undo() {
        val game = rootService.currentGame
            ?: throw IllegalStateException("No active game.")

        if (game.undoStack.isEmpty())
            throw IllegalStateException("Undo stack is empty")

        game.redoStack.add(game.gameState.deepCopy())
        game.gameState = game.undoStack.removeLast()

        // Since an undo simply exchanges game states, refreshAfterLoadGame() does effectively the same
        // as refreshAfterUndo()
        onAllRefreshables { refreshAfterLoadGame() }
    }

    /**
     * Goes one step forward again if an undo was done before,
     * by restoring the next state from the redo stack.
     *
     * - Check if the redo stack is not empty
     * - Push the current state onto the undo stack
     * - Pop the next state from the redo stack
     * - Restore it as the current gamestate
     * - Load the new current gamestate
     *
     * @throws IllegalStateException If the redo stack is empty.
     */
    fun redo() {
        val game = rootService.currentGame
            ?: throw IllegalStateException("No active game.")

        if (game.redoStack.isEmpty())
            throw IllegalStateException("Undo stack is empty")

        game.undoStack.add(game.gameState.deepCopy())
        game.gameState = game.redoStack.removeLast()


        onAllRefreshables { refreshAfterLoadGame() }
    }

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
     * Allows the player to select and play a region card form their hand. The played card is then the next region the
     * exploration and may enable sanctuary discovery depending on its rank (exploration duration)
     *
     * @param regionCard the region card picked from the player's hand to be played this turn.
     *
     * Pre-conditions:
     * The GameState must be active.
     * The selected card must be a valid region card.
     * The chosen card must exist in the player's hand.
     *
     * Post-conditions:
     * The region card is added to player's 'played cards area' at the rightmost position.
     * The card is removed from the player's hand.
     * The GameState needs to reflect that the play is able to find a sanctuary if the region card's exploration
     * duration is higher than the region card played before.
     * If the game is played offline, the previous game state is stored in the
     * undo stack and the redo stack is cleared.
     *
     * @returns no value (Unit)
     *
     * @throws IllegalStateException If no active game exists.
     * @throws IllegalArgumentException If the selected card is not a region card or
     * is not contained in the player's hand.
     */
    fun playRegionCard(regionCard: Card) {
        // Access the current game or fail if no game is active
        val game = rootService.currentGame
            ?: throw IllegalStateException("No active game.")

        // Access the current game state and the active player
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        // Check that the selected card is a region card
        if (regionCard.sanctuary) {
            throw IllegalArgumentException("Not a region card.")
        }

        // Check that the card is contained in the player's hand
        if (!player.handCards.contains(regionCard)) {
            throw IllegalArgumentException("The selected region card is not in the player's hand.")
        }

        // Store the current state for undo functionality for offline games
        if (!gameState.isOnline) {
            game.undoStack.add(game.gameState.deepCopy())
            game.redoStack.clear()
        }

        // Remove the card from the player's hand and add it to the played region cards
        player.handCards.remove(regionCard)
        player.playerRegionCards.add(regionCard)

        // Notify all refreshables
        onAllRefreshables { refreshAfterPlayRegionCard() }
    }

    /**
     * Allows the current player to select a region card from the center field.
     * This action is performed during the end of the exploration phase, after all players have played
     * their Region card for the round.
     *
     * The picked Region card is removed from the table.
     *
     * @param regionCard the Region card picked by the current player.
     *
     * Pre-conditions:
     * The GameState mus be 'ACTIVE'
     * The GameState must not be in the last round (8th round)
     * The chosen Region card must exist in the center field
     *
     * Post-conditions:
     * The selected Region card is removed from the center field
     * The selected Region card is added to the current player's hand
     * The center field contains one less Region card
     *
     * @returns no value (Unit)
     *
     * @throws IllegalStateException If the GameState is not 'ACTIVE'.
     * @throws IllegalArgumentException If the selected region card is not available or if the action is attempted
     * in the last round
     */
    fun pickRegionCard(regionCard: Card) {
        val game = rootService.currentGame?: throw IllegalStateException("No active game.")
        val gameState = checkNotNull(game.gameState)
        val player = gameState.playerList[gameState.currentPlayer]

        if(gameState.round >= 8){
            throw IllegalArgumentException("Regions cannot be picked during the last round.")
        }
        if(!gameState.newRegionsField.contains(regionCard)){
            throw IllegalArgumentException("The selected region cannot be picked.")
        }

        // Store the current state for undo functionality for offline games
        if (!gameState.isOnline) {
            game.undoStack.add(game.gameState.deepCopy())
            game.redoStack.clear()
        }

        gameState.newRegionsField.remove(regionCard)
        player.handCards.add(regionCard)


        onAllRefreshables { refreshAfterPickRegionCard() }
    }


    /**
     * Allows the current player to add Sanctuary cards to a selectable list of them.
     *
     * This action is performed when the player qualifies to find Sanctuaries after playing a Region card with a highrer
     * exploration duration than the previously played Region.
     * The selected Sanctuary cards can later be picked.
     *
     * @param listSize the number of sanctuary cards to be drawn from the sanctuary cards stack.
     *
     * Pre-conditions:
     * GameState must be 'ACTIVE'
     * The Sanctuary card stack must be initialized
     *
     * Post-conditions:
     * Up to a selected number(listSize) of Sanctuary cards are removed from the stack.
     * The drawn Sanctuary cards are added to the current player's selectable Sanctuary cards lsit
     *
     * @return no value (Unit)
     *
     * @throws IllegalStateException If the GameSate is not 'ACTIVE'
     */
    fun selectSanctuaryCards(listSize:Int){
        val game = rootService.currentGame?: throw IllegalStateException("No active game.")
        val gameState= checkNotNull(game.gameState)
        val player = gameState.playerList[gameState.currentPlayer]


        repeat(listSize){
            if(gameState.sanctuaryCardsStack.isNotEmpty()){
                val card = gameState.sanctuaryCardsStack.removeAt(0)
                player.selectableSanctuaryCards.add(card)
            }
        }

        onAllRefreshables {
            refreshAfterSanctuaryCardsSelected()
        }

    }

    /**
     * Allows the current player to select one Sanctuary card
     *
     * @param sanctuaryCard  chosen by the current player from the selectable sanctuary cards of this round.
     *
     * Pre-conditions:
     * GameState must be 'ACTIVE'
     * The player must have drawn at least one sanctuary card this round
     * The chosen sanctuary card must exist in the player's selectable sanctuary cards
     *
     * Post-conditions:
     * The chosen sanctuary card is added to the player's sanctuary area
     * All other selectable sanctuary cards are moved to the discard pile
     * The player's selectable sanctuary cards list is cleared
     *
     * @returns no value (Unit)
     *
     * @throws IllegalStateException If the GameState is not 'ACTIVE'.
     * @throws IllegalArgumentException If no 'sanctuaryCard' is not available for selection
     */
    fun pickSanctuaryCard(sanctuaryCard: Card) {
        val game = rootService.currentGame?: throw IllegalStateException("No active game.")
        val gameState= checkNotNull(game.gameState)
        val player = gameState.playerList[gameState.currentPlayer]
        val selectableCard = player.selectableSanctuaryCards


        if(!selectableCard.contains(sanctuaryCard)){
            throw IllegalArgumentException("The selected sanctuary cannot be picked.")
        }

        // Store the current state for undo functionality for offline games
        if (!gameState.isOnline) {
            game.undoStack.add(game.gameState.deepCopy())
            game.redoStack.clear()
        }

        player.playerSanctuaryCards.add(sanctuaryCard)

        for(card in selectableCard){
            if(card!= sanctuaryCard){
                gameState.discardPile.add(card)
            }
        }
        selectableCard.clear()

        onAllRefreshables {refreshAfterPickSanctauryCard() }
    }

    fun pickAdvancedHandCards(
        player: Player,
        card1: Card,
        card2: Card,
        card3: Card
    ) {
        val game = requireNotNull(rootService.currentGame)
        require(
            player.advancedHandCards.containsAll(listOf(card1, card2, card3)) &&
                    card1 != card2 && card1 != card3 && card2 != card3
        ) {
            "Selected cards must be three different cards from advancedHandCards."
        }
        player.handCards.add(card1)
        player.handCards.add(card2)
        player.handCards.add(card3)
        player.advancedHandCards.remove(card1)
        player.advancedHandCards.remove(card2)
        player.advancedHandCards.remove(card3)

        //player.advancedHandCards.clear()

        onAllRefreshables {
            refreshAfterAdvancedCardSelected()
        }
    }
}