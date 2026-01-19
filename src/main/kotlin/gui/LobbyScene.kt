package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual

/**
 * [LobbyScene] representing the online lobby of a network game using BGW-Net.
 *
 * This scene is shown after a room has been created or joined. It displays the
 * current room code and the list of currently connected players. While in this lobby:
 *
 * - The host may start the game (if 2–6 players are present).
 * - Non-host players must wait until the host starts.
 * - Players may leave the lobby and return to the main menu.
 *
 * The lobby does not perform networking logic by itself. Instead, changes to
 * room membership (e.g., join/leave events) are propagated externally via
 * [updateLobby].
 *
 * According to project requirements:
 * - Online mode corresponds to BGW-Net operation.
 * - Player order follows join order (no randomization here).
 * - Advanced mode configuration is forwarded to the game start.
 * - Mixed online/hot-seat play is not allowed.
 * - Undo/Redo and Save/Load features are disabled for online games.
 *
 * @param rootService Access to application services and refresh notifications.
 * @param advanced Whether the game is played in the advanced variant (5-card start).
 * @param isHost Whether this client is the host of the room.
 * @param initialRoomCode Room code string shown when entering the lobby.
 * @param initialPlayerNames Names of the players currently in the lobby.
 * @param onLeaveToMain Callback executed when the player leaves the lobby.
 */

class LobbyScene(
    private val rootService: RootService,
    private val advanced: Boolean,
    private val isHost: Boolean,
    initialRoomCode: String,
    initialPlayerNames: List<String>,
    private val onLeaveToMain: () -> Unit
) : MenuScene(950, 700), Refreshable {

    private val sceneW = 950
    private val centerX get() = sceneW / 2

    private val maxPlayers = 6
    private var roomCode: String = initialRoomCode
    private val playerNames: MutableList<String> = initialPlayerNames.toMutableList()

    private val titleLabel = Label(
        width = sceneW,
        height = 60,
        posX = 0,
        posY = 80,
        text = "Online Lobby",
        font = Font(size = 32, color = Color.WHITE)
    ).apply {
        visual = ColorVisual(0, 0, 0, 160)
    }

    private val infoLabel = Label(
        width = sceneW,
        height = 30,
        posX = 0,
        posY = 140,
        text = "Advanced: ${if (advanced) "ON" else "OFF"}",
        font = Font(size = 18, color = Color.WHITE)
    )

    private val roomCodeLabel = Label(
        width = 400,
        height = 40,
        posX = centerX - 200,
        posY = 170,
        text = "Room Code: $roomCode",
        font = Font(size = 22, color = Color.BLACK)
    ).apply {
        visual = ColorVisual(255, 255, 255, 220)
    }

    // 6 Labels für die Spielerliste
    private val playerLabels: List<Label> = List(maxPlayers) { index ->
        val baseY = 220
        val rowHeight = 30
        val spacing = 6
        Label(
            width = 520,
            height = 30,
            posX = centerX - 260,
            posY = baseY + index * (rowHeight + spacing),
            text = ""
        ).apply {
            font = Font(size = 18, color = Color.WHITE)
            visual = ColorVisual(0, 0, 0, 150)
            isVisible = false
        }
    }

    private fun rebuildPlayerList() {
        for (i in 0 until maxPlayers) {
            val label = playerLabels[i]
            if (i < playerNames.size) {
                label.text = "${i + 1}. ${playerNames[i]}"
                label.isVisible = true
            } else {
                label.isVisible = false
            }
        }
        startButton.isDisabled = !isHost || playerNames.size !in 2..6
    }

    val startButton = Button(
        width = 220,
        height = 50,
        posX = sceneW - 260,
        posY = 600,
        text = "Start Game"
    ).apply {
        visual = ColorVisual(80, 200, 120, 230)
        font = Font(size = 20, color = Color.WHITE)
        isDisabled = !isHost || playerNames.size !in 2..6
        onMouseClicked = {
            if (isHost) {
                rootService.gameService.startGame(
                    isOnline = true,
                    advanced = advanced,
                    random = false, // KEIN Random in der Online-Lobby
                    playerNames = playerNames.toMutableList(),
                    true,
                    null,
                    null,
                )
            }
        }
    }

    val leaveButton = Button(
        width = 180,
        height = 45,
        posX = sceneW - 260,
        posY = 540,
        text = "Leave Lobby"
    ).apply {
        visual = ColorVisual(221, 80, 80, 230)
        font = Font(size = 18, color = Color.WHITE)
        onMouseClicked = {
            // später: NetworkService
            onLeaveToMain()
        }
    }

    init {
        background = ImageVisual("MainMenuBackground.png") // oder net-players-list-created.png
        addComponents(
            titleLabel,
            infoLabel,
            roomCodeLabel,
            *playerLabels.toTypedArray(),
            startButton,
            leaveButton
        )
        rebuildPlayerList()
    }

    /**
     * Vom Network-Service aufrufbar, wenn sich die Lobby ändert.
     */
    fun updateLobby(newRoomCode: String = roomCode, newPlayers: List<String>) {
        roomCode = newRoomCode
        roomCodeLabel.text = "Room Code: $roomCode"
        playerNames.clear()
        playerNames.addAll(newPlayers.take(maxPlayers))
        rebuildPlayerList()
    }
}
