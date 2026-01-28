package gui

import entity.PlayerType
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
 * Online lobby scene that shows the room code and connected players.
 * Hosts can toggle advanced mode and start the game, clients wait for the host.
 * Players can leave the lobby and return to the main menu.
 */
class LobbyScene(
    private val rootService: RootService,
    advancedInitial: Boolean,
    private val isHost: Boolean,
    initialRoomCode: String,
    initialPlayerNames: List<String>,
    initialPlayerTypes: List<PlayerType>,
    private val onLeaveToMain: () -> Unit
) : MenuScene(1200, 800), Refreshable {

    private val sceneW = 1200
    private val centerX get() = sceneW / 2
    private val maxPlayers = 6

    private val roomCode: String = initialRoomCode
    private val playerNames: MutableList<String> = initialPlayerNames.toMutableList()
    private val playerTypes: MutableList<PlayerType> = initialPlayerTypes.toMutableList()

    private var advanced: Boolean = advancedInitial

    private val titleLabel = Label(
        width = sceneW,
        height = 60,
        posX = 0,
        posY = 80,
        text = "ONLINE LOBBY",
        font = Font(size = 30, color = Color.WHITE)
    ).apply {
        visual = ColorVisual(0, 0, 0, 160)
    }

    private val roomCodeLabel = Label(
        width = 420,
        height = 40,
        posX = centerX - 210,
        posY = 190,
        text = "Room Code: $roomCode",
        font = Font(size = 22, color = Color(40, 40, 40))
    ).apply {
        visual = ColorVisual(255, 255, 255, 220)
    }

    private val playerLabels: List<Label> = List(maxPlayers) { index ->
        Label(
            width = 420,
            height = 35,
            posX = centerX - 210,
            posY = 240 + index * 40,
            text = ""
        ).apply {
            font = Font(size = 18, color = Color.WHITE)
            visual = ColorVisual(0, 0, 0, 150)
            isVisible = false
        }
    }

    private val upButtons: List<Button> = List(maxPlayers) { index ->
        Button(
            width = 40,
            height = 35,
            posX = centerX + 220,
            posY = 240 + index * 40,
            text = "↑",
            font = Font(size = 20, color = Color.WHITE),
            visual = ColorVisual(100, 100, 220, 230)
        ).apply {
            isVisible = false
        }
    }

    private val downButtons: List<Button> = List(maxPlayers) { index ->
        Button(
            width = 40,
            height = 35,
            posX = centerX + 270,
            posY = 240 + index * 40,
            text = "↓",
            font = Font(size = 20, color = Color.WHITE),
            visual = ColorVisual(100, 100, 220, 230)
        ).apply {
            isVisible = false
        }
    }

    private val startButton: Button? =
        if (isHost) Button(
            width = 260,
            height = 50,
            posX = centerX - 130,
            posY = 480.0,
            text = "START GAME"
        ).apply {
            visual = ColorVisual(230, 120, 40)
            font = Font(size = 22, color = Color(30, 15, 10))
            isDisabled = false
            onMouseClicked = {
                if (!isDisabled) {
                    val playerNames = rootService.networkService.client?.allPlayerNames
                    val playerTypes = initialPlayerTypes.toMutableList()
                    checkNotNull(playerNames)
                    rootService.networkService.startNewHostedGame(playerNames, playerTypes, advanced)
                }
            }
        } else null

    private val randomizeButton: Button? =
        if (isHost) Button(
            width = 160,
            height = 40,
            posX = centerX - 130 - 10 - 160,
            posY = 485.0,
            text = "Randomize"
        ).apply {
            onMouseClicked = {
                randomizeOrder()
            }
        } else null


    private val advancedButton: Button? =
        if (isHost) Button(
            width = 160,
            height = 40,
            posX = centerX + 130 + 10,
            posY = 485.0,
            text = ""
        ).apply {
            onMouseClicked = {
                advanced = !advanced
                updateAdvancedVisual()
            }
        } else null

    private fun updateAdvancedVisual() {
        advancedButton?.apply {
            text = "Advanced: " + if (advanced) "ON" else "OFF"
            visual = if (advanced) {
                ColorVisual(150, 90, 200)
            } else {
                ColorVisual(240, 240, 240)
            }
            font = Font(size = 16, color = Color(40, 40, 40))
        }
    }

    private val waitingLabel: Label? =
        if (!isHost) Label(
            width = 440,
            height = 54,
            posX = centerX - 220,
            posY = 480.0,
            text = "WAITING FOR HOST"
        ).apply {
            visual = ColorVisual(230, 120, 40)
            font = Font(size = 22, color = Color(30, 15, 10))
        } else null

    private val leaveButton = Button(
        width = 180,
        height = 44,
        posX = sceneW - 220,
        posY = 630.0,
        text = "EXIT"
    ).apply {
        visual = ColorVisual(200, 200, 200)
        font = Font(size = 18, color = Color.BLACK)
        onMouseClicked = { onLeaveToMain() }
    }

    private fun rebuildPlayerList() {
        for (i in 0 until maxPlayers) {
            val label = playerLabels[i]
            val buttonUp = upButtons[i]
            val buttonDown = downButtons[i]

            if (i < playerNames.size) {
                val name = playerNames[i]
                val prefix = if (i==0) "(Host) " else ""
                label.text = "${i + 1}.  $prefix$name"
                label.isVisible = true

                if (isHost) {
                    buttonUp.isVisible = true
                    buttonDown.isVisible = true
                    buttonUp.isDisabled = (i == 0)
                    buttonUp.onMouseClicked = { swapPlayers(i, i - 1) }
                    buttonDown.isDisabled = (i == playerNames.lastIndex)
                    buttonDown.onMouseClicked = { swapPlayers(i, i + 1) }
                } else {
                    buttonUp.isVisible = false
                    buttonDown.isVisible = false
                }
            } else {
                label.isVisible = false
                buttonUp.isVisible = false
                buttonDown.isVisible = false
            }
        }
        startButton?.isDisabled = !(isHost && playerNames.size in 2..6)
    }

    init {
        background = ImageVisual("MainMenuBackground.png")

        addComponents(
            titleLabel,
            roomCodeLabel,
            leaveButton,
            *playerLabels.toTypedArray(),
            *upButtons.toTypedArray(),
            *downButtons.toTypedArray(),
        )
        startButton?.let { addComponents(it) }
        advancedButton?.let { addComponents(it) }
        randomizeButton?.let { addComponents(it) }
        waitingLabel?.let { addComponents(it) }

        rebuildPlayerList()
        updateAdvancedVisual()
    }


    private fun randomizeOrder() {
        if (playerNames.size < 2) return

        val players = playerNames.zip(playerTypes)

        val shuffledPlayers = players.shuffled()

        playerNames.clear()
        playerTypes.clear()

        shuffledPlayers.forEach { (name, type) ->
            playerNames.add(name)
            playerTypes.add(type)
        }

        rebuildPlayerList()
    }

    fun updateLobby(newNames: List<String>) {
        playerNames.clear()
        playerNames.addAll(newNames)

        while (playerTypes.size < playerNames.size) {
            playerTypes.add(PlayerType.PLAYER)
        }
        while (playerTypes.size > playerNames.size) {
            playerTypes.removeAt(playerTypes.lastIndex)
        }

        rebuildPlayerList()
    }

    private fun swapPlayers(index1: Int, index2: Int) {
        if (index1 in playerNames.indices && index2 in playerNames.indices) {

            val tempName = playerNames[index1]
            playerNames[index1] = playerNames[index2]
            playerNames[index2] = tempName

            val tempType = playerTypes[index1]
            playerTypes[index1] = playerTypes[index2]
            playerTypes[index2] = tempType

            rebuildPlayerList()
        }
    }
}
