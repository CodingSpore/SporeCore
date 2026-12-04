package me.clearedSpore.sporeCore.commands

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.*
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.legacyToMiniMessage
import me.clearedSpore.sporeAPI.util.CC.red
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeCore.extension.PlayerExtension.userJoinFail
import me.clearedSpore.sporeCore.features.chat.channel.ChatChannelService.chatService
import me.clearedSpore.sporeCore.features.chat.color.ChatColorService
import me.clearedSpore.sporeCore.menu.chatcolor.ChatColorMenu
import me.clearedSpore.sporeCore.menu.chatcolor.ChatGradientsMenu
import me.clearedSpore.sporeCore.user.UserManager
import me.clearedSpore.sporeCore.util.Perm
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission

class ChatColorCommand : SporeCommand() {

    @Command("cc")
    @Command("chatcolor")
    @Permission(Perm.CHATCOLOR)
    fun onChatColor(player: Player) {
        ChatColorMenu(player).open(player)
    }

    @Command("gradients")
    @Permission(Perm.CHATCOLOR)
    fun onGradients(player: Player) {
        ChatGradientsMenu(player).open(player)
    }


    @Command("cc set <player> <color>")
    @Command("chatcolor set <player> <color>")
    @Permission(Perm.ADMIN)
    fun onSetColor(
        sender: CommandSender,
        @Argument("player", suggestions = "players") targetName: String,
        @Argument("color") color: String
    ) {
        val target = Bukkit.getOfflinePlayer(targetName)
        val targetSuffix = if (Bukkit.getOnlinePlayers().contains(target)) chatService?.getPlayerSuffix(target.player)?.legacyToMiniMessage() ?: "" else ""

        val user = UserManager.get(target)

        if (user == null) {
            sender.userJoinFail()
            return
        }

        val color = ChatColorService.getColorByKey(color)

        if (color == null) {
            sender.sendMessage("That color does not exist!".red())
            return
        }

        ChatColorService.setColor(user, color)
        sender.sendMessage("You have set $targetSuffix$targetName".blue() + "'s chatcolor to $color".blue())

    }
}