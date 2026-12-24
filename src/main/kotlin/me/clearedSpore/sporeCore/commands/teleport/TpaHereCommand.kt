package me.clearedSpore.sporeCore.commands.teleport

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.CommandAlias
import co.aikar.commands.annotation.CommandCompletion
import co.aikar.commands.annotation.Default
import co.aikar.commands.bukkit.contexts.OnlinePlayer
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeCore.SporeCore
import org.bukkit.entity.Player
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command

class TpaHereCommand : SporeCommand() {

    @Command("tpahere <player>")
    fun onTpaHere(sender: Player, @Argument("player", suggestions = "players") target: Player) {
        if (!target.isOnline) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "That player is not online!")
            return
        }
        TeleportRequestService.sendRequest(sender, target, TeleportRequestService.RequestType.TPAHERE)
    }
}
