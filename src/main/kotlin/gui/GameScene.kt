package gui

import service.*
import entity.*
import tools.aqua.bgw.components.container.CardStack
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.gamecomponentviews.CardView
import tools.aqua.bgw.components.container.LinearLayout
import tools.aqua.bgw.components.ComponentView
import tools.aqua.bgw.components.layoutviews.GridPane
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.Orientation
import tools.aqua.bgw.components.uicomponents.TextField
import tools.aqua.bgw.components.uicomponents.UIComponent
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.event.KeyCode
import tools.aqua.bgw.style.BorderRadius
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.CompoundVisual


/**
 * The GameScene class is a BoardGameScene that displays the game board and all game components.
 *
 * @constructor Creates a new Game Scene with the specified rootService.
 *
 * @param rootService The [RootService] that manages the game state.
 */

class GameScene (private val rootService: RootService) :
    BoardGameScene(1920, 1080 ), Refreshable {

    private val cardImageLoader = CardImageLoader()

    /**
     * helper to convert #color to (r,g,b)
     */
    private fun hexToVisual(hexString: String): ColorVisual {
        val cleanHex = hexString.removePrefix("#")

        val r = cleanHex.take(2).toInt(16)
        val g = cleanHex.substring(2, 4).toInt(16)
        val b = cleanHex.substring(4, 6).toInt(16)

        if (cleanHex.length == 8) {
            val a = cleanHex.substring(6, 8).toInt(16)
            return ColorVisual(r, g, b, a)
        }

        return ColorVisual(r, g, b)
    }

    /**
     * ----------------------------------------------------------------------------------------------------------------
     * GENERELL GAME STRUCTURES BEGIN
     * ----------------------------------------------------------------------------------------------------------------
     */
    /**
     * UNDO BUTTON
     */
    val undoColor = hexToVisual("#c61313")
    private val undoButton = Button(
        posX = 10,
        posY = 990,
        width = 80,
        height = 80,
        text = "UNDO",
        font = Font(size = 15, color = Color.BLACK, family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = undoColor
    ).apply {
        BorderRadius.XXL
        isVisible = false
        onMouseClicked = {
            rootService.playerActionService.undo()
        }
    }

    /**
     * REDO BUTTON
     */
    val redoColor = hexToVisual("#078d4c")
    private val redoButton = Button(
        posX = 10,
        posY = 900,
        width = 80,
        height = 80,
        text = "REDO",
        font = Font(size = 15, color = Color.BLACK, family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = redoColor
    ).apply {
        BorderRadius.XXL
        isVisible = false
        onMouseClicked = {
            rootService.playerActionService.redo()
        }
    }

    /**
     * PAUSE BUTTON
     */
    val pauseColor = hexToVisual("#bba534")
    private val pauseButton = Button(
        posX = 10,
        posY = 500,
        width = 80,
        height = 80,
        text = "PAUSE",
        font = Font(size = 20, color = Color.BLACK, family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = pauseColor
    ).apply {
        BorderRadius.XXL
        onMouseClicked = {
            pauseMenuPane.isVisible = true
        }
    }

    /**
     * SANCTUARY CARD STACK
     */
    // This CardStack is used to display the sanctuaryCard stack
    private val sanctuaryCardStack = CardStack<CardView>(
        posX = 200,
        posY = 450,
        width = 130,
        height = 180,
        alignment = Alignment.CENTER
    )

    /**
     * REGION CARD STACK
     */
    // This CardStack is used to display the regionCard stack
    private val regionCardStack = CardStack<CardView>(
        posX = 350,
        posY = 450,
        width = 180,
        height = 180,
        alignment = Alignment.CENTER
    )

    /**
     * REGION CARDS IN CENTER (#players + 1)
     */
    private val centerRegionCards = LinearLayout<CardView>(
        posX = 590,
        posY = 450,
        width = 1320,
        height = 180,
        spacing = 10,
        visual = ColorVisual.TRANSPARENT,
        orientation = Orientation.HORIZONTAL,
        alignment = Alignment.CENTER
    )

    /**
     * END TURN BUTTON
     */
    val endTurnColor = hexToVisual("#078d4c")
    private val endTurnButton = Button(
        posX = 1660,
        posY = 990,
        height = 80,
        width = 250,
        text = "END TURN",
        font = Font(size = 30, color = Color.BLACK, family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = endTurnColor
    ).apply {
        BorderRadius.XXL
        isVisible = false
        onMouseClicked = {
            switchPlayerPane.isVisible = true
        }
    }

    /**
     * PANE TO CONFIRM FOR NEXT PLAYER
     */
    // This pane is used to overlay the game scene with information or prompts for switching the player
    private val switchPlayerPane = Pane<UIComponent>(
        posX = 0,
        posY = 0,
        width = 1920,
        height = 1080,
        visual = ColorVisual(0,0,0,180)
    ).apply {
        BorderRadius.XXL
        isVisible = false
    }

    // label in switchPlayerPane
    val nextTurnLabelColor = hexToVisual("#ecefec")
    private val nextTurnLabel = Label(
        posX = 200,
        posY = 200,
        width = 1700,
        height = 100,
        text = "Confirm for next player:",
        font = Font(size = 50, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        alignment = Alignment.CENTER,
        visual = nextTurnLabelColor
    ).apply {
        BorderRadius.XXL
    }

    // button to confirm next player
    val nextPlayerButtonColor = hexToVisual("#078d4c")
    private val nextPlayerButton = Button(
        posX = 200,
        posY = 350,
        width = 400,
        height = 100,
        text = "CONFIRM",
        font = Font(size = 50, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = nextPlayerButtonColor
    ).apply {
        BorderRadius.XXL
        onMouseClicked = {
            rootService.playerActionService.endTurn()
            switchPlayerPane.isVisible = false
        }
    }
    /**
     * ----------------------------------------------------------------------------------------------------------------
     * GENERELL GAME STRUCTURES END
     * ----------------------------------------------------------------------------------------------------------------
     */

    /**
     * ----------------------------------------------------------------------------------------------------------------
     * CURRENT PLAYER COMPONENTS BEGIN
     * ----------------------------------------------------------------------------------------------------------------
     */
    /**
     * SANCTUARY CARDS
     */
    private val currentPlayerSanctuaryCards = GridPane<CardView>(
        posX = 110,
        posY = 650,
        columns = 8,
        rows = 2,
        spacing = 5,
        layoutFromCenter = false,
        visual = ColorVisual.TRANSPARENT
    )

    /**
     * REGION HAND CARDS
     */
    private val currentPlayerHand = LinearLayout<CardView>(
        posX = 661,
        posY = 920,
        width = 464,
        height = 150,
        spacing = 7,
        visual = ColorVisual.TRANSPARENT
    )

    /**
     * PLAYED REGION CARDS
     */
    private val currentPlayerPlayedRegions = LinearLayout<CardView>(
        posX = 661,
        posY = 750,
        width = 1249,
        height = 150,
        spacing = 7,
        visual = ColorVisual.TRANSPARENT
    )

    /**
     * PLAYER NAME
     */
    val currentNameLabelColor = hexToVisual("#7b6675")
    private val currentPlayerName = Label(
        posX = 1200,
        posY = 980,
        width = 300,
        height = 80,
        text = "Player",
        font = Font(size = 30, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        alignment = Alignment.CENTER,
        visual = currentNameLabelColor
    ).apply {
        BorderRadius.XXXL
    }
    /**
     * ----------------------------------------------------------------------------------------------------------------
     * CURRENT PLAYER COMPONENTS END
     * ----------------------------------------------------------------------------------------------------------------
     */

    /**
     * ----------------------------------------------------------------------------------------------------------------
     * OTHER PLAYERS COMPONENTS BEGIN
     * ----------------------------------------------------------------------------------------------------------------
     */
    /**
     * GRID PANE THAT HOLDS ALL OTHER PLAYERS COMPONENTS:
     * ROW 1: PLAYER NAME LABEL
     * ROW 2: PLAYER HAND CARDS (LINEAR LAYOUT)
     * ROW 3: PLAYER PLAYED REGION CARDS (GRID PANE)
     * ROW 4: PLAYER SANCTUARY CARDS (LINEAR LAYOUT
     * COMPONENTS ARE BUILD LATER
     */
    private val otherPlayersLayout = GridPane<ComponentView>(
        posX = 5,
        posY = 5,
        columns = 5,
        rows = 4,
        spacing = 5,
        layoutFromCenter = false,
        visual = ColorVisual.TRANSPARENT
    )
    /**
     * ----------------------------------------------------------------------------------------------------------------
     * OTHER PLAYERS COMPONENTS END
     * ----------------------------------------------------------------------------------------------------------------
     */

    /**
     * ----------------------------------------------------------------------------------------------------------------
     * PAUSE MENU PANE BEGIN
     * ----------------------------------------------------------------------------------------------------------------
     */
    /**
     * pauseMenuPane:
     * Holds the pauseMenu headline label, the continue button, the safeGame button, the bot-speed setting,
     * the quit button as well as the Rules & Instructions button.
     * The pane will be visible after clicking on the pauseButton and invisible again depending on the players action.
     * The pane will overlay the gameScene.
     */
    private val pauseMenuPane = Pane<UIComponent>(
        posX = 760,
        posY = 10,
        width = 400,
        height = 1060,
        visual = ColorVisual(0,0,0,120)
    ).apply {
        BorderRadius.XXL
        isVisible = false
    }

    // pauseMenu headline label
    val pauseHeadlineColor = hexToVisual("#ecefec")
    private val pauseMenuLabel = Label(
        posX = 10,
        posY = 10,
        width = 380,
        height = 100,
        text = "PAUSE MENU",
        font = Font(size = 30, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = pauseHeadlineColor,
        alignment = Alignment.CENTER
    ).apply {
        BorderRadius.XXL
    }

    // continue button
    val continueColor = hexToVisual("#078d4c")
    private val continueButton = Button(
        posX = 10,
        posY = 150,
        width = 380,
        height = 100,
        text = "CONTINUE",
        font = Font(size = 30, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = continueColor
    ).apply {
        BorderRadius.XXL
        onMouseClicked = {
            pauseMenuPane.isVisible = false
        }
    }

    // safeGame button
    // makes the safeGame Pane visible
    val safeButtonColor = hexToVisual("#bba534")
    private val safeGameButton = Button(
        posX = 10,
        posY = 260,
        width = 380,
        height = 100,
        text = "SAFE GAME",
        font = Font(size = 30, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = safeButtonColor
    ).apply {
        BorderRadius.XXL
        onMouseClicked = {
            pauseMenuPane.isVisible = false
            safeGamePane.isVisible = true
        }
    }

    // bot-speed label
    val botSpeedLabelColor = hexToVisual("#bba534")
    private val botSpeedLabel = Label(
        posX = 10,
        posY = 370,
        width = 220,
        height = 100,
        text = "BOT-SIM SPEED (ms):",
        font = Font(size = 20, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = botSpeedLabelColor,
        alignment = Alignment.CENTER
    ).apply {
        BorderRadius.XXL
    }

    // bot-speed input
    val botSpeedInputColor = hexToVisual("#bba534")
    val botSpeedInput = TextField(
        posX = 240, posY = 370,
        width = 150, height = 100,
        text = "${rootService.currentGame?.gameState?.simSpeed}",
        font = Font(size = 30, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = botSpeedInputColor,
    ).apply {
        BorderRadius.XXL
        onKeyPressed = { event ->
            if (event.keyCode == KeyCode.ENTER) {

                val input = this.text.toIntOrNull()

                if (input != null && input >= 0) {
                    rootService.currentGame?.gameState?.simSpeed = input
                    println("safed: $input ms")
                } else {
                    println("Invalid input! Please enter value between 0 and 10000.")
                    this.text = "${rootService.currentGame?.gameState?.simSpeed}" // reset to old speed
                }
            }
        }
    }

    // quit button
    val quitButtonColor = hexToVisual("#c61313")
    var onQuitGame: (() -> Unit)? = null
    private val quitButton = Button(
        posX = 10,
        posY = 480,
        width = 380,
        height = 100,
        text = "QUIT",
        font = Font(size = 30, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = quitButtonColor
    ).apply {
        BorderRadius.XXL
        // onMouseClicked will go back so Main Menu
        onMouseClicked = {
            onQuitGame?.invoke()
        }
    }

    // rules & instructions button
    val rulesButtonColor = hexToVisual("#bba534")
    private val rulesAndInstructionsButton = Button(
        posX = 10,
        posY = 950,
        width = 380,
        height = 100,
        text = "RULES & INSTRUCTIONS",
        font = Font(size = 20, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = rulesButtonColor
    ).apply {
        BorderRadius.XXL
        // under construction
        // onMouseClicked will make a Pane visible that presents the "how to play"
    }

    /**
     * ----------------------------------------------------------------------------------------------------------------
     * PAUSE MENU PANE END
     * ----------------------------------------------------------------------------------------------------------------
     */

    /**
     * ----------------------------------------------------------------------------------------------------------------
     * SELECT SANCTUARY CARD PANE BEGIN
     * ---------------------------------------------------------------------------------------------------------------
     */
    // select sanctuary headline label
    val selectSanctuaryHeadlineColor = hexToVisual("#ecefec")
    private val selectSanctuaryLabel = Label(
        width = 400,
        height = 50,
        text = "CHOOSE ONE SANCTUARY:",
        font = Font(size = 30, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = selectSanctuaryHeadlineColor,
        alignment = Alignment.CENTER
    ).apply {
        BorderRadius.XXL
    }

    // linear layout for sanctuary cards
    private val selectSanctuaryLayout = LinearLayout<CardView>(
        width = 1600,
        height = 150,
        spacing = 10,
        alignment = Alignment.CENTER,
        visual = CompoundVisual(ColorVisual.TRANSPARENT)
    ).apply {
        BorderRadius.XXL
    }

    // select sanctuary Pane
    private val selectSanctuaryPane = GridPane<ComponentView>(
        posX = 160,
        posY = 300,
        columns = 1,
        rows = 2,
        spacing = 20,
        layoutFromCenter = true
        ).apply {
            visual = ColorVisual(Color(0,0,0,200))
            BorderRadius.XXL
            this[0,0] = selectSanctuaryLabel
            this[0,1] = selectSanctuaryLayout
            isVisible = false
    }
    /**
     * ----------------------------------------------------------------------------------------------------------------
     * SELECT SANCTUARY CARD PANE END
     * ---------------------------------------------------------------------------------------------------------------
     */

    /**
     * ----------------------------------------------------------------------------------------------------------------
     * SAFE GAME PANE BEGIN
     * ----------------------------------------------------------------------------------------------------------------
     */
    /**
     * safeGame Pane:
     * This pane holds a headline label, a text field to enter a name which represents the safed game as well as a
     * button to safe the game.
     * The pane will be visible after the safeGameButton of the pauseMenu is clicked.
     */
    // safeGame Pane

    private val safeGamePane = Pane<UIComponent>(
        posX = 560,
        posY = 340,
        width = 800,
        height = 400,
        visual = ColorVisual(0,0,0,120)
    ).apply {
        BorderRadius.XXL
        isVisible = false
    }
    // safeGame headline label
    val safeHeadlineColor = hexToVisual("#ecefec")
    private val safeGameLabel = Label(
        posX = 150,
        posY = 10,
        width = 500,
        height = 100,
        text = "PLEASE ENTER A GAME NAME:",
        font = Font(size = 30, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = safeHeadlineColor,
        alignment = Alignment.CENTER
    ).apply {
        BorderRadius.XXL
    }

    // text field to enter game name
    val gameNameInputColor = hexToVisual("#ecefec")
    private val gameNameInput = TextField(
        prompt = "Game Name",
        width = 700,
        height = 100,
        posX = 50,
        posY = 120,
        font = Font(size = 30, color = Color.BLACK,family =  "Gagalin"),
        visual = gameNameInputColor
    ).apply {
        BorderRadius.XXL
    }

    // button to safe the game with entered name
    // safes the game under entered name and goes back to MainMenu
    val safeUnderNameButton = hexToVisual("#078d4c")
    private val safeGameUnderNameButton = Button(
        posX = 210,
        posY = 230,
        width = 380,
        height = 100,
        text = "SAFE GAME AND QUIT",
        font = Font(size = 30, color = Color.BLACK,family =  "Gagalin"),
        visual = safeUnderNameButton
    ).apply {
        BorderRadius.XXL
        onMouseClicked = {
            pauseMenuPane.isVisible = false

            val safedGameName = gameNameInput.text

            if(safedGameName.isNotEmpty()) {
                // safe
                rootService.gameService.saveGame(fileName = safedGameName)
                //back to menu
                onQuitGame?.invoke()
            } else {
                println("Please enter a name!")
            }
        }
    }

    // button to close the safe game pane
    val closeSafeGamePaneColor = hexToVisual("#c61313")
    private val closeSafeGameButton = Button(
        posX = 375,
        posY = 340,
        width = 50,
        height = 50,
        text = "X",
        font = Font(size = 30, color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
        visual = closeSafeGamePaneColor
    ).apply {
        BorderRadius.XXL
        onMouseClicked = {
            pauseMenuPane.isVisible = true
            safeGamePane.isVisible = false
        }
    }
    /**
     * ----------------------------------------------------------------------------------------------------------------
     * SAFE GAME PANE END
     * ----------------------------------------------------------------------------------------------------------------
     */


    /**
     * INITIALIZE SCENE WITH ALL COMPONENTS (EXCEPT COMPONENTS FOR OTHER PLAYERS; WILL BE INITIALIZED LATER INSIDE
     * THE otherPlayersLayout DEPENDING ON PLAYER NUMBER)
     */
    init {
        background = ImageVisual("GameSceneBackground.png")

        safeGamePane.addAll(safeGameLabel, gameNameInput, safeGameUnderNameButton, closeSafeGameButton)

        pauseMenuPane.addAll(pauseMenuLabel, continueButton, safeGameButton, botSpeedLabel,
            botSpeedInput, quitButton, rulesAndInstructionsButton)

        switchPlayerPane.addAll(nextTurnLabel, nextPlayerButton)

        addComponents(
            undoButton, redoButton, pauseButton,
            sanctuaryCardStack, regionCardStack, centerRegionCards, endTurnButton,
            currentPlayerName, currentPlayerHand, currentPlayerPlayedRegions, currentPlayerSanctuaryCards,
            otherPlayersLayout,
            pauseMenuPane,
            safeGamePane,
            switchPlayerPane,
            selectSanctuaryPane
        )
    }

    /**
     * ----------------------------------------------------------------------------------------------------
     * UPDATE FUNCTIONS TO UPDATE THE GAME AREAS
     * ----------------------------------------------------------------------------------------------------
     */

    /**
     * function to update the bottom players name label
     */
    private fun updateBottomPlayerName(playerName: Player) {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        // update name label
        currentPlayerName.text = playerName.name
    }

    /**
     * function to update the bottom players hand cards
     */
    private fun updateBottomPlayerHand(playerName: Player) {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        currentPlayerHand.clear()

        for (card in playerName.handCards) {
            val cardView = CardView(
                height = 150,
                width = 150,
                front = cardImageLoader.getCardImage(card.id),
                back = cardImageLoader.getBackside(cardImageLoader.isSanctuary(card.id))
            )

            // show front of card
            cardView.showFront()

            // get player index
            val activePlayer = game.gameState.playerList[game.gameState.currentPlayer]

            // online check
            val isMyTurn = if (game.gameState.isOnline) {
                rootService.networkService.client?.playerName == activePlayer.name
            } else {
                // hot-seat mode
                true
            }

            // check for EXPLORING_REGION phase
            val isRightPhase = game.gameState.currentPhase == Phase.EXPLORING_REGION

            // player action
            if (isMyTurn && isRightPhase) {
                // hover effect
                var isHovered = false
                cardView.onMouseEntered = {
                    if (!isHovered) {
                        cardView.posY -= 20
                        isHovered = true
                    }
                }
                cardView.onMouseExited = {
                    if (isHovered) {
                        cardView.posY += 20
                        isHovered = false
                    }
                }

                // play region
                cardView.onMouseClicked = {
                    rootService.playerActionService.playRegionCard(card)
                }
            } else {
                cardView.onMouseEntered = null
                cardView.onMouseExited = null
                cardView.onMouseClicked = null
            }

            currentPlayerHand.add(cardView)
        }
    }

    /**
     * function to update the bottom players region cards
     */
    private fun updateBottomPlayerRegionCards(playerName: Player) {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        currentPlayerPlayedRegions.clear()

        for (card in playerName.playerRegionCards) {
            val cardView = CardView(
                height = 150,
                width = 150,
                front = cardImageLoader.getCardImage(card.id),
                back = cardImageLoader.getBackside(cardImageLoader.isSanctuary(card.id))
            )

            cardView.showFront()
            currentPlayerPlayedRegions.add(cardView)
        }
    }

    /**
     * function to update the bottom players sanctuary cards
     */
    private fun updateBottomPlayerSanctuaryCards(playerName: Player) {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        for (col in 0 until currentPlayerSanctuaryCards.columns) {
            for (row in 0 until currentPlayerSanctuaryCards.rows) {
                currentPlayerSanctuaryCards[col, row] = null
            }
        }

        playerName.playerSanctuaryCards.forEachIndexed { index, card ->
            val cardView = CardView(
                height = 150,
                width = 97,
                front = cardImageLoader.getCardImage(card.id),
                back = cardImageLoader.getBackside(cardImageLoader.isSanctuary(card.id))
            )
            cardView.showFront()

            // fill grid from bottom right corner
            // column
            val columnIndex = 7 - (index / 2)
            // row
            val rowIndex = 1 - (index % 2)

            currentPlayerSanctuaryCards[columnIndex, rowIndex] = cardView
        }
    }

    /**
     * function to update all bottom player components
     */
    private fun updateBottomPlayer(bottomPlayerName: Player) {
        updateBottomPlayerName(bottomPlayerName)
        updateBottomPlayerHand(bottomPlayerName)
        updateBottomPlayerRegionCards(bottomPlayerName)
        updateBottomPlayerSanctuaryCards(bottomPlayerName)
    }

    /**
     * function to update on single opponent area; contains his name label, handCards, regionCards & sanctuaryCards
     */
    private fun updateOpponents(bottomPlayerName: Player) {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        for (col in 0 until otherPlayersLayout.columns) {
            for (row in 0 until otherPlayersLayout.rows) {
                otherPlayersLayout[col, row] = null
            }
        }

        // get all players except bottom player
        val opponents = game.gameState.playerList.filter { it != bottomPlayerName }

        // fill grid for each player
        opponents.forEachIndexed { columnIndex, player ->
            //--------------------------------------------
            // row 0: player name label
            val otherNameLabelColor = hexToVisual("#7b6675")
            val otherPlayerNameLabel = Label(
                width = 100,
                height = 30,
                text = player.name,
                font = Font(color = Color.BLACK,family =  "Gagalin", fontWeight = Font.FontWeight.BOLD),
                alignment = Alignment.CENTER,
                visual = otherNameLabelColor
            ).apply {
                BorderRadius.XXL
            }

            // highlight player name if it is players turn
            if (player == game.gameState.playerList[game.gameState.currentPlayer]) {
                otherPlayerNameLabel.font = Font(20, color = Color.RED, fontWeight = Font.FontWeight.BOLD)
            }

            otherPlayersLayout[columnIndex, 0] = otherPlayerNameLabel
            //------------------------------------------------

            //--------------------------------------------
            // row 2: player hand
            // handCardsPane(otherPLayerHand) -> for scaling
            val otherPlayerHand = LinearLayout<CardView>(
                width = 380,
                height = 90,
                spacing = 5,
                visual = ColorVisual.TRANSPARENT,
                alignment = Alignment.CENTER
            )

            for (card in player.handCards) {
                val cardView = CardView(
                    height = 90,
                    width = 90,
                    front = cardImageLoader.getCardImage(card.id),
                    back = cardImageLoader.getBackside(cardImageLoader.isSanctuary(card.id))
                )

                // show front of card
                cardView.showFront()

                otherPlayerHand.add(cardView)
            }

            val handCardsPane = Pane<ComponentView>(
                width = otherPlayerHand.width,
                height = otherPlayerHand.height,
                visual = ColorVisual.TRANSPARENT
            )

            handCardsPane.add(otherPlayerHand)

            val isLeft = (columnIndex == 0)
            val isRight = (columnIndex == opponents.size - 1)

            otherPlayerHand.apply {
                onMouseEntered = {
                    handCardsPane.toFront()

                    // zoom
                    scaleX = 1.5
                    scaleY = 1.5

                    if (isLeft) {
                        posX = 30.0
                    } else if (isRight) {
                        posX = -30.0
                    }
                }
                onMouseExited = {
                    scaleX = 1.0
                    scaleY = 1.0
                    posX =  0.0
                }
            }

            otherPlayersLayout[columnIndex, 1] = handCardsPane
            //--------------------------------------------

            //--------------------------------------------
            // row 3: player region cards
            val otherPlayerRegionCards = GridPane<CardView>(
                columns = 4,
                rows = 2,
                spacing = 5,
                layoutFromCenter = false,
                visual = ColorVisual.TRANSPARENT
            ).apply {
                // hover effect
                onMouseEntered = {
                    scaleX = 1.5
                    scaleY = 1.5
                    this.toFront()

                }
                onMouseExited = {
                    scaleX = 1.0
                    scaleY = 1.0
                }
            }

            player.playerRegionCards.forEachIndexed { index, card ->
                val cardView = CardView(
                    height = 90,
                    width = 90,
                    front = cardImageLoader.getCardImage(card.id),
                    back = cardImageLoader.getBackside(cardImageLoader.isSanctuary(card.id))
                )
                cardView.showFront()

                // position in grid
                val col = index % 4
                val row = index / 4

                otherPlayerRegionCards[col, row] = cardView
            }

            otherPlayersLayout[columnIndex, 2] = otherPlayerRegionCards
            //--------------------------------------------

            //--------------------------------------------
            // row 4: player sanctuary cards
            val otherPlayerSanctuary = LinearLayout<CardView>(
                width = 380,
                height = 90,
                spacing = -15,
                visual = ColorVisual.TRANSPARENT,
                alignment = Alignment.CENTER
            ).apply {
                // hover effect
                onMouseEntered = {
                    scaleX = 1.5
                    scaleY = 1.5
                    this.toFront()

                }
                onMouseExited = {
                    scaleX = 1.0
                    scaleY = 1.0
                }
            }

            for (card in player.playerSanctuaryCards) {
                val cardView = CardView(
                    height = 90,
                    width = 58,
                    front = cardImageLoader.getCardImage(card.id),
                    back = cardImageLoader.getBackside(cardImageLoader.isSanctuary(card.id))
                )

                // show front of card
                cardView.showFront()

                otherPlayerSanctuary.add(cardView)
            }

            otherPlayersLayout[columnIndex, 3] = otherPlayerSanctuary
            //--------------------------------------------
        }
    }

    /**
     * function to update the sanctuary card stack
     */
    private fun updateSanctuaryCardStack() {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        sanctuaryCardStack.clear()

        // get top card
        val topCard = game.gameState.sanctuaryCardsStack.firstOrNull()

        if (topCard != null) {
            val cardView = CardView(
                height = 180,
                width = 117,
                front = cardImageLoader.getCardImage(topCard.id),
                back = cardImageLoader.getBackside(cardImageLoader.isSanctuary(topCard.id))
            )
            cardView.showFront()

            sanctuaryCardStack.add(cardView)
        } else {
            val cardView = CardView(
                height = 180,
                width = 117,
                front = ImageVisual("cards/empty_slot.png"),
                back = ImageVisual("cards/empty_slot.png")
            )
            cardView.showFront()

            sanctuaryCardStack.add(cardView)
        }
    }

    /**
     * function to update the region card stack
     */
    private fun updateRegionCardStack() {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        regionCardStack.clear()

        // get top card
        val topCard = game.gameState.regionCardsStack.firstOrNull()

        if (topCard != null) {
            val cardView = CardView(
                height = 180,
                width = 180,
                front = cardImageLoader.getCardImage(topCard.id),
                back = cardImageLoader.getBackside(cardImageLoader.isSanctuary(topCard.id))
            )
            cardView.showFront()

            regionCardStack.add(cardView)
        } else {
            val cardView = CardView(
                height = 180,
                width = 180,
                front = ImageVisual("cards/empty_slot.png"),
                back = ImageVisual("cards/empty_slot.png")
            )
            cardView.showFront()

            regionCardStack.add(cardView)
        }
    }

    /**
     * function to update the center region cards
     */
    private fun updateCenterRegionCards() {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        centerRegionCards.clear()

        game.gameState.newRegionsField.forEach { card ->
            val cardView = CardView(
                height = 180,
                width = 180,
                front = cardImageLoader.getCardImage(card.id),
                back = cardImageLoader.getBackside(cardImageLoader.isSanctuary(card.id))
            )
            cardView.showFront()

            // get active player
            val activePlayer = game.gameState.playerList[game.gameState.currentPlayer]
            val isMyTurn = if (game.gameState.isOnline) {
                rootService.networkService.client?.playerName == activePlayer.name
            } else {
                // in hot-seat it is always "my turn"
                true
            }

            // check for ENDING_EXPLORATION phase
            val isRightPhase = game.gameState.currentPhase == Phase.EXPLORING_REGION

            if (isMyTurn && isRightPhase) {
                cardView.onMouseClicked = {
                    // hover effect
                    var isHovered = false
                    cardView.onMouseEntered = {
                        if (!isHovered) {
                            cardView.posY -= 20
                            isHovered = true
                        }
                    }
                    cardView.onMouseExited = {
                        if (isHovered) {
                            cardView.posY += 20
                            isHovered = false
                        }
                    }

                    // player action
                    rootService.playerActionService.pickRegionCard(card)
                }
            } else {
                cardView.onMouseClicked = null
            }

            centerRegionCards.add(cardView)
        }
    }

    /**
     * function to update all generell game components
     */
    private fun updateGenerellGameComponents() {
        updateSanctuaryCardStack()
        updateRegionCardStack()
        updateCenterRegionCards()
    }

    /**
     * function to update the end turn button
     */
    private fun updateEndTurnButton() {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        endTurnButton.isVisible = false

        val activePlayer = game.gameState.playerList[game.gameState.currentPlayer]

        val isMyTurn = if (game.gameState.isOnline) {
            rootService.networkService.client?.playerName == activePlayer.name
        } else {
            true
        }

        // button hidden when not myTurn
        if (!isMyTurn) return

        // button visible after EXPLORING REGION phase OR after ENDING EXPLORATION phase
        if (game.gameState.currentPhase == Phase.EXPLORING_REGION) {
            if (activePlayer.playedRegion != null) {
                endTurnButton.isVisible = true
            }
        } else if (game.gameState.currentPhase == Phase.ENDING_EXPLORATION) {
            // when player hand has 3 cards, he has picked a new region card from center and can end his turn
            if (activePlayer.handCards.size == 3) {
                endTurnButton.isVisible = true
            }
        }
    }

    /**
     * function to update pause/undo/redo buttons
     */
    private fun updateGameButtons() {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        val isHotSeat = !game.gameState.isOnline

        undoButton.isVisible = isHotSeat && game.undoStack.isNotEmpty()
        redoButton.isVisible = isHotSeat && game.redoStack.isNotEmpty()
    }

    /**
     * function to update the select sanctuaries overlay
     */
    private fun updateSanctuaryOverlay() {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        val activePlayer = game.gameState.playerList[game.gameState.currentPlayer]

        val isMyTurn = if (game.gameState.isOnline) {
            rootService.networkService.client?.playerName == activePlayer.name
        } else {
            true
        }

        val showOverlay = isMyTurn && game.gameState.currentPhase == Phase.FINDING_SANCTUARIES
                && activePlayer.selectableSanctuaryCards.isNotEmpty()

        if (showOverlay) {
            selectSanctuaryPane.isVisible = true

            selectSanctuaryLayout.clear()

            activePlayer.selectableSanctuaryCards.forEach { card ->
                val cardView = CardView(
                    height = 200,
                    width = 200,
                    front = cardImageLoader.getCardImage(card.id),
                    back = cardImageLoader.getBackside(cardImageLoader.isSanctuary(card.id))
                ).apply {
                    showFront()
                    onMouseClicked = {
                        rootService.playerActionService.pickSanctuaryCard(card)
                        selectSanctuaryPane.isVisible = false
                    }
                }
                selectSanctuaryLayout.add(cardView)
            }
        } else {
            selectSanctuaryPane.isVisible = false
            selectSanctuaryLayout.clear()
        }
    }

    /**
     * function to update all components at once
     */
    private fun updateAll() {
        val game = rootService.currentGame
        checkNotNull(game) {"No started game found."}

        val bottomPlayer = if (game.gameState.isOnline) {
            val localName = rootService.networkService.client?.playerName
            game.gameState.playerList.find { it.name == localName }
                ?: game.gameState.playerList[game.gameState.currentPlayer]
        } else {
            game.gameState.playerList[game.gameState.currentPlayer]
        }

        updateBottomPlayer(bottomPlayer)
        updateOpponents(bottomPlayer)

        updateGenerellGameComponents()
        updateGameButtons()

        updateEndTurnButton()
        updateSanctuaryOverlay()
    }

    /**
     * ----------------------------------------------------------------------------------------------------
     * REFRESH METHODS
     * ----------------------------------------------------------------------------------------------------
     */

    /**
     * refresh after start & load
     */
    override fun refreshAfterStartGame() {
        if (rootService.currentGame == null) return
        updateAll()
    }

    override fun refreshAfterLoadGame() {
        if (rootService.currentGame == null) return
        updateAll()
    }

    /**
     * refresh after undo
     */
    override fun refreshAfterUndo() {
        if (rootService.currentGame == null) return
        updateAll()
    }

    /**
     * refresh after redo
     */
    override fun refreshAfterRedo() {
        if (rootService.currentGame == null) return
        updateAll()
    }

    /**
     * refresh after playRegionCard
     */
    override fun refreshAfterPlayRegionCard() {
        if (rootService.currentGame == null) return
        updateAll()
    }

    /**
     * refresh after pickSanctuaryCard
     */
    override fun refreshAfterPickSanctauryCard() {
        if (rootService.currentGame == null) return
        updateAll()
    }

    /**
     * refresh after pickRegionCard
     */
    override fun refreshAfterPickRegionCard() {
        if (rootService.currentGame == null) return
        updateAll()
    }

    /**
     * refresh after advancedCardSelected
     */
    override fun refreshAfterAdvancedCardSelected() {
        if (rootService.currentGame == null) return
        updateAll()
    }

    /**
     * refresh after end turn
     */
    override fun refreshAfterEndTurn() {
        if (rootService.currentGame == null) return
        updateAll()
    }

    /**
     * refresh after sanctuary card selected
     */
    override fun refreshAfterSanctuaryCardsSelected() {
        if (rootService.currentGame == null) return
        updateAll()
    }

}