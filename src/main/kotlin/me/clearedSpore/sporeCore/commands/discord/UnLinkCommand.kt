package me.clearedSpore.sporeCore.commands.discord

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.CommandAlias
import co.aikar.commands.annotation.CommandPermission
import co.aikar.commands.annotation.Default
import me.clearedSpore.sporeAPI.util.CC.red
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.CC.white
import me.clearedSpore.sporeAPI.util.Confirmation
import me.clearedSpore.sporeAPI.util.Message.sendSuccessMessage
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.extension.PlayerExtension.userFail
import me.clearedSpore.sporeCore.features.discord.`object`.DiscordLinks
import me.clearedSpore.sporeCore.user.UserManager
import me.clearedSpore.sporeCore.util.Perm
import org.bukkit.entity.Player
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission

class UnLinkCommand : SporeCommand() {

    @Command("unlink")
    @Permission(Perm.LINK)
    fun onUnLink(player: Player) {
        val user = UserManager.get(player)
        if (user == null) {
            player.userFail()
            return
        }


        val discordId = user.discordID ?: DiscordLinks.discordIdFor(player.uniqueId)

        if (discordId == null) {
            player.sendMessage("You have not linked your account yet!".red())
            player.sendMessage("Run".red() + " /link".white() + " to link".red())
            return
        }

        if (Confirmation.isPlayerPending(player.uniqueId)) {
            DiscordLinks.unlink(discordId)
            user.discordID = null
            UserManager.save(user, SporeCore.instance.coreConfig.general.debug)
            player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSuccessfully unlinked your account!")
            Confirmation.removePlayer(player.uniqueId)
        } else {
            Confirmation.addPlayer(player.uniqueId)
        }
    }
}