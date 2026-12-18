package me.clearedSpore.sporeCore.commands.gamemode

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.*
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.red
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.CC.white
import me.clearedSpore.sporeAPI.util.Logger
import me.clearedSpore.sporeCore.acf.targets.`object`.TargetPlayers
import me.clearedSpore.sporeAPI.annotation.RegisterCommand
import me.clearedSpore.sporeAPI.util.CC.legacyToMiniMessage
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeAPI.util.Message.sendSuccessMessage
import me.clearedSpore.sporeAPI.util.log
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.features.chat.channel.ChatChannelService.chatService
import me.clearedSpore.sporeCore.util.Perm
import org.bukkit.GameMode
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission
import org.incendo.cloud.bukkit.data.MultiplePlayerSelector

@RegisterCommand
class SpectatorCommand : SporeCommand() {

    @Command("spectator [targets]")
    @Command("gmsp [targets]")
    @Permission(Perm.SPECTATOR)
    fun onSpectator(sender: CommandSender, @Argument("targets", suggestions = "players") targets: MultiplePlayerSelector?) {
        val suffix = if (sender is Player) chatService?.getPlayerSuffix(sender)?.legacyToMiniMessage() ?: "" else ""

        if (targets == null) {
            check(sender is Player) { "You must specify a target." }
            sender.gameMode = GameMode.SPECTATOR
            sender.sendMessage("Your gamemode has been updated to Spectator".blue())
            Logger.log(
                SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(),
                suffix,
                sender,
                Perm.LOG,
                "&rchanged their gamemode to Spectator",
                SporeCore.instance.coreConfig.general.senderReceiveStaffLogs
            )
            return
        }

        if (!sender.hasPermission(Perm.GAMEMODE_OTHERS)) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You don't have permission to set the gamemodes of others")
            return
        }

        val players = targets.values()

        if (players.isEmpty()) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "No players matched that selector.")
            return
        }

        players.forEach { target ->
            target.gameMode = GameMode.SPECTATOR
            val targetSuffix = chatService?.getPlayerSuffix(target)?.legacyToMiniMessage() ?: ""
            if (targets.values().size == 1) {
                Logger.log(SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(), suffix, sender, Perm.LOG, "changed $targetSuffix${target.name}&r&f’s gamemode to Spectator", SporeCore.instance.coreConfig.general.senderReceiveStaffLogs)
                sender.sendMessage("You updated ".blue() + targetSuffix.translate() + target.name + "’s gamemode to Spectator.".blue())
                target.player?.sendMessage("Your gamemode has been updated to Spectator".blue())
                return
            } else {
                target.player?.sendMessage("Your gamemode has been updated to Spectator".blue())
            }
        }
        Logger.log(SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(), suffix, sender, Perm.LOG, "changed everyone’s gamemode to Spectator", SporeCore.instance.coreConfig.general.senderReceiveStaffLogs)
        sender.sendMessage("You updated everyone’s gamemode to Spectator.".blue())
    }
}
