package service

import entity.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Tests for the [GameService.loadGame] functionality
 */
class LoadGameTest {

    private lateinit var rootService: RootService
    private lateinit var gameService: GameService
    private val testFileName = "test_load_game.json"
    private val testPath = "src/main/resources/saves/$testFileName"
    /**
     * Initializing the test environment by creating and setting up a new instance of [RootService].
     */
    @BeforeEach
    fun setUp() {
        rootService = RootService()
        gameService = GameService(rootService)
        // Clear previous things from test
        File(testPath).delete()

        val refreshableTest = RefreshableTest()
        rootService.addRefreshable(refreshableTest)
    }

    /**
     * Verifies that a valid JSON file is correctly deserialized and the
     * [rootService.currentGame] is updated.
     */
    @Test
    fun testLoadGameSuccess() {
        //Create a file to load
        val originalState = GameState(0, 5, false, 1, true, false)
        val originalGame = Faraway(originalState)
        val jsonString = Json.encodeToString(originalGame)

        val file = File(testPath)
        file.parentFile?.mkdirs()
        file.writeText(jsonString)

        // Execute
        gameService.loadGame(testFileName)

        // Assert
        val loadedGame = rootService.currentGame
        assertNotNull(loadedGame)
        assertEquals(5, loadedGame.gameState.round, "Round should be 5 as saved.")
        assertTrue(loadedGame.gameState.random, "Random flag should be true as saved.")

        file.delete()
    }

    /**
     * Verifies that [IllegalArgumentException] is thrown when the file does not exist.
     */
    @Test
    fun testLoadGameFileNotFound() {
        assertFailsWith<IllegalArgumentException> {
            gameService.loadGame("this_file_really_does_not_exist.json")
        }
    }
}