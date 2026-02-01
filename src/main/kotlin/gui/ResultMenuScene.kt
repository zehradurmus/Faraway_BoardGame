package gui

import entity.Card
import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.components.gamecomponentviews.CardView

/**
 * Result screen that displays each player's score after the game ends.
 *
 * Shows points per region card, sanctuary total, and the final total score.
 * The result table is displayed on the left side and contains clickable
 * player buttons. Clicking a player opens an overlay that shows the
 * player's exploration (played region cards, sanctuaries, and hand cards).
 *
 * The right side highlights the winner and provides restart and quit controls.
 * This scene is shown automatically when the game reaches its end state.
 */

class ResultMenuScene(
    private val rootService: RootService,
    private val onRestart: () -> Unit,
    private val onQuit: () -> Unit
) : BoardGameScene(1920, 1080), Refreshable {

    private val imageLoader = CardImageLoader()

    private val tableX = 40
    private val tableY = 120
    private val tableW = 1250
    private val tableH = 860


    private val tableImage = Label(
        posX = tableX,
        posY = tableY,
        width = tableW,
        height = tableH,
        text = ""
    ).apply { visual = ImageVisual("ResultTableNeu.png") }

    private val xPosition = listOf(
        0.150,
        0.300,
        0.440,
        0.580,
        0.730,
        0.870
    )


    private val rowY = listOf(
        0.100,
        0.180,
        0.280,
        0.380,
        0.470,
        0.580,
        0.670,
        0.760,
        0.850,
        0.940
    )

    private val cellW = 130
    private val cellH = 44

    private val scoreMatrix: List<List<Label>> = List(10) { row ->
        List(6) { col ->
            Label(
                posX = pxX(xPosition[col]) - cellW / 2,
                posY = pxY(rowY[row]) - cellH / 2,
                width = cellW,
                height = cellH,
                text = "",
                alignment = Alignment.CENTER
            ).apply {
                font = Font(size = 24, color = Color(20, 20, 20), fontWeight = Font.FontWeight.BOLD)
                visual = ColorVisual(255, 255, 255, 0)
            }
        }
    }

    private val playerBtnW = 150
    private val playerBtnH = 25

    private val playerButtons: List<Button> = List(6) { col ->
        Button(
            posX = pxX(xPosition[col]) - playerBtnW / 2,
            posY = tableY + 10,
            width = playerBtnW,
            height = playerBtnH,
            text = "PLAYER ${col + 1}"
        ).apply {
            font = Font(size = 18, color = Color.WHITE, fontWeight = Font.FontWeight.BOLD)
            visual = ColorVisual(80, 60, 120)
            isVisible = false
            onMouseClicked = { openOverlay(col) }
        }
    }

    private val winnerHeader = Label(
        posX = 1360,
        posY = 170,
        width = 460,
        height = 70,
        text = "WINNER",
        alignment = Alignment.CENTER
    ).apply {
        visual = ColorVisual(230, 120, 40)
        font = Font(size = 28, color = Color(25, 15, 10), fontWeight = Font.FontWeight.BOLD)
    }

    private val winnerBody = Label(
        posX = 1360,
        posY = 240,
        width = 460,
        height = 200,
        text = "",
        alignment = Alignment.CENTER
    ).apply {
        visual = ColorVisual(220, 255, 220)
        font = Font(size = 30, color = Color(10, 50, 10), fontWeight = Font.FontWeight.BOLD)
    }

    private val restartButton = Button(
        posX = 1460,
        posY = 520,
        width = 260,
        height = 80,
        text = "RESTART"
    ).apply {
        visual = ColorVisual(90, 210, 140)
        font = Font(size = 26, color = Color(10, 20, 10), fontWeight = Font.FontWeight.BOLD)
        onMouseClicked = { onRestart() }
    }

    private val quitButton = Button(
        posX = 1460,
        posY = 630,
        width = 260,
        height = 80,
        text = "QUIT"
    ).apply {
        visual = ColorVisual(255, 90, 90)
        font = Font(size = 26, color = Color(40, 10, 10), fontWeight = Font.FontWeight.BOLD)
        onMouseClicked = { onQuit() }
    }

    private var overlayVisible = false

    private val overlayBackdrop = Label(
        posX = 0, posY = 0, width = 1920, height = 1080, text = ""
    ).apply {
        visual = ColorVisual(0, 0, 0, 210)
        isVisible = false
    }

    private val overlayPanel = Label(
        posX = 60, posY = 80, width = 1800, height = 920, text = ""
    ).apply {
        visual = ColorVisual(250, 250, 250, 245)
        isVisible = false
    }

    private val overlayTitle = Label(
        posX = 60, posY = 80, width = 1800, height = 80,
        text = "", alignment = Alignment.CENTER
    ).apply {
        visual = ColorVisual(230, 120, 40)
        font = Font(size = 34, color = Color(20, 20, 20), fontWeight = Font.FontWeight.BOLD)
        isVisible = false
    }

    private val overlayClose = Button(
        posX = 1760, posY = 92, width = 80, height = 56, text = "X"
    ).apply {
        visual = ColorVisual(40, 40, 40)
        font = Font(size = 24, color = Color.WHITE, fontWeight = Font.FontWeight.BOLD)
        isVisible = false
        onMouseClicked = { closeOverlay() }
    }


    private val storyBox = sectionBox(80, 180, 1720, 200)
    private val sanctBox = sectionBox(80, 410, 1720, 200)
    private val handBox = sectionBox(80, 640, 1720, 200)

    private val storyLabel = Label(
        posX = 80, posY = 170, width = 220, height = 44,
        text = "STORY:", alignment = Alignment.CENTER
    ).apply {
        visual = ColorVisual(0, 0, 0, 0)
        font = Font(size = 22, color = Color(15, 15, 15), fontWeight = Font.FontWeight.BOLD)
        isVisible = false
    }

    private val sanctLabel = Label(
        posX = 80, posY = 425, width = 260, height = 44,
        text = "SANCTUARIES:", alignment = Alignment.CENTER
    ).apply {
        visual = ColorVisual(0, 0, 0, 0)
        font = Font(size = 22, color = Color(15, 15, 15), fontWeight = Font.FontWeight.BOLD)
        isVisible = false
    }

    private val handLabel = Label(
        posX = 80, posY = 680, width = 240, height = 44,
        text = "HAND-CARDS:", alignment = Alignment.CENTER
    ).apply {
        visual = ColorVisual(0, 0, 0, 0)
        font = Font(size = 22, color = Color(15, 15, 15), fontWeight = Font.FontWeight.BOLD)
        isVisible = false
    }

    private val storySlots = createCardSlots(240, 215, 12)
    private val sanctSlots = createCardSlots(240, 470, 12)
    private val handSlots = createCardSlots(240, 750, 10)


    init {
        background = ImageVisual("ResultBackground.png")

        addComponents(
            tableImage,
            winnerHeader,
            winnerBody,
            restartButton,
            quitButton,
            overlayBackdrop,
            overlayPanel,
            overlayTitle,
            overlayClose,
            storyBox,
            sanctBox,
            handBox,
            storyLabel,
            sanctLabel,
            handLabel
        )

        scoreMatrix.flatten().forEach { addComponents(it) }
        playerButtons.forEach { addComponents(it) }

        storySlots.forEach { addComponents(it) }
        sanctSlots.forEach { addComponents(it) }
        handSlots.forEach { addComponents(it) }
    }


    private fun pxX(rel: Double): Int = (tableX + tableW * rel).toInt()
    private fun pxY(rel: Double): Int = (tableY + tableH * rel).toInt()

    private fun createCardSlots(startX: Int, startY: Int, max: Int): List<CardView> {
        val w = 170
        val h = 200
        val gap = 22

        val dummyFront = imageLoader.getBackside(false)

        return List(max) { i ->
            CardView(
                posX = startX + i * (w + gap),
                posY = startY,
                width = w,
                height = h,
                front = dummyFront
            ).apply {
                isVisible = false
                showFront()
            }
        }
    }

    private fun openOverlay(playerIndex: Int) {
        val game = rootService.currentGame ?: return
        if (playerIndex !in game.gameState.playerList.indices) return
        val player = game.gameState.playerList[playerIndex]

        overlayVisible = true

        //Result UI AUSBLENDEN
        setResultUiVisible(false)

        //Overlay EINBLENDEN
        setOverlayVisible(true)

        //Overlay nach vorne
        overlayBackdrop.toFront()
        overlayPanel.toFront()
        overlayTitle.toFront()
        overlayClose.toFront()

        storyBox.toFront()
        sanctBox.toFront()
        handBox.toFront()
        storyLabel.toFront()
        sanctLabel.toFront()
        handLabel.toFront()

        overlayTitle.text = "${player.name.uppercase()}'S EXPLORATION"

        setCardsIntoSlots(player.playerRegionCards, storySlots)
        setCardsIntoSlots(player.playerSanctuaryCards, sanctSlots)
        setCardsIntoSlots(player.handCards, handSlots)

        // Karten nach vorne
        storySlots.forEach { it.toFront() }
        sanctSlots.forEach { it.toFront() }
        handSlots.forEach { it.toFront() }
    }

    private fun closeOverlay() {
        overlayVisible = false
        setOverlayVisible(false)
        setResultUiVisible(true)
    }


    private fun setCardsIntoSlots(cards: List<Card>, slots: List<CardView>) {
        slots.forEach {
            it.isVisible = false
            it.showFront()
        }

        val n = minOf(cards.size, slots.size)
        for (i in 0 until n) {
            val img = imageLoader.getCardImage(cards[i].id)

            slots[i].frontVisual = img

            slots[i].showFront()
            slots[i].isVisible = true
        }
    }


    override fun refreshAfterGameEnd() {
        val game = rootService.currentGame ?: return
        val players = game.gameState.playerList


        playerButtons.forEachIndexed { idx, btn ->
            btn.isVisible = idx < players.size
            if (idx < players.size) {
                val name = players[idx].name.uppercase()
                btn.text = if (name.length > 12) name.take(12) + "…" else name
            }
        }
        players.forEachIndexed { col, player ->
            for (row in 0 until 9) {
                scoreMatrix[row][col].text = player.cardsScore.getOrNull(row)?.toString() ?: ""
            }
            val total = player.cardsScore.take(9).sum()
            scoreMatrix[9][col].text = total.toString()
        }


        val winnerName = game.gameState.winner
        val winnerPlayer = players.find { it.name == winnerName }
        val winnerPoints = winnerPlayer?.cardsScore?.take(9)?.sum() ?: 0
        winnerBody.text = "${winnerName.uppercase()}\n\n$winnerPoints POINTS"

        if (overlayVisible) closeOverlay()
    }

    private fun sectionBox(x: Int, y: Int, w: Int, h: Int) =
        Label(posX = x, posY = y, width = w, height = h, text = "").apply {
            visual = ColorVisual(240, 240, 240, 255)
            isVisible = false
        }

    private fun setResultUiVisible(visible: Boolean) {
        tableImage.isVisible = visible

        scoreMatrix.flatten().forEach { it.isVisible = visible }
        playerButtons.forEach { it.isVisible = visible }

        winnerHeader.isVisible = visible
        winnerBody.isVisible = visible
        restartButton.isVisible = visible
        quitButton.isVisible = visible
    }

    private fun setOverlayVisible(visible: Boolean) {
        overlayBackdrop.isVisible = visible
        overlayPanel.isVisible = visible
        overlayTitle.isVisible = visible
        overlayClose.isVisible = visible

        storyBox.isVisible = visible
        sanctBox.isVisible = visible
        handBox.isVisible = visible

        storyLabel.isVisible = visible
        sanctLabel.isVisible = visible
        handLabel.isVisible = visible

        if (!visible) {
            (storySlots + sanctSlots + handSlots).forEach { it.isVisible = false }
        }
    }


}
