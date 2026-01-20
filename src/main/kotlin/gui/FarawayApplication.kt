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

    val rootService = RootService()

    /** Scenes */
    private lateinit var mainMenuScene: MainMenuScene
    private lateinit var setPlayerOrderScene: SetPlayerOrderScene
    private lateinit var hostScene: HostScene
    private lateinit var lobbyScene: LobbyScene
    private val gameScene = GameScene(rootService)

    init {
        // Main Menu erstellen
        mainMenuScene = MainMenuScene(
            rootService = rootService,

            // HOT-SEAT SPIEL AUSWAHL
            // Wenn der Nutzer "Start New Game" -> HotSeat auswählt:
            onHotSeatSelected = { advanced ->
                // Szene zur Player-Reihenfolge erstellen
                setPlayerOrderScene = SetPlayerOrderScene(
                    rootService = rootService,
                    advanced = advanced,
                    onBackToMain = { showMenuScene(mainMenuScene) } // zurück ins Hauptmenü
                )

                // Szene registrieren & anzeigen
                rootService.addRefreshable(setPlayerOrderScene)
                showMenuScene(setPlayerOrderScene)
            },

            // ONLINE SPIEL AUSWAHL,
            // wenn der Nutzer Online-BGW-Net auswählt:
            onOnlineSelected = { advanced ->
                // Szene für Lobby/Room-Handling
                hostScene = HostScene(
                    rootService = rootService,
                    advanced = advanced,
                    onBackToMain = { showMenuScene(mainMenuScene) },

                    // Wenn ein Raum erstellt wurde (Host):
                    onCreatedRoom = { roomCode, adv ->
                        lobbyScene = LobbyScene(
                            rootService = rootService,
                            advanced = adv,
                            isHost = true,                        // Host darf Spiel starten
                            initialRoomCode = roomCode,
                            initialPlayerNames = listOf("Host"),  // eigener Name
                            onLeaveToMain = { showMenuScene(mainMenuScene) }
                        )
                        rootService.addRefreshable(lobbyScene)
                        showMenuScene(lobbyScene)
                    },

                    // Wenn ein Raum beigetreten wurde (Client):
                    onJoinedRoom = { roomCode, adv ->
                        lobbyScene = LobbyScene(
                            rootService = rootService,
                            advanced = adv,
                            isHost = false,                       // Client kann nicht starten
                            initialRoomCode = roomCode,
                            initialPlayerNames = listOf("You"),
                            onLeaveToMain = { showMenuScene(mainMenuScene) }
                        )
                        rootService.addRefreshable(lobbyScene)
                        showMenuScene(lobbyScene)
                    }
                )

                // HostScene anzeigen & refreshable registrieren
                rootService.addRefreshable(hostScene)
                showMenuScene(hostScene)
            },

            // SPIEL LADEN
            onLoadGame = {
                rootService.gameService.loadGame("save_1.json")
            },

            // APP BEENDEN
            onQuit = {
                exit()
            }
        )
        gameScene.onQuitGame = {
            this.showMenuScene(mainMenuScene)
        }

    rootService.addRefreshables(this, mainMenuScene, gameScene)
        showMenuScene(mainMenuScene)
    }

    override fun refreshAfterStartGame() {
        hideMenuScene()
        showGameScene(gameScene)
    }

    override fun refreshAfterLoadGame() {
        showGameScene(gameScene)
    }
}
