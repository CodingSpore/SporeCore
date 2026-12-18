package me.clearedSpore.sporeCore.commands

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.CommandAlias
import co.aikar.commands.annotation.CommandPermission
import co.aikar.commands.annotation.Default
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeAPI.annotation.RegisterCommand
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.extension.PlayerExtension.userFail
import me.clearedSpore.sporeCore.user.UserManager
import me.clearedSpore.sporeCore.util.Perm
import me.clearedSpore.sporeCore.util.TeleportService.awaitTeleport
import org.bukkit.entity.Player
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission

@RegisterCommand
class BackCommand : SporeCommand() {

    @Command("back")
    @Permission(Perm.BACK)
    fun onBack(player: Player) {
        val user = UserManager.get(player)
        if (user == null) {
            player.userFail()
            return
        }

        val currentLocation = player.location
        val lastLocation = user.lastLocation

        if (lastLocation == null) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You don't have any locations to teleport to!")
            return
        }

        player.awaitTeleport(lastLocation)
        user.lastLocation = currentLocation
    }
}