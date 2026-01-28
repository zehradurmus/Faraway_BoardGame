package gui

import entity.PlayerType
import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.BoardGameApplication

/**
 * Main application for Faraway.
 *
 * Creates RootService and all scenes and controls scene switching.
 */
class FarawayApplication :
    BoardGameApplication("Faraway"), Refreshable {

    val rootService = RootService()

    private lateinit var mainMenuScene: MainMenuScene
    private lateinit var setPlayerOrderScene: SetPlayerOrderScene
    private lateinit var hostScene: HostScene
    private lateinit var lobbyScene: LobbyScene
    private lateinit var waitingForHostScene: WaitingForHostScene
    private val gameScene = GameScene(rootService)
    private val resultMenuScene = ResultMenuScene(rootService)


    private val advancedSelectionScene = AdvancedSelectionScene(rootService)
    private val winnerScene = WinnerScene(
        rootService = rootService,
        onShowResults = {
            showGameScene(resultMenuScene)
        }
    )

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
                    onBackToMain = {
                        rootService.networkService.disconnect()
                        showMenuScene(mainMenuScene)
                    },
                    onCreatedRoom = { roomCode ->
                        val initialNames = rootService.networkService.client?.allPlayerNames?:
                            listOf(rootService.networkService.client?.playerName ?: "Host")
                        val initialTypes = MutableList(initialNames.size) { PlayerType.PLAYER }

                        if (initialTypes.isNotEmpty()) {
                            initialTypes[0] = rootService.networkService.myLocalPlayerType
                        }

                        lobbyScene = LobbyScene(
                            rootService = rootService,
                            advancedInitial = false,
                            isHost = true,
                            initialRoomCode = roomCode,
                            initialPlayerNames = initialNames,
                            initialPlayerTypes = initialTypes,
                            onLeaveToMain = {
                                rootService.networkService.disconnect()
                                showMenuScene(mainMenuScene)
                            }
                        )
                        rootService.networkService.onPlayerListUpdated = { names ->
                            lobbyScene.updateLobby(newNames = names)
                        }
                        rootService.addRefreshable(lobbyScene)
                        showMenuScene(lobbyScene)
                    },
                    onJoinedRoom = { roomCode ->
                        waitingForHostScene = WaitingForHostScene(
                            roomCode = roomCode,
                            onLeaveToMain = {
                                rootService.networkService.disconnect()
                                showMenuScene(mainMenuScene)
                            }
                        )
                        rootService.addRefreshable(waitingForHostScene)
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

        rootService.addRefreshables(
            this,
            mainMenuScene,
            gameScene,
            advancedSelectionScene,
            resultMenuScene,
            winnerScene
        )



        showMenuScene(mainMenuScene)
    }

    override fun refreshAfterStartGame() {
        hideMenuScene()
        val game = rootService.currentGame ?: return
        if (game.gameState.advanced) {
            this.showGameScene(advancedSelectionScene)
        } else {
            this.showGameScene(gameScene)
        }
    }

    override fun refreshAfterLoadGame() {
        hideMenuScene()
        showGameScene(gameScene)
    }

    override fun refreshAfterAdvancedSelectionFinished() {
        this.showGameScene(gameScene)
    }
    override fun refreshAfterGameEnd() {
        showGameScene(winnerScene)
    }
}
