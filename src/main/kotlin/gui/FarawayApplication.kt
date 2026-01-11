package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.BoardGameApplication

/**
 * Hauptanwendung für FARAWAY.
 * Verwaltet RootService und alle Scenes.
 */
class FarawayApplication :
    BoardGameApplication("Faraway"), Refreshable {

    /** Service-Zentrale */
    val rootService = RootService()

    /** Scenes */
    private lateinit var mainMenuScene: MainMenuScene
    private lateinit var setPlayerOrderScene: SetPlayerOrderScene
    private lateinit var hostScene: HostScene
    private lateinit var lobbyScene: LobbyScene

    init {
        mainMenuScene = MainMenuScene(
            rootService = rootService,
            onHotSeatSelected = { advanced ->
                setPlayerOrderScene = SetPlayerOrderScene(
                    rootService = rootService,
                    advanced = advanced,
                    onBackToMain = { showMenuScene(mainMenuScene) }
                )
                rootService.addRefreshable(setPlayerOrderScene)
                showMenuScene(setPlayerOrderScene)
            },
            onOnlineSelected = { advanced ->
                hostScene = HostScene(
                    rootService = rootService,
                    advanced = advanced,
                    onBackToMain = { showMenuScene(mainMenuScene) },
                    onCreatedRoom = { roomCode, adv ->
                        lobbyScene = LobbyScene(
                            rootService = rootService,
                            advanced = adv,
                            isHost = true,                          // ⬅ Host!
                            initialRoomCode = roomCode,
                            initialPlayerNames = listOf("Host"),    // z.B. "Host"
                            onLeaveToMain = { showMenuScene(mainMenuScene) }
                        )
                        rootService.addRefreshable(lobbyScene)
                        showMenuScene(lobbyScene)
                    },
                    onJoinedRoom = { roomCode, adv ->
                        // Client tritt Raum bei → Lobby als Client
                        lobbyScene = LobbyScene(
                            rootService = rootService,
                            advanced = adv,
                            isHost = false,
                            initialRoomCode = roomCode,
                            initialPlayerNames = listOf("You"),
                            onLeaveToMain = { showMenuScene(mainMenuScene) }
                        )
                        rootService.addRefreshable(lobbyScene)
                        showMenuScene(lobbyScene)
                    }
                )
                rootService.addRefreshable(hostScene)
                showMenuScene(hostScene)
            },
            onLoadGame = {
                // TODO: später loadGame-Dialog
            },
            onQuit = {
                exit()
            }
        )

        rootService.addRefreshables(this, mainMenuScene)
        showMenuScene(mainMenuScene)
    }
}
