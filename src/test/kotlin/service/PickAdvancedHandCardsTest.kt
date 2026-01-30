package service

import entity.*
import kotlin.test.*
import org.junit.jupiter.api.assertThrows

/**
 * This class tests the function
 * [RootService.playerActionService.pickAdvancedHandCards].
 *
 * The method is used in advanced mode, where a player receives multiple
 * advanced hand cards and must select exactly three of them to keep.
 *
 * The tests cover valid selection, invalid card selection, duplicate cards,
 * and the case where no active game exists.
 */
class PickAdvancedHandCardsTest {

    private lateinit var rootService: RootService

    /**
     * Sets up a new game in advanced mode with two players.
     *
     * The current player receives three cards in their advanced hand,
     * which are used for testing the selection logic.
     */
    @BeforeTest
    fun setup() {
        rootService = RootService()

        rootService.gameService.startGame(
            isOnline = false,
            advanced = true,
            random = false,
            playerNames = mutableListOf("Asya", "Veronika"),
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            false,
            null,
            null
        )

        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        val card1 = Card(1, false, Biome.GREEN, Time(false, 1), Wonders(0, 0, 0), false, null)
        val card2 = Card(2, false, Biome.RED, Time(false, 1), Wonders(0, 0, 0), false, null)
        val card3 = Card(3, false, Biome.BLUE, Time(false, 1), Wonders(0, 0, 0), false, null)

        player.advancedHandCards.clear()
        player.handCards.clear()
        player.advancedHandCards.addAll(listOf(card1, card2, card3))


        val refreshableTest = RefreshableTest()
        rootService.addRefreshable(refreshableTest)
    }

    /**
     * Tests that a player can successfully select three valid and distinct
     * cards from their advanced hand cards.
     */
    @Test
    fun testPickAdvancedHandCardsValid() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]
        val cards = player.advancedHandCards.toList()

        rootService.playerActionService.pickAdvancedHandCards(
            player,
            cards[0],
            cards[1],
            cards[2]
        )

        assertEquals(3, player.handCards.size)
        assertTrue(player.handCards.containsAll(cards))
        assertTrue(player.advancedHandCards.isEmpty())
    }

    /**
     * Tests that selecting a card which is not part of the player's
     * advanced hand cards results in an exception.
     */
    @Test
    fun testPickAdvancedHandCardsCardNotInAdvancedHand() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]
        val cards = player.advancedHandCards.toList()

        val invalidCard = Card(
            999, false, Biome.NONE, Time(false, 0), Wonders(0, 0, 0), false, null
        )

        assertThrows<IllegalArgumentException> {
            rootService.playerActionService.pickAdvancedHandCards(
                player,
                cards[0],
                cards[1],
                invalidCard
            )
        }
    }

    /**
     * Tests that selecting the same card multiple times
     * is not allowed and throws an exception.
     */
    @Test
    fun testPickAdvancedHandCardsDuplicateCards() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]
        val card = player.advancedHandCards.first()

        assertThrows<IllegalArgumentException> {
            rootService.playerActionService.pickAdvancedHandCards(
                player,
                card,
                card,
                card
            )
        }
    }

    /**
     * Tests that picking advanced hand cards stores an undo state
     * when the game is played offline.
     */
    @Test
    fun testPickAdvancedHandCardsStoresUndoOffline() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]
        val cards = player.advancedHandCards.toList()

        game.undoStack.clear()
        game.redoStack.clear()

        rootService.playerActionService.pickAdvancedHandCards(
            player,
            cards[0],
            cards[1],
            cards[2]
        )

        assertTrue(game.undoStack.isNotEmpty())
        assertTrue(game.redoStack.isEmpty())
    }

    /**
     * Tests that the remaining advanced hand cards are placed
     * at the bottom of the region cards stack.
     */
    @Test
    fun testRemainingAdvancedCardsGoToRegionStack() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        val card4 = Card(4, false, Biome.YELLOW, Time(false, 1), Wonders(0,0,0), false, null)
        val card5 = Card(5, false, Biome.GREEN, Time(false, 1), Wonders(0,0,0), false, null)

        player.advancedHandCards.addAll(listOf(card4, card5))

        val initialRegionStackSize = gameState.regionCardsStack.size
        val cards = player.advancedHandCards.toList()

        rootService.playerActionService.pickAdvancedHandCards(
            player,
            cards[0],
            cards[1],
            cards[2]
        )

        assertEquals(
            initialRegionStackSize + 2,
            gameState.regionCardsStack.size
        )

        assertTrue(gameState.regionCardsStack.containsAll(listOf(card4, card5)))
    }

    /**
     * Tests that the game switches to EXPLORING_REGION phase
     * when all players have selected their advanced hand cards.
     */
    @Test
    fun testPhaseSwitchAfterAllPlayersReady() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        for (player in gameState.playerList) {
            player.handCards.clear()
            player.advancedHandCards.clear()

            val cards = listOf(
                Card(10, false, Biome.GREEN, Time(false, 1), Wonders(0,0,0), false, null),
                Card(11, false, Biome.RED, Time(false, 1), Wonders(0,0,0), false, null),
                Card(12, false, Biome.BLUE, Time(false, 1), Wonders(0,0,0), false, null)
            )
            player.advancedHandCards.addAll(cards)
        }

        rootService.playerActionService.pickAdvancedHandCards(
            gameState.playerList[0],
            gameState.playerList[0].advancedHandCards[0],
            gameState.playerList[0].advancedHandCards[1],
            gameState.playerList[0].advancedHandCards[2],
        )

        rootService.playerActionService.pickAdvancedHandCards(
            gameState.playerList[1],
            gameState.playerList[1].advancedHandCards[0],
            gameState.playerList[1].advancedHandCards[1],
            gameState.playerList[1].advancedHandCards[2],
        )

        assertEquals(Phase.EXPLORING_REGION, gameState.currentPhase)
        assertEquals(0, gameState.currentPlayer)
    }


    /**
     * Tests that the current player switches after a selection
     * in offline mode.
     */
    @Test
    fun testCurrentPlayerSwitchesOffline() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[0]

        val cards = player.advancedHandCards.toList()

        rootService.playerActionService.pickAdvancedHandCards(
            player,
            cards[0],
            cards[1],
            cards[2]
        )

        assertEquals(1, gameState.currentPlayer)
    }

    /**
     * Tests that picking advanced hand cards when there is no active game throws an exception.
     */
    @Test
    fun testPickAdvancedHandCardsNoGame() {
        val game = checkNotNull(rootService.currentGame)
        val player = game.gameState.playerList[game.gameState.currentPlayer]
        rootService.currentGame = null

        val cards = player.advancedHandCards.toList()

        assertThrows<IllegalStateException> {
            rootService.playerActionService.pickAdvancedHandCards(
                player,
                cards[0],
                cards[1],
                cards[2]
            )
        }
    }
}
