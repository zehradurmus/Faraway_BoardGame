package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.BoardGameApplication


class FarawayApplication :
    BoardGameApplication("Faraway"), Refreshable {

    private val rootService = RootService()

    private lateinit var mainMenuScene: MainMenuScene
    private lateinit var setPlayerOrderScene: SetPlayerOrderScene
    private lateinit var hostScene: HostScene
    private lateinit var waitingForHostScene: WaitingForHostScene
    private val gameScene = GameScene(rootService)

    init {
        mainMenuScene = MainMenuScene(
            rootService = rootService,

            onLocal = {
                setPlayerOrderScene = SetPlayerOrderScene(
                    rootService = rootService,
                    onBackToMain = { showMenuScene(mainMenuScene) }
                )
                rootService.addRefreshable(setPlayerOrderScene)
                showMenuScene(setPlayerOrderScene)
            },

            onHost = {
                hostScene = HostScene(
                    rootService = rootService,
                    onBackToMain = { showMenuScene(mainMenuScene) },
                    onJoinGame = { playerName: String, sessionId: String ->
                        waitingForHostScene = WaitingForHostScene(
                            roomCode = sessionId,
                            onLeaveToMain = { showMenuScene(mainMenuScene) }
                        )
                        showMenuScene(waitingForHostScene)
                    }
                )
                rootService.addRefreshable(hostScene)
                showMenuScene(hostScene)
            },

            onLoadGame = {
                rootService.gameService.loadGame("save_1.json")
                showGameScene(gameScene)
            },

            onExit = {
                exit()
            }
        )

        gameScene.onQuitGame = {
            showMenuScene(mainMenuScene)
        }

        rootService.addRefreshables(this, mainMenuScene, gameScene)
        showMenuScene(mainMenuScene)
    }

    override fun refreshAfterStartGame() {
        hideMenuScene()
        showGameScene(gameScene)
    }

    override fun refreshAfterLoadGame() {
        hideMenuScene()
        showGameScene(gameScene)
    }
}
