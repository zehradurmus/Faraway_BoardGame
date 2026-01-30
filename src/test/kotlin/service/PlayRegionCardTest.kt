package service

import kotlin.test.BeforeTest
import  entity.Card
import entity.Biome
import entity.Phase
import entity.PlayerType
import entity.Time
import entity.Wonders
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import service.network.ConnectionState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Test cases for the playRegionCard() method from the [PlayerActionService] class.
 */
class PlayRegionCardTest {

    private lateinit var rootService: RootService

    /**
     * Initializing the test environment by creating and setting up a new instance of [RootService].
     */
    @BeforeTest
    fun setup() {
        rootService = RootService()

        rootService.gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = mutableListOf("Alice", "Bob"),
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            false,
            null,
            null
        )

        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player= gameState.playerList[gameState.currentPlayer]


        val regionCard = Card(
            id = 1,
            sanctuary = false,
            biome = Biome.GREEN,
            time = Time(false, 5),
            wonders = Wonders(1, 0, 0),
            clue = false,
            quest = null
        )

        player.handCards.clear()
        player.playerRegionCards.clear()
        player.handCards.add(regionCard)

        game.undoStack.clear()
        game.redoStack.clear()

        val refreshableTest = RefreshableTest()
        rootService.addRefreshable(refreshableTest)

    }

    /**
     * Tests that a valid region card can be played successfully-
     */
    @Test
    fun testPlayRegionCardValid(){
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]
        val regionCard = player.handCards.first()


        assertDoesNotThrow{
            rootService.playerActionService.playRegionCard(regionCard)
        }

        assertFalse(player.handCards.contains(regionCard))
        assertTrue(player.playerRegionCards.contains(regionCard))
        assertEquals(regionCard, player.playerRegionCards.last())
        assertTrue (game.undoStack.isNotEmpty())
        assertTrue (game.redoStack.isEmpty())

    }

    /**
     * Tests that playing a region card when no game is active throws an exception.
     */
    @Test
    fun testPlayRegionCardNoGame(){
        val regionCard = Card(
            id = 2,
            sanctuary = false,
            biome = Biome.BLUE,
            time = Time(false, 1),
            wonders = Wonders(0, 0, 0),
            clue = false,
            quest = null
        )

        rootService.currentGame = null

        assertThrows<IllegalStateException>{
            rootService.playerActionService.playRegionCard(regionCard)
        }
    }

    /**
     * Tests that playing a region card not in the player's hand throws an exception
     */
    @Test
    fun testPlayRegionCardNotInHand(){
        val invalidRegionCard = Card(
            id = 2,
            sanctuary = false,
            biome = Biome.RED,
            time = Time(true, 3),
            wonders = Wonders(0, 1, 0),
            clue = false,
            quest = null
        )

        assertThrows<IllegalArgumentException>{
            rootService.playerActionService.playRegionCard(invalidRegionCard)
        }
    }

    /**
     * Tests that playing a sanctuary card instead of region card is not allowed
     */
    @Test
    fun testPlayRegionCardWithSanctuaryCard(){
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        val sanctuaryCard = Card(
            id = 2,
            sanctuary = true,
            biome = Biome.NONE,
            time = Time(false, 1),
            wonders = Wonders(0, 0, 0),
            clue = false,
            quest = null
        )

        player.handCards.clear()
        player.handCards.add(sanctuaryCard)

        assertThrows<IllegalArgumentException>{
            rootService.playerActionService.playRegionCard(sanctuaryCard)
        }

    }


    /**
     * Tests that playing a region card in online mode doesn't store undo states.
     */
    @Test
    fun testPlayRegionCardOnline(){
        rootService.gameService.startGame(
            isOnline = true,
            advanced = false,
            random = false,
            playerNames = mutableListOf("Alice", "Bob"),
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            false,
            null,
            null
        )

        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        val regionCard = Card(
            id = 2,
            sanctuary = false,
            biome = Biome.YELLOW,
            time = Time(false, 4),
            wonders = Wonders(0, 0, 1),
            clue = false,
            quest = null
        )

        player.handCards.clear()
        player.handCards.add(regionCard)
        player.playerRegionCards.add(regionCard)

        game.undoStack.clear()
        game.redoStack.clear()
        rootService.networkService.updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
        rootService.playerActionService.playRegionCard(regionCard)

        assertFalse(player.handCards.contains(regionCard))
        assertTrue (game.undoStack.isEmpty())
        assertTrue (game.redoStack.isEmpty())
    }

    /**
     * Tests that a player can't play more than one region card per round.
     */
    @Test
    fun testPlayRegionCardAlreadyPlayed(){
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        val firstCard =Card(
            id = 1,
            sanctuary = false,
            biome = Biome.YELLOW,
            time = Time(false, 2),
            wonders = Wonders(0, 0, 0),
            clue = false,
            quest = null
        )

        val secondCard =Card(
            id = 2,
            sanctuary = false,
            biome = Biome.BLUE,
            time = Time(false, 4),
            wonders = Wonders(0, 0, 0),
            clue = false,
            quest = null
        )

        player.handCards.clear()
        player.playerRegionCards.clear()

        player.playedRegion = firstCard

        player.handCards.add(secondCard)

        assertThrows<IllegalArgumentException>{
            rootService.playerActionService.playRegionCard(secondCard)
        }
    }

    /**
     *Tests playing a region card online during a player's turn and when the network is in the correct state.
     */
    @Test
    fun testPlayRegionCardOnlineOurTurn(){
        rootService.gameService.startGame(
            isOnline = true,
            advanced = false,
            random = false,
            playerNames = mutableListOf("Alice", "Bob"),
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            false,
            null,
            null
        )

        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]



        val regionCard = Card(
            id = 10,
            sanctuary = false,
            biome = Biome.GREEN,
            time = Time(false, 4),
            wonders = Wonders(0, 0, 1),
            clue = false,
            quest = null
        )

        player.handCards.clear()
        player.playerRegionCards.clear()
        player.handCards.add(regionCard)


        rootService.networkService.updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)

        rootService.playerActionService.playRegionCard(regionCard)

        assertFalse(player.handCards.contains(regionCard))
        assertTrue (player.playerRegionCards.contains(regionCard))

    }

    /**
     * Tests playing a region card online when it's not the player's turn.
     */
    @Test
    fun testPlayRegionCardOnlineNotOurTurn(){
        rootService.gameService.startGame(
            isOnline = true,
            advanced = false,
            random = false,
            playerNames = mutableListOf("Alice", "Bob"),
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            false,
            null,
            null
        )

        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        val regionCard = Card(
            id = 10,
            sanctuary = false,
            biome = Biome.GREEN,
            time = Time(false, 4),
            wonders = Wonders(0, 0, 1),
            clue = false,
            quest = null
        )

        player.handCards.clear()
        player.playerRegionCards.clear()

        player.playedRegion = null

        player.handCards.add(regionCard)

        rootService.networkService.updateConnectionState(ConnectionState.DISCONNECTED)

        rootService.playerActionService.playRegionCard(regionCard)
    }

    /**
     * Tests playing a region card when the game is not in the exploration phase
     */
    @Test
    fun testPlayRegionCardWrongPhase(){
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        gameState.currentPhase = Phase.ENDING_EXPLORATION

        val regionCard = Card(
            id = 10,
            sanctuary = false,
            biome = Biome.GREEN,
            time = Time(false, 4),
            wonders = Wonders(0, 0, 1),
            clue = false,
            quest = null
        )

        assertThrows<IllegalArgumentException>{
            rootService.playerActionService.playRegionCard(regionCard)
        }
    }
}



