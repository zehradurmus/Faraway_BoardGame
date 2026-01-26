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

    private var roomCode: String = initialRoomCode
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

    private val infoLabel = Label(
        width = sceneW,
        height = 30,
        posX = 0,
        posY = 150,
        text = "",
        font = Font(size = 18, color = Color.WHITE)
    )

    private fun updateInfoLabel() {
        infoLabel.text = "Advanced: ${if (advanced) "ON" else "OFF"}"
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

    private val startButton: Button? =
        if (isHost) Button(
            width = 260,
            height = 50,
            posX = centerX - 180,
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
                    rootService.networkService.startNewHostedGame(playerNames, playerTypes)
                }
            }
        } else null

    private val advancedButton: Button? =
        if (isHost) Button(
            width = 160,
            height = 40,
            posX = centerX + 90,
            posY = 485.0,
            text = ""
        ).apply {
            onMouseClicked = {
                advanced = !advanced
                updateInfoLabel()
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
        updateInfoLabel()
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
            if (i < playerNames.size) {
                label.text = "${i + 1}. ${playerNames[i]}"
                label.isVisible = true
            } else {
                label.isVisible = false
            }
        }
        startButton?.isDisabled = !(isHost && playerNames.size in 2..6)
    }

//    fun updateLobby(newRoomCode: String = roomCode, newPlayers: List<String>) {
//        roomCode = newRoomCode
//        roomCodeLabel.text = "Room Code: $roomCode"
//        playerNames.clear()
//        playerNames.addAll(newPlayers.take(maxPlayers))
//        rebuildPlayerList()
//    }


//    fun setAdvanced(isAdvanced: Boolean) {
//        advanced = isAdvanced
//        updateAdvancedVisual()
//    }

    init {
        background = ImageVisual("MainMenuBackground.png")

        addComponents(
            titleLabel,
            infoLabel,
            roomCodeLabel,
            leaveButton,
            *playerLabels.toTypedArray()
        )
        startButton?.let { addComponents(it) }
        advancedButton?.let { addComponents(it) }
        waitingLabel?.let { addComponents(it) }

        rebuildPlayerList()
        updateAdvancedVisual()
    }
}
