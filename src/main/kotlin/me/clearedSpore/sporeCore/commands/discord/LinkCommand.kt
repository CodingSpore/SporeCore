package me.clearedSpore.sporeCore.commands.discord

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.CommandAlias
import co.aikar.commands.annotation.CommandPermission
import co.aikar.commands.annotation.Default
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.red
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.CC.white
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.extension.PlayerExtension.userFail
import me.clearedSpore.sporeCore.features.discord.DiscordService
import me.clearedSpore.sporeCore.user.UserManager
import me.clearedSpore.sporeCore.util.Perm
import org.bukkit.entity.Player
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission

class LinkCommand : SporeCommand() {

    @Command("link")
    @Permission(Perm.LINK)
    fun onLink(player: Player) {
        val user = UserManager.get(player)
        if (user == null) {
            player.userFail()
            return
        }

        if (user.discordID != null) {
            player.sendMessage("You have already linked your account!".red())
            return
        }

        if (DiscordService.hasCode(player.uniqueId)) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You already have a code!")
            return
        }

        val code = DiscordService.generateCode(player.uniqueId)
        player.sendMessage("Your link code is: $code".blue())
        player.sendMessage("Run ".blue() + "/link $code".white() + " in Discord.".blue())
        player.sendMessage("This code expires in &f1 minute".blue() + "!".blue())
    }

}