package gui

import entity.PlayerType
import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.TextField
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual

class HostScene(
    private val rootService: RootService,
    private val advanced: Boolean,
    private val onBackToMain: () -> Unit,
    private val onCreatedRoom: (roomCode: String, advanced: Boolean) -> Unit,
    private val onJoinedRoom: (roomCode: String, advanced: Boolean) -> Unit
) : MenuScene(1200, 800), Refreshable {

    private val sceneW = 1200
    private val centerX get() = sceneW / 2

    private val panelWidth = 520
    private val panelHeight = 260
    private val panelX = centerX - panelWidth / 2
    private val panelY = 260

    private val panelBackground = Label(
        width = panelWidth,
        height = panelHeight,
        posX = panelX,
        posY = panelY
    ).apply {
        visual = ColorVisual(255, 255, 255, 230)
    }

    private val titleLabel = Label(
        width = panelWidth,
        height = 40,
        posX = panelX,
        posY = panelY - 50,
        text = "ONLINE – BGW-NET",
        font = Font(size = 26, color = Color(40, 40, 40))
    )

    private val infoLabel = Label(
        width = panelWidth,
        height = 30,
        posX = panelX,
        posY = panelY + 6,
        text = "Advanced: ${if (advanced) "ON" else "OFF"}",
        font = Font(size = 18, color = Color(60, 60, 60))
    )

    private val nameLabel = Label(
        width = 110,
        height = 25,
        posX = panelX + 20,
        posY = panelY + 46,
        text = "Name:",
        font = Font(size = 18, color = Color(40, 40, 40))
    )

    private val nameInput = TextField(
        width = panelWidth - 150,
        height = 32,
        posX = panelX + 120,
        posY = panelY + 44,
        text = ""
    ).apply {
        font = Font(size = 18)
        visual = ColorVisual(255, 255, 255, 255)
    }

    // standard: human
    var currentType = PlayerType.PLAYER
    val typeButton = Button(
        width = 100,
        height = 32,
        posX = panelX + 120 + (panelWidth - 150) + 5,
        posY = panelY + 44,
        text = "👤Human",
        font = Font(size = 18, color = Color.WHITE),
        visual = ColorVisual(50, 150, 50)
    ).apply {
        onMouseClicked = {
            currentType = when (currentType) {
                PlayerType.PLAYER -> PlayerType.BOT_EASY
                PlayerType.BOT_EASY -> PlayerType.BOT_HARD
                PlayerType.BOT_HARD -> PlayerType.PLAYER
            }
        }

        when (currentType) {
            PlayerType.PLAYER -> {
                text = "👤Human"
                visual = ColorVisual(50, 150, 50)
            }
            PlayerType.BOT_EASY -> {
                text = "🤖Bot (Easy)"
                visual = ColorVisual(100, 100, 100)
            }
            PlayerType.BOT_HARD -> {
                text = "🦾Bot (Hard)"
                visual = ColorVisual(180, 50, 50)
            }
        }
    }

    private val codeLabel = Label(
        width = 110,
        height = 25,
        posX = panelX + 20,
        posY = panelY + 84,
        text = "Room code:",
        font = Font(size = 18, color = Color(40, 40, 40))
    )

    private val codeInput = TextField(
        width = panelWidth - 150,
        height = 32,
        posX = panelX + 120,
        posY = panelY + 82,
        text = ""
    ).apply {
        font = Font(size = 18)
        visual = ColorVisual(255, 255, 255, 255)
    }

    private fun createOrangeButton(text: String, offsetY: Int, onClick: () -> Unit) =
        Button(
            width = panelWidth - 40,
            height = 44,
            posX = panelX + 20,
            posY = offsetY.toDouble(),
            text = text
        ).apply {
            visual = ColorVisual(230, 120, 40)
            font = Font(size = 20, color = Color.BLACK)
            onMouseClicked = { onClick() }
        }

    private val joinButton = createOrangeButton(
        text = "JOIN ROOM",
        offsetY = panelY + 130
    ) {
        val name = nameInput.text.trim()
        val code = codeInput.text.trim()

        if (name.isNotEmpty() && code.isNotEmpty()) {
            val secret = "SoFarAway"
            rootService.networkService.joinGame(
                secret = secret,
                name = name,
                sessionID = code
            )
            onJoinedRoom(code, advanced)
        }
    }

    private val createButton = createOrangeButton(
        text = "CREATE NEW ROOM",
        offsetY = panelY + 180
    ) {
        val name = nameInput.text.trim()
        val type = currentType
        val code = codeInput.text.trim()

        if (name.isNotEmpty()) {
            val secret = "SoFarAway"
            rootService.networkService.hostGame(
                secret = secret,
                name = name,
                sessionID = code
            )
            val dummyCode = "PENDING"
            onCreatedRoom(dummyCode, advanced)
        }
    }

    private val backButton = Button(
        width = 180,
        height = 44,
        posX = 40,
        posY = height - 80,
        text = "BACK"
    ).apply {
        visual = ColorVisual(200, 200, 200)
        font = Font(size = 18, color = Color.BLACK)
        onMouseClicked = {
            rootService.networkService.disconnect()
            onBackToMain()
        }
    }

    init {
        background = ImageVisual("MainMenuBackground.png")

        addComponents(
            panelBackground,
            titleLabel,
            infoLabel,
            nameLabel,
            nameInput,
            codeLabel,
            codeInput,
            joinButton,
            createButton,
            backButton,
            typeButton
        )
    }
}
