package service

import entity.Faraway
import entity.GameState
import entity.Player
import kotlinx.serialization.Serializable

/**
 * The root service class is responsible for managing services and the entity layer reference.
 * This class acts as a central hub for every other service within the application.
 */


@Serializable
class RootService {


    /** The connected [GameService] for this rootService */
    val gameService = GameService(this)

    /** The connected [PlayerActionService] for this rootService */
    val playerActionService = PlayerActionService(this)

    /**
     * The currently active [entity.KartentreppeGame]. Can be `null`, if no game has started yet.
     */
    val botService = BotService(this)
    var currentGame: Faraway? = null

    /**
     * Adds the provided [newRefreshable] to all services connected to this root service
     *
     * @param newRefreshable The [Refreshable] to be added
     */
    fun addRefreshable(newRefreshable: Refreshable) {
        gameService.addRefreshable(newRefreshable)
        playerActionService.addRefreshable(newRefreshable)
        botService.addRefreshable(newRefreshable)
    }

    /**
     * Adds each of the provided [newRefreshables] to all services
     * connected to this root service
     *
     * @param newRefreshables The [Refreshable]s to be added
     */
    fun addRefreshables(vararg newRefreshables: Refreshable) {
        newRefreshables.forEach { addRefreshable(it) }
    }

    fun notifyAllBots(method: Refreshable.() -> Unit){
        val game = currentGame
        checkNotNull(game)
        game.gameState.playerList.forEach {player ->
            if(player.isBot){
                botService.onNotifyBot(player, ActionType.getActionTypeFromRefreshable(method))
            }
        }

    }
}

