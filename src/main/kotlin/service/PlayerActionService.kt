package service
import entity.*

import service.network.ConnectionState

/**
 * Service class that handles all player actions and turn progression.
 *
 * It manages the logic during a game round, including playing and selecting Region cards and selecting Sanctuary cards,
 * advanced mode selections, and advancing turns and rounds. It also provides undo and rdo functionality for offline
 * and coordinates transitions based on player actions.
 *
 * @property rootService gives access to other services and stores the current game instance.
 */
class PlayerActionService(private val rootService: RootService) : AbstractRefreshingService() {
    private var pickedSanctuaryCard: Card? = null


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
            throw IllegalStateException("Redo stack is empty")

        game.undoStack.add(game.gameState.deepCopy())
        game.gameState = game.redoStack.removeLast()


        onAllRefreshables { refreshAfterLoadGame() }
    }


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
            checkNotNull(game){("No active game.")}

        // Access the current game state and the active player
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        // check for right phase
        check(gameState.currentPhase == Phase.EXPLORING_REGION)

        // Check that the selected card is a region card
        require(!regionCard.sanctuary) { ("Not a region card.") }

        // Check that the card is contained in the player's hand
        require(player.handCards.contains(regionCard)) {
             ("The selected region card is not in the player's hand.")
        }
        // player can play only one region card per round
        check(player.playedRegion == null) {
            ("Player already played a region card this round.")
        }

        // Store the current state for undo functionality for offline games
        if (!gameState.isOnline) {
            game.undoStack.add(game.gameState.deepCopy())
            game.redoStack.clear()
        }

        // Remove the card from the player's hand and add it to the played region cards
        player.handCards.remove(regionCard)
        player.playerRegionCards.add(regionCard)

        player.playedRegion = regionCard




        // Notify all refreshable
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
        val game = rootService.currentGame ?: throw IllegalStateException("No active game.")
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        // check if player has enough hand cards
        check (player.handCards.size < 3) {
            ("Dein Hand ist voll! Du kannst keine weitere Karte ziehen.")
        }

        // check for right phase
        require(gameState.currentPhase == Phase.ENDING_EXPLORATION)

        check (gameState.round < 8) {
            ("Regions cannot be picked during the last round.")
        }
        require (player.selectableSanctuaryCards.isEmpty()) {
            ("Pick a sanctuary card first.")
        }
        require (gameState.newRegionsField.contains(regionCard)) {
            ("The selected region cannot be picked.")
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
     * Adds Sanctuary cards to the current player's selectable Sanctuary cards list,
     * if the player is allowed to discover a Sanctuary.
     *
     * This action is performed after a player has played a Region card with a higher
     * exploration duration than their previously played Region card.
     *
     * If the player is allowed to discover a Sanctuary, a number of Sanctuary cards
     * equal to (number of visible CLUE symbols + 1) is drawn from the Sanctuary cards stack
     * and added to the player's selectable Sanctuary cards.
     *
     * If the player is not allowed to discover a Sanctuary, this method does nothing.
     *
     * Pre-conditions:
     * - A game must be active.
     * - The Sanctuary cards stack must be initialized.
     *
     * Post-conditions (if the player is allowed):
     * - (visible CLUE count + 1) Sanctuary cards are removed from the Sanctuary cards stack.
     * - The removed Sanctuary cards are added to the current player's selectable Sanctuary cards.
     *
     * @return no value (Unit)
     */
    private fun selectSanctuaryCards() {
        val game = rootService.currentGame ?: throw IllegalStateException("No active game.")
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        game.gameState.currentPhase = Phase.FINDING_SANCTUARIES

        player.selectableSanctuaryCards.clear()

        if (canDiscoverSanctuary(player)) {

            // Store the current state for undo functionality for offline games
            if (!gameState.isOnline) {
                game.undoStack.add(game.gameState.deepCopy())
                game.redoStack.clear()
            }

            val clueCount = currentlyVisibleCards(player).count { it.clue }

            repeat(clueCount + 1) {
                if (gameState.sanctuaryCardsStack.isNotEmpty()) {
                    player.selectableSanctuaryCards.add(
                        gameState.sanctuaryCardsStack.removeAt(0)
                    )
                }
            }
        }
        onAllRefreshables { refreshAfterSanctuaryCardsSelected() }
    }

    private fun canDiscoverSanctuary(player: Player): Boolean {
        // Need at least 2 played region cards to compare "previous" and "current"
        if (player.playerRegionCards.size < 2) return false

        val last = player.playerRegionCards[player.playerRegionCards.lastIndex]
        val prev = player.playerRegionCards[player.playerRegionCards.lastIndex - 1]

        return last.time.duration > prev.time.duration
    }
    private fun currentlyVisibleCards(player: Player): List<Card> {
        val visible = mutableListOf<Card>()
        visible.addAll(player.playerRegionCards)
        visible.addAll(player.playerSanctuaryCards)
        return visible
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
    fun pickSanctuaryCard(sanctuaryCard: Card, ourTurn: Boolean = true) {
        val game = rootService.currentGame ?: throw IllegalStateException("No active game.")
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]
        val selectableCard = player.selectableSanctuaryCards


        if (!selectableCard.contains(sanctuaryCard)) {
            throw IllegalArgumentException("The selected sanctuary cannot be picked.")
        }

        // Store the current state for undo functionality for offline games
        if (!gameState.isOnline) {
            game.undoStack.add(game.gameState.deepCopy())
            game.redoStack.clear()
        }

        player.playerSanctuaryCards.add(sanctuaryCard)

        for (card in selectableCard) {
            if (card != sanctuaryCard) {
                gameState.sanctuaryCardsStack.add(card)
            }
        }
        if(ourTurn && gameState.isOnline) {
            pickedSanctuaryCard = sanctuaryCard
        }
        selectableCard.clear()

        // update phase
        gameState.currentPhase = Phase.ENDING_EXPLORATION

        onAllRefreshables { refreshAfterPickSanctauryCard() }
    }

    /**
     * is called when a player can not select a sanctuary card and presses confirm on overlay (GUI).
     * is used to hide an overlay when a player can not choose one sanctuary for changing the game phase.
     */
    fun skipSanctuarySelection() {
        val game = rootService.currentGame ?: return

        if (game.gameState.currentPhase != Phase.FINDING_SANCTUARIES) return

        game.gameState.currentPhase = Phase.ENDING_EXPLORATION

        val player = game.gameState.playerList[game.gameState.currentPlayer]
        player.selectableSanctuaryCards.clear()

        onAllRefreshables { refreshAfterPickSanctauryCard() }
    }
    /**
     * allows a player to pick exactly three Region cards from their advanced starting hand
     *
     * @param player the player selecting the cards.
     * @param card1 first selected card.
     * @param card2 second selected card.
     * @param card3 third selected card.
     *
     * Pre-conditions:
     * - A game must be active.
     * - All three cards must be different and contained in [Player.advancedHandCards].
     *
     * Post-conditions:
     * - The three selected cards are added to [Player.handCards] and removed from [Player.advancedHandCards].
     * - The remaining two cards are put to the bottom of the regionsStack.
     * - When all players selected 3 cards, the game switches to [Phase.EXPLORING_REGION]
     *
     * @throws IllegalStateException If no active game exists.
     * @throws IllegalArgumentException If the selected cards are invalid.
     */
    fun pickAdvancedHandCards(
        player: Player,
        card1: Card,
        card2: Card,
        card3: Card,
    ) {
        val game = rootService.currentGame ?: throw IllegalStateException("No active game.")
        val gameState = game.gameState

        require(
            player.advancedHandCards.containsAll(listOf(card1, card2, card3)) &&
                    card1 != card2 && card1 != card3 && card2 != card3
        ) {
            "Selected cards must be three different cards from advancedHandCards."
        }
        // Store the current state for undo functionality for offline games
        if (!gameState.isOnline) {
            game.undoStack.add(game.gameState.deepCopy())
            game.redoStack.clear()
        }
        player.handCards.add(card1)
        player.handCards.add(card2)
        player.handCards.add(card3)

        player.advancedHandCards.remove(card1)
        player.advancedHandCards.remove(card2)
        player.advancedHandCards.remove(card3)

        // remaining two cards go back to the bottom of the region stack
        if(!gameState.isOnline){
            for (remaining in player.advancedHandCards) {
                gameState.regionCardsStack.add(remaining)
            }
        }
        if(player.name == rootService.networkService.client?.playerName && game.gameState.isOnline){
            check(rootService.networkService.connectionState == ConnectionState.SELECT_ADVANCED_MODE_CARDS)
            rootService.networkService.sendStartingHand(player.handCards)
        }

        player.advancedHandCards.clear()

        val allReady = game.gameState.playerList.all { it.handCards.size == 3 }

        if (allReady) {
            game.gameState.currentPhase = Phase.EXPLORING_REGION

            // set back current player in case it has been changed
            game.gameState.currentPlayer = 0

            println("refreshAFterAdvancedSelectionFinished")
            onAllRefreshables { refreshAfterAdvancedSelectionFinished() }
        } else {
            // next player for hot-seat
            if (!game.gameState.isOnline) {
                game.gameState.currentPlayer = (game.gameState.currentPlayer + 1) % game.gameState.playerList.size
            }

            println("refreshAfterAdvancedCardsSelected")
            onAllRefreshables { refreshAfterAdvancedCardSelected() }
        }
    }
    /**
     * Ends the current player's turn and advances the game flow.
     *
     * The behavior depends on the current phase of the round:
     *
     * Phase 1 – Region selection:
     * - Players take turns playing exactly one Region card.
     * - After each call, the next player becomes the current player.
     * - Once all players have played a Region card, the players are sorted
     *   by the exploration duration of their played Region cards (ascending).
     * - The first player in the sorted order becomes the current player and
     *   the resolution phase begins.
     *
     * Phase 2 – Resolution phase:
     * - Players act in the sorted order determined in Phase 1.
     * - For each player, Sanctuary cards are prepared if the player is allowed
     *   to discover a Sanctuary.
     * - The player may then pick a Sanctuary card (if available) and must pick
     *   a Region card from the center field.
     * - After the last player has finished, the round ends.

     * @throws IllegalStateException if no active game exists.
     */
    fun endTurn() {
        val game = rootService.currentGame ?: throw IllegalStateException("No active game.")
        val gameState = game.gameState

        val activePlayer = gameState.playerList[gameState.currentPlayer]
        // is player allowed to end turn
        if (gameState.currentPhase == Phase.EXPLORING_REGION) {
            requireNotNull(activePlayer.playedRegion){("You must play a region card before ending your turn.")}
        }
        if (gameState.currentPhase == Phase.ENDING_EXPLORATION && gameState.round < 8) {
            if (activePlayer.handCards.size < 3) {
                throw IllegalStateException("You must pick a new Region Card before ending your turn.")
            }
        }
        sendPhase2MessageCheck()

        // case: phase EXPLORING_REGION
        if (gameState.currentPhase == Phase.EXPLORING_REGION) {
            if(activePlayer.name == rootService.networkService.client?.playerName) {
                val playedCard = activePlayer.playedRegion
                checkNotNull(playedCard)
                rootService.networkService.sendSelectedRegionCard(playedCard)
                rootService.networkService.updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
                println("end turn message after phase 1")
            }
            // have all players played
            val allPlayed = gameState.playerList.all { it.playedRegion != null }

            // over to next phase
            if (allPlayed) {
                // new playing order
                gameState.playerList.sortBy {
                    requireNotNull(it.playedRegion).time.duration
                }

                // first player of new order
                gameState.currentPlayer = 0

                // phase switch
                proceedToSanctuaryOrDrawPhase()
            } else {
                // player(s) not played yet -> next player
                gameState.currentPlayer = (gameState.currentPlayer + 1) % gameState.playerList.size
                rootService.botService.refreshAfterEndTurn()
                onAllRefreshables { refreshAfterEndTurn() }
            }
        }
        // case: either FINDING_SANCTUARIES or ENDING_EXPLORATION
        else {
            gameState.currentPlayer++

            // Check: Sind wir am Ende der Liste angekommen?
            if (gameState.currentPlayer >= gameState.playerList.size) {
                if (gameState.round >= 8) {
                    rootService.gameService.showResults(gameState)
                    onAllRefreshables { refreshAfterGameEnd() }
                }else{
                    // round finished
                    endRound()
                }
            } else {
                 //next player with next phase
                proceedToSanctuaryOrDrawPhase()
            }
        }
    }
    /**
    * endRound does:
    * - The round counter is increased.
    * - Player flags are reset.
    * - The center field is refilled with new Region cards.
    */
    private fun endRound() {
        val game = rootService.currentGame ?: throw IllegalStateException("No active game.")
        val gameState = game.gameState

        // Store the current state for undo functionality for offline games
        if (!gameState.isOnline) {
            game.undoStack.add(game.gameState.deepCopy())
            game.redoStack.clear()
        }

        //Remove the remaining region card from the game
        if (gameState.newRegionsField.isNotEmpty()) {
            gameState.newRegionsField.clear()
        }

        //Reset all round flags for players
        for (player in gameState.playerList) {
            player.playedRegion = null
            player.selectableSanctuaryCards.clear()
        }

        //Increase round number
        gameState.round += 1

        //Refill newRegionsField with (players + 1) region cards
        if(gameState.round <8) {
            repeat(gameState.playerList.size + 1) {
                check(gameState.regionCardsStack.isNotEmpty()) { "Not enough region cards to refill the center field." }
                gameState.newRegionsField.add(gameState.regionCardsStack.removeAt(0))
            }
        }


        //Start next round with player index 0
        gameState.currentPlayer = 0
        if(gameState.isOnline && gameState.playerList[0].name == rootService.networkService.client?.playerName) {
            rootService.networkService.updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
        }

        gameState.currentPhase = Phase.EXPLORING_REGION

        rootService.botService.refreshAfterEndTurn()
        onAllRefreshables { refreshAfterEndTurn() }

    }

    /**
     * tells if player has to go to sanctuary phase (round 2) or directly picks a new region from center (round 1)
     */
    private fun proceedToSanctuaryOrDrawPhase() {
        val game = rootService.currentGame ?: throw IllegalStateException("No active game.")
        val currentPlayer = game.gameState.playerList[game.gameState.currentPlayer]
        if(currentPlayer.name == rootService.networkService.client?.playerName) {
            println("test2")
            rootService.networkService.updateConnectionState(ConnectionState.PLAYING_PHASE_TWO)
        }else {
            println("test1")
            rootService.networkService.updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
        }

        // do we have enough cards for a sanctuary (>= 2)
        if (currentPlayer.playerRegionCards.size < 2) {
            // case: round 1 -> pick region card
            game.gameState.currentPhase = Phase.ENDING_EXPLORATION

            currentPlayer.selectableSanctuaryCards.clear()
            onAllRefreshables { refreshAfterPickSanctauryCard() }
        } else {
            // case: round 2-8 -> sanctuary phase
            selectSanctuaryCards()
        }
        rootService.botService.refreshAfterEndTurn()

    }

    private fun sendPhase2MessageCheck(){
        val game = rootService.currentGame
        checkNotNull(game)
        val gameState = game.gameState
        val activePlayer = gameState.playerList[gameState.currentPlayer]

        val lastRoundOnline = gameState.isOnline &&
                gameState.currentPhase == Phase.ENDING_EXPLORATION &&
                gameState.round == 8 && activePlayer.name == rootService.networkService.client?.playerName
        if(lastRoundOnline) {
            rootService.networkService.sendPhaseTwo(pickedSanctuaryCard, null)
        }

        if(gameState.currentPhase == Phase.ENDING_EXPLORATION &&
            activePlayer.name == rootService.networkService.client?.playerName && gameState.round < 8
        ) {

            rootService.networkService.sendPhaseTwo(pickedSanctuaryCard,activePlayer.handCards.last())
            rootService.networkService.updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            pickedSanctuaryCard = null
            println("end turn message after phase 2")
        }
    }

}
