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
            playerNames = mutableListOf("Asya", "Veronika")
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
     * Tests that selecting advanced hand cards when no active game exists
     * results in an exception.
     */
    @Test
    fun testPickAdvancedHandCardsNoGame() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]
        val cards = player.advancedHandCards.toList()

        rootService.currentGame = null

        assertThrows<IllegalArgumentException> {
            rootService.playerActionService.pickAdvancedHandCards(
                player,
                cards[0],
                cards[1],
                cards[2]
            )
        }
    }
}
