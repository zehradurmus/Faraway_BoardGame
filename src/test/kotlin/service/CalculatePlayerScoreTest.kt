package service

import entity.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Test cases for the CalculatePlayerScore() method from the [GameService] class.
 */
class CalculatePlayerScoreTest {

    private lateinit var rootService: RootService
    private lateinit var playerActionService: PlayerActionService
    /**
     * Initializing the test environment by creating and setting up a new instance of [RootService].
     */
    @BeforeEach
    fun setup() {
        rootService = RootService()
        playerActionService = rootService.playerActionService

        // Start a standard game with 2 players (Alice, Bob)
        rootService.gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = mutableListOf(
                "Alice", "Bob", "Charlie","David", "Eva", "Frank"
            ),playerTypes = mutableListOf(
                PlayerType.PLAYER,
                PlayerType.PLAYER,
                PlayerType.PLAYER,
                PlayerType.PLAYER,
                PlayerType.PLAYER,
                PlayerType.PLAYER
            ),
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )
    }
    /**
     * Tests point adding in 6 different quest type is valid
     */
    @Test
    fun testCalculatePlayerScoreValid1() {
        val game = checkNotNull(rootService.currentGame)
        val gameService = rootService.gameService
        val gameState = game.gameState

        val alice = gameState.playerList.first { it.name == "Alice" }
        val bob = gameState.playerList.first { it.name == "Bob" }
        val charlie = gameState.playerList.first { it.name == "Charlie" }
        val david = gameState.playerList.first { it.name == "David" }
        val eva = gameState.playerList.first { it.name == "Eva" }
        val frank = gameState.playerList.first { it.name == "Frank" }

        // Clean player areas
        listOf(alice, bob,charlie,david,eva,frank).forEach { player ->
            player.playerRegionCards.clear()
            player.playerSanctuaryCards.clear()
            player.cardsScore.clear()
        }

        val allCards = gameService.loadAllCards()
        fun card(id: Int): Card =
            allCards.firstOrNull { it.id == id }
                ?: error("Test card with id=$id not found in faraway_cards_v2.json")

        //clue
        alice.playerRegionCards.addAll(listOf(
            card(10),
            card(11),
            card(14)
        ))
        //night
        bob.playerRegionCards.addAll(listOf(
            card(9),
            card(20),
            card(22)
        ))
        //animal
        charlie.playerRegionCards.addAll(listOf(
            card(15),
            card(17),
            card(34)
        ))
        //mineral
        david.playerRegionCards.addAll(listOf(
            card(12),
            card(16),
            card(37)
        ))
        //plant
        eva.playerRegionCards.addAll(listOf(
            card(18),
            card(40),
            card(55)
        ))
        //biomi all
        frank.playerRegionCards.addAll(listOf(
            card(34),
            card(0),
            card(1),
            card(17)
        ))



        val aliceTotal = gameService.calculatePlayerScore(alice)
        val bobTotal = gameService.calculatePlayerScore(bob)
        val charlieTotal = gameService.calculatePlayerScore(charlie)
        val davidTotal = gameService.calculatePlayerScore(david)
        val evaTotal = gameService.calculatePlayerScore(eva)
        val frankTotal = gameService.calculatePlayerScore(frank)


        assertEquals(4, aliceTotal, "Alice total fame should be 4.")
        assertEquals(6, bobTotal, "Bob total fame should be 6.")
        assertEquals(6, charlieTotal, "charlie total fame should be 4.")
        assertEquals(4, davidTotal, "david total fame should be 6.")
        assertEquals(6, evaTotal, "eva total fame should be 4.")
        assertEquals(10, frankTotal, "frank total fame should be 6.")

    }
    /**
     * Tests point adding in mixed quest type is valid
     * also if showResult() does its job
     */
    @Test
    fun testCalculatePlayerScoreValidWithShowResult() {
        val game = checkNotNull(rootService.currentGame)
        val gameService = rootService.gameService
        val gameState = game.gameState

        gameState.round = 8

        val alice = gameState.playerList.first { it.name == "Alice" }
        val bob = gameState.playerList.first { it.name == "Bob" }
        val charlie = gameState.playerList.first { it.name == "Charlie" }
        val david = gameState.playerList.first { it.name == "David" }
        val eva = gameState.playerList.first { it.name == "Eva" }
        val frank = gameState.playerList.first { it.name == "Frank" }

        // Clean player areas
        listOf(alice, bob,charlie,david,eva,frank).forEach { player ->
            player.playerRegionCards.clear()
            player.playerSanctuaryCards.clear()
            player.cardsScore.clear()
        }

        val allCards = gameService.loadAllCards()
        fun card(id: Int): Card =
            allCards.firstOrNull { it.id == id }
                ?: error("Test card with id=$id not found in faraway_cards_v2.json")

        //blue yellow
        alice.playerRegionCards.addAll(listOf(
            card(26),
            card(45),
            card(46)
        ))
        //green yellow
        bob.playerRegionCards.addAll(listOf(
            card(24),
            card(19),
            card(43)
        ))
        //pre request mineral
        charlie.playerRegionCards.addAll(listOf(
            card(20),
            card(23),
            card(16)
        ))
        //sanctuary adds fame
        david.playerRegionCards.addAll(listOf(
            card(12),
            card(16),
            card(37)
        ))
        david.playerSanctuaryCards.add(card(106))

        //pre request and red yellow
        eva.playerRegionCards.addAll(listOf(
            card(46),
            card(47),
            card(55)
        ))
        //big board
        frank.playerRegionCards.addAll(listOf(
            card(50),
            card(54),
            card(1),
            card(6),

        ))
        frank.playerSanctuaryCards.add(card(85))






        val aliceTotal = gameService.calculatePlayerScore(alice)
        val bobTotal = gameService.calculatePlayerScore(bob)
        val charlieTotal = gameService.calculatePlayerScore(charlie)
        val davidTotal = gameService.calculatePlayerScore(david)
        val evaTotal = gameService.calculatePlayerScore(eva)
        val frankTotal = gameService.calculatePlayerScore(frank)

        assertEquals(3, aliceTotal, "Alice total fame should be 3.")
        assertEquals(3, bobTotal, "Bob total fame should be 3.")
        assertEquals(8, charlieTotal, "charlie total fame should be 8.")
        assertEquals(9, davidTotal, "david total fame should be 9.")
        assertEquals(6, evaTotal, "eva total fame should be 6.")
        assertEquals(23, frankTotal, "frank total fame should be 23.")


        assertEquals(6, gameService.showResults(gameState).size)
        assertEquals("Frank", gameState.winner, "Winner should be Frank")


    }

}
