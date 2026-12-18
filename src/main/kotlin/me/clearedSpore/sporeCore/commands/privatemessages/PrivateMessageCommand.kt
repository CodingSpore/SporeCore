package me.clearedSpore.sporeCore.commands.privatemessages

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.CommandAlias
import co.aikar.commands.annotation.CommandCompletion
import co.aikar.commands.annotation.Default
import co.aikar.commands.annotation.Syntax
import me.clearedSpore.sporeAPI.annotation.RegisterCommand
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.legacyToMiniMessage
import me.clearedSpore.sporeAPI.util.CC.red
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.CC.white
import me.clearedSpore.sporeAPI.util.Cooldown
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeAPI.util.StringUtil.joinWithSpaces
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.extension.PlayerExtension.userJoinFail
import me.clearedSpore.sporeCore.extension.PlayerExtension.uuidStr
import me.clearedSpore.sporeCore.features.chat.channel.ChatChannelService.chatService
import me.clearedSpore.sporeCore.features.logs.LogsService
import me.clearedSpore.sporeCore.features.logs.`object`.LogType
import me.clearedSpore.sporeCore.features.setting.impl.PrivateMessagesSetting
import me.clearedSpore.sporeCore.features.setting.impl.SocialSpySetting
import me.clearedSpore.sporeCore.user.UserManager
import me.clearedSpore.sporeCore.util.Perm
import me.clearedSpore.sporeCore.util.Util.noTranslate
import org.bukkit.Bukkit
import org.bukkit.Sound
import org.bukkit.entity.Player
import org.incendo.cloud.annotation.specifier.Greedy
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command

class PrivateMessageCommand : SporeCommand() {

    @Command("whisper <player> <text>")
    @Command("pm <player> <text>")
    @Command("msg <player> <text>")
    @Command("tell <player> <text>")
    fun onMessage(
        player: Player,
        @Argument("player", suggestions = "players") target: Player,
        @Argument("text") @Greedy messageParts: String
    ) {
        var suffix = chatService?.getPlayerSuffix(player)?.legacyToMiniMessage() ?: ""
        val message: String = messageParts.joinWithSpaces()
        var targetSuffix = chatService?.getPlayerSuffix(target)?.legacyToMiniMessage() ?: ""

        if (Cooldown.isOnCooldown("msg_cooldown", player.uniqueId)) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Please wait before doing that again")
            return
        }


        if (!target.isOnline) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "That player is not online!")
            return
        }

        val user = UserManager.get(target)

        if (user == null) {
            player.userJoinFail()
            return
        }

        if (!user.getSettingOrDefault(PrivateMessagesSetting()) && !player.hasPermission(Perm.PM_BYPASS)) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "That player has private messages disabled!".red())
            return
        }

        PMService.setLastSender(player, target)

        Cooldown.addCooldown("msg_cooldown", player.uniqueId)
        player.sendMessage("You » $targetSuffix${target.name}&r&#1D91FF:".blue() + " ".white() + message.noTranslate())
        player.playSound(player, Sound.BLOCK_NOTE_BLOCK_BELL, 1.0f, 1.0f)

        target.sendMessage("$suffix${player.name}&r&#1D91FF » You:".blue() + " ".white() + message.noTranslate())
        target.playSound(target, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f)

        for (recipient in Bukkit.getOnlinePlayers()) {
            if (recipient.hasPermission(Perm.PM_BYPASS)) {
                val user = UserManager.get(recipient)
                if (user != null && recipient != player && user.getSettingOrDefault(SocialSpySetting())) {
                    recipient.sendMessage("[SocialSpy] ".blue() + "&f${suffix}${player.name} &cb\uD83E\uDC1A &f${targetSuffix}${target.name}&f: ".translate() + message.noTranslate())
                }
            }
        }

        if (SporeCore.instance.coreConfig.logs.privateMessages) {
            LogsService.addLog(
                player.uuidStr(),
                "to ${target.name}: ${message.noTranslate()}",
                LogType.PRIVATE_MESSAGE
            )

            LogsService.addLog(
                target.uuidStr(),
                "from ${player.name}: ${message.noTranslate()}",
                LogType.PRIVATE_MESSAGE
            )
        }

    }
}
