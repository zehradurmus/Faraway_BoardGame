package gui

import service.RootService
import tools.aqua.bgw.core.BoardGameApplication

/**
 * Represents the main application for the SoPra board game.
 * The application initializes the RootService and displays the GameScene.
 */
class SopraApplication : BoardGameApplication("SoPra Game") {

    private val rootService = RootService()
    private val gameScene = GameScene(rootService)

    init {
        // Refreshables registrieren
        rootService.addRefreshable(gameScene)

        // GameScene anzeigen
        showGameScene(gameScene)

        // test gamestart
        rootService.gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = mutableListOf(
                "pedri ",
                "yamal",
                "rapha",
                "fermin",
                "gavi"
            )
        )
    }
}
