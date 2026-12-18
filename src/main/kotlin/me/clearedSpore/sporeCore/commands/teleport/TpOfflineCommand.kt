package me.clearedSpore.sporeCore.commands.teleport

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.*
import io.papermc.paper.command.brigadier.argument.ArgumentTypes.player
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.Logger
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.acf.targets.`object`.TargetPlayers
import me.clearedSpore.sporeAPI.annotation.RegisterCommand
import me.clearedSpore.sporeAPI.util.CC.legacyToMiniMessage
import me.clearedSpore.sporeAPI.util.Message.sendSuccessMessage
import me.clearedSpore.sporeAPI.util.log
import me.clearedSpore.sporeCore.extension.PlayerExtension.uuidStr
import me.clearedSpore.sporeCore.features.chat.channel.ChatChannelService.chatService
import me.clearedSpore.sporeCore.features.logs.LogsService
import me.clearedSpore.sporeCore.features.logs.`object`.LogType
import me.clearedSpore.sporeCore.user.UserManager
import me.clearedSpore.sporeCore.util.Perm
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission

@CommandAlias("tpo|tpoffline")
@CommandPermission(Perm.TELEPORT)
@RegisterCommand
class TpOfflineCommand : SporeCommand() {

    @Command("tpo <player>")
    @Command("tpoffline <player>")
    @Permission(Perm.TELEPORT + ".offline")
    fun onTpOffline(
        sender: CommandSender,
        @Argument("player", suggestions = "players") target: OfflinePlayer
    ) {
        var suffix = if (sender is Player) chatService?.getPlayerSuffix(sender)?.legacyToMiniMessage() ?: "" else ""
        val targetPlayer = Bukkit.getOfflinePlayer(target.uniqueId)

        val shouldLog = SporeCore.instance.coreConfig.logs.teleports

        if (sender !is Player) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Only a player can use this command")
            return
        }
        val user = UserManager.get(targetPlayer)

        if (user == null) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "That player does not exist.")
            return
        }

        if (target.isOnline) {
            sender.chat("/tp ${target.name}")
            return
        }

        if (user.lastLocation == null) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "That user doesn't have a last location to teleport to.")
            return
        }

        sender.teleportAsync(user.lastLocation!!)
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fTeleported to offline player ${targetPlayer.name}.")
        Logger.log(SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(), suffix, sender, Perm.LOG, "teleported to offline player ${targetPlayer.name}", SporeCore.instance.coreConfig.general.senderReceiveStaffLogs)
        LogsService.addLog(sender.uuidStr(), "Teleported to offline player ${target.name}", LogType.TELEPORT)
    }
}
