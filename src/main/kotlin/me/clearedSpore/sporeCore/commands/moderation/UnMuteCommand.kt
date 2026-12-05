package me.clearedSpore.sporeCore.commands.moderation

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.*
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.legacyToMiniMessage
import me.clearedSpore.sporeAPI.util.CC.red
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.Message
import me.clearedSpore.sporeCore.extension.PlayerExtension.userFail
import me.clearedSpore.sporeCore.extension.PlayerExtension.userJoinFail
import me.clearedSpore.sporeCore.features.chat.channel.ChatChannelService.chatService
import me.clearedSpore.sporeCore.features.punishment.PunishmentService
import me.clearedSpore.sporeCore.features.punishment.`object`.PunishmentType
import me.clearedSpore.sporeCore.user.User
import me.clearedSpore.sporeCore.user.UserManager
import me.clearedSpore.sporeCore.util.Perm
import me.clip.placeholderapi.PlaceholderAPI
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.command.ConsoleCommandSender
import org.bukkit.entity.Player
import org.incendo.cloud.annotation.specifier.Greedy
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission

class UnMuteCommand : SporeCommand() {

    @Command("unmute <player> [reason]")
    @Permission(Perm.UNMUTE)
    fun onUnmute(
        sender: CommandSender,
        @Argument("player", suggestions = "players") targetName: String,
        @Argument("reason") @Greedy reason: String?) {
        val target = Bukkit.getOfflinePlayer(targetName)
        val targetUser = UserManager.get(target) ?: run {
            sender.userJoinFail()
            return
        }

        val senderUser: User = when (sender) {
            is Player -> UserManager.get(sender) ?: run { sender.userFail(); return }
            is ConsoleCommandSender -> UserManager.getConsoleUser()
            else -> run {
                sender.sendMessage("Unable to resolve sender user.".red())
                return
            }
        }

        val activePunishment = targetUser.getActivePunishment(PunishmentType.MUTE)
            ?: targetUser.getActivePunishment(PunishmentType.TEMPMUTE)

        if (activePunishment == null) {
            sender.sendMessage("${target.name} is not currently muted.".red())
            return
        }

        val success = targetUser.unmute(senderUser, activePunishment.id, reason ?: "No reason provided")

        var format = ""
        var suffix: String
        var targetSuffix = ""

        if (sender is Player) {
            suffix = chatService?.getPlayerSuffix(sender)?.legacyToMiniMessage() ?: ""
            targetSuffix = if (Bukkit.getOnlinePlayers().contains(target.player)) chatService?.getPlayerSuffix(targetUser.player)?.legacyToMiniMessage() ?: "" else ""

            format = PunishmentService.config.logs.unMute
                .replace("%ranksuffix%", suffix)
                .replace("%targetSuffix", targetSuffix)
            if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                PlaceholderAPI.setPlaceholders(sender, format)
            }
        }
        if (success) {
            val msg = format
            val formatted = PunishmentService.buildRemovalMessage(
                msg,
                activePunishment,
                targetUser,
                senderUser,
                reason ?: "No reason provided"
            )
            Message.broadcastMessageWithPermission(formatted, Perm.PUNISH_LOG)
            sender.sendMessage("Successfully unmuted ${targetSuffix}${target.name}.".blue())
        } else {
            sender.sendMessage("Failed to unmute ${targetSuffix}${target.name}.".red())
        }
    }
}

