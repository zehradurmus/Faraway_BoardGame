package gui

import service.*
import entity.*
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.gamecomponentviews.CardView
import tools.aqua.bgw.components.container.LinearLayout
import tools.aqua.bgw.components.uicomponents.Label

class GameScene(
    private val rootService: RootService
) : BoardGameScene(1920, 1080), Refreshable {



    private val cardImageLoader = CardImageLoader()
// Players names label
    private val bottomPlayerLabel = Label(
        posX = 600,
        posY = 1010,
        width = 500,
        height = 30,
        text = ""
    )

    private val topPlayerLabels = List(5) {
        Label(
            posX = 250 + it * 300,
            posY = 80,
            width = 300,
            height = 30,
            text = ""
        )
    }


// Tisch karten area
    private val centerCardsArea = LinearLayout<CardView>(
        posX = 660,
        posY = 420,
        width = 600,
        height = 180,
        spacing = 25
    )
    // region cards stack
    private val regionDeckView = CardView(
        front = cardImageLoader.getBackside(false),
        back = cardImageLoader.getBackside(false),
        posX = 500,
        posY = 430
    ).apply {
        width = 100.0
        height = 140.0
    }
    // sanctuary cards stack
    private val sanctuaryDeckView = CardView(
        front = cardImageLoader.getBackside(true),
        back = cardImageLoader.getBackside(true),
        posX = 1320,
        posY = 430
    ).apply {
        width = 100.0
        height = 140.0
    }


// handcards area
    // Player 1 (unten)
    private val bottomPlayerArea = LinearLayout<CardView>(
        posX = 600,
        posY = 820,
        width = 500,
        height = 180,
        spacing = 20
    )

    // Player 2–6 (oben)
    private val topPlayerAreas = List(5) { index ->
        LinearLayout<CardView>(
            posX = 250 + index * 300,
            posY = 120,
            width = 300,
            height = 160,
            spacing = 30
        )
    }

    // gespielte karten area
    // unten (Player 1)
    private val bottomPlayedArea = LinearLayout<CardView>(
        posX = 600,
        posY = 650,
        width = 900,
        height = 150,
        spacing = 15
    )

    // oben (Player 2–6)
    private val topPlayedAreas = List(5) { index ->
        LinearLayout<CardView>(
            posX = 250 + index * 300,
            posY = 300,
            width = 300,
            height = 120,
            spacing = 8
        )
    }
// Buttons
    private val pauseButton = Button(
        posX = 40,
        posY = 520,
        width = 140,
        height = 60,
        text = "PAUSE"
    ).apply {
        visual = ColorVisual(245, 220, 120)
    }

    private val undoButton = Button(
        posX = 40,
        posY = 610,
        width = 140,
        height = 60,
        text = "UNDO"
    ).apply {
        visual = ColorVisual(220, 80, 80)
    }

    private val redoButton = Button(
        posX = 40,
        posY = 700,
        width = 140,
        height = 60,
        text = "REDO"
    ).apply {
        visual = ColorVisual(90, 190, 120)
    }

    private val endTurnButton = Button(
        posX = 1680,
        posY = 960,
        width = 200,
        height = 70,
        text = "END TURN"
    ).apply {
        visual = ColorVisual(220, 80, 80)
    }



    init {
        background = ImageVisual("GameSceneBackground.png")

        addComponents(
            pauseButton,
            undoButton,
            redoButton,
            endTurnButton,
            bottomPlayerArea,
            bottomPlayerLabel,
            centerCardsArea,
            regionDeckView,
            sanctuaryDeckView
        )

        addComponents(
            *topPlayerAreas.toTypedArray(),
            *topPlayerLabels.toTypedArray()
        )
        addComponents(
            bottomPlayedArea,
            *topPlayedAreas.toTypedArray()
        )


        pauseButton.onMouseClicked = { println("Pause gedrückt") }
        undoButton.onMouseClicked = { println("Undo gedrückt") }
        redoButton.onMouseClicked = { println("Redo gedrückt") }
        endTurnButton.onMouseClicked = { println("End Turn gedrückt") }
    }




    private fun createCardView(card: Card): CardView {
        return CardView(
            front = cardImageLoader.getCardImage(card.id),
            back = cardImageLoader.getBackside(card.sanctuary)
        ).apply {
            width = 100.0
            height = 140.0
        }
    }

    private fun createEmptySlot(): CardView =
        CardView(
            front = ImageVisual("cards/empty_slot.png"),
            back = ImageVisual("cards/empty_slot.png")
        ).apply {
            width = 100.0
            height = 140.0
            isDisabled = true
        }




    private fun drawHandCards(playerIndex: Int) {
        val game = rootService.currentGame ?: return
        val player = game.gameState.playerList[playerIndex]

        val area =
            if (playerIndex == 0) bottomPlayerArea
            else topPlayerAreas[playerIndex - 1]

        area.clear()

        player.handCards.forEach {
            area.add(createCardView(it))
        }
    }



    private fun drawPlayedRegionCards(playerIndex: Int) {
        val game = rootService.currentGame ?: return
        val player = game.gameState.playerList[playerIndex]

        val area =
            if (playerIndex == 0) bottomPlayedArea
            else topPlayedAreas[playerIndex - 1]

        area.clear()

        player.playerRegionCards.forEach {
            area.add(createCardView(it))
        }

        repeat(8 - player.playerRegionCards.size) {
            area.add(createEmptySlot())
        }
    }


    override fun refreshAfterStartGame() {
        val game = rootService.currentGame ?: return
        val state = game.gameState

        bottomPlayerLabel.text = state.playerList[0].name
        state.playerList.drop(1).forEachIndexed { i, p ->
            topPlayerLabels[i].text = p.name
        }

        state.playerList.indices.forEach { i ->
            drawHandCards(i)
            drawPlayedRegionCards(i)
        }

        centerCardsArea.clear()
        state.newRegionsField.forEach {
            centerCardsArea.add(createCardView(it))
        }

        regionDeckView.isVisible = state.regionCardsStack.isNotEmpty()
        sanctuaryDeckView.isVisible = state.sanctuaryCardsStack.isNotEmpty()
    }



    override fun refreshAfterLoadGame() {
        refreshAfterStartGame()
    }


    override fun refreshAfterPlayRegionCard() {

        val game = rootService.currentGame ?: return
        val currentPlayerIndex = game.gameState.currentPlayer

        drawHandCards(currentPlayerIndex)
        drawPlayedRegionCards(currentPlayerIndex)
    }







}
