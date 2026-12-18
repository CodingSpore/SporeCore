package me.clearedSpore.sporeCore.commands.moderation.mode

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.*
import co.aikar.commands.bukkit.contexts.OnlinePlayer
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.legacyToMiniMessage
import me.clearedSpore.sporeAPI.util.CC.red
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.Logger
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeAPI.util.log
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.extension.PlayerExtension.userFail
import me.clearedSpore.sporeCore.features.chat.channel.ChatChannelService.chatService
import me.clearedSpore.sporeCore.features.mode.ModeService
import me.clearedSpore.sporeCore.features.mode.`object`.Mode
import me.clearedSpore.sporeCore.util.Perm
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.command.ConsoleCommandSender
import org.bukkit.entity.Player

@CommandAlias("%modealias")
@CommandPermission(Perm.MODE_ALLOW)
class CustomModeCommand(
    val mode: Mode,
) : SporeCommand() {

    @Default
    fun onModeToggle(sender: CommandSender, @Optional @Name("target") target: OnlinePlayer?) {
        var suffix = if (sender is Player) chatService?.getPlayerSuffix(sender)?.legacyToMiniMessage() ?: "" else ""
        if (target == null && sender is ConsoleCommandSender) {
            sender.sendMessage("§cConsole must provide a target!")
            return
        }

        val service = ModeService
        if (service.getModeById(mode.id) == null) {
            sender.sendMessage("Failed to apply mode!".red())
            return
        }

        if (target == null) {
            val player = Bukkit.getPlayer(sender.name)
            if (player == null) {
                sender.userFail()
                return
            }

            if (!player.hasPermission(mode.permission)) {
                player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You don't have permission to toggle this mode!")
                return
            }

            val enabled = service.isInMode(player)
            val status = if (enabled == true) "Disabled" else "Enabled"

            service.toggleMode(player, mode.id, true)
            sender.sendMessage("$status ${mode.name} mode".blue())
            Logger.log(SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(), suffix, sender, Perm.LOG, "$status ${mode.name}", SporeCore.instance.coreConfig.general.senderReceiveStaffLogs)
        } else {

            if (!sender.hasPermission(Perm.MODE_OTHERS) && !sender.hasPermission(mode.permission)) {
                sender.sendMessage("You don't have permission to toggle that mode for another player!".red())
                return
            }

            val enabled = service.isInMode(target.player)
            val status = if (enabled == true) "Disabled" else "Enabled"

            service.toggleMode(target.player, mode.id, false)
            sender.sendMessage("$status ${mode.name} mode for ${target.player.name}".blue())
            Logger.log(SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(), suffix, sender, Perm.LOG, "$status ${mode.name} mode for ${target.player.name}", SporeCore.instance.coreConfig.general.senderReceiveStaffLogs)
        }
    }
}