package entity

/**
 * Extension functions to create deep copies of game entities.
 *
 * These functions are used to safely implement undo- und redo by copying
 * mutable objects and lists, so that changes do not affect previous game states.
 */

/** Deep copy for Card */
fun Card.deepCopy(): Card = Card(
    id = id,
    sanctuary = sanctuary,
    biome = biome,
    time = time.copy(),
    wonders = wonders.copy(),
    clue = clue,
    quest = quest
)

/** Deep copy for Player */
fun Player.deepCopy(): Player = Player(
    name = name,
    points = points,
    isHost = isHost,
    isBot = isBot,
    type = type,
    playedRegion = null
).also { copy ->
    copy.handCards = handCards.map { it.deepCopy() }.toMutableList()
    copy.playerRegionCards = playerRegionCards.map { it.deepCopy() }.toMutableList()
    copy.playerSanctuaryCards = playerSanctuaryCards.map { it.deepCopy() }.toMutableList()
    copy.selectableSanctuaryCards = selectableSanctuaryCards.map { it.deepCopy() }.toMutableList()
    copy.advancedHandCards = advancedHandCards.map { it.deepCopy() }.toMutableList()
}

/** Deep copy for GameState */
fun GameState.deepCopy(): GameState = GameState(
    currentPlayer = currentPlayer,
    round = round,
    isOnline = isOnline,
    simSpeed = simSpeed,
    random = random,
    advanced = advanced
).also { copy ->
    copy.regionCardsStack = regionCardsStack.map { it.deepCopy() }.toMutableList()
    copy.discardPile = discardPile.map { it.deepCopy() }.toMutableList()
    copy.sanctuaryCardsStack = sanctuaryCardsStack.map { it.deepCopy() }.toMutableList()
    copy.newRegionsField = newRegionsField.map { it.deepCopy() }.toMutableList()
    copy.playerList = playerList.map { it.deepCopy() }.toMutableList()
}

/** Deep copy for Time */
fun Time.deepCopy(): Time = Time(
    night = night,
    duration = duration
)

/** Deep copy for Wonders */
fun Wonders.deepCopy(): Wonders = Wonders(
    mineral = mineral,
    animal = animal,
    plant = plant
)
