package me.clearedSpore.sporeCore.commands

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.*
import me.clearedSpore.sporeAPI.util.CC.red
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.Cooldown
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeAPI.util.Message.sendSuccessMessage
import me.clearedSpore.sporeAPI.util.time.TimeUtil
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.extension.PlayerExtension.hasJoinedBefore
import me.clearedSpore.sporeCore.extension.PlayerExtension.safeUuid
import me.clearedSpore.sporeCore.extension.PlayerExtension.safeUuidStr
import me.clearedSpore.sporeCore.extension.PlayerExtension.userJoinFail
import me.clearedSpore.sporeCore.extension.PlayerExtension.uuid
import me.clearedSpore.sporeCore.features.reports.ReportService
import me.clearedSpore.sporeCore.features.reports.`object`.Report
import me.clearedSpore.sporeCore.menu.reports.list.ReportListMenu
import me.clearedSpore.sporeCore.menu.reports.report.ReportTypeMenu
import me.clearedSpore.sporeCore.user.UserManager
import me.clearedSpore.sporeCore.util.Perm
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.dizitart.no2.filters.FluentFilter.where
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission

class ReportCommand : SporeCommand() {

    @Command("report [player]")
    @Command("reports [player]")
    fun onReport(player: Player, @Argument("player", suggestions = "players") targetName: String?) {
        if (targetName == null && player.hasPermission(Perm.REPORT_STAFF)) {
            ReportListMenu(player).open(player)
        } else if(targetName != null) {
            val target = Bukkit.getOfflinePlayer(targetName)

            if(target.safeUuid() == player.safeUuid()){
                player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You cannot report yourself!")
                return
            }

            if (Cooldown.isOnCooldown("report", player.uuid())) {
                val timeLeft = TimeUtil.formatDuration(Cooldown.getTimeLeft("report", player.uuid()))
                player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Please wait $timeLeft seconds before doing this again!")
                return
            }

            if (!target.hasJoinedBefore()) {
                player.userJoinFail()
                return
            }

            val remaining = ReportService.checkSameTargetCooldown(
                player.uniqueId,
                target.uniqueId
            )

            if (remaining != null) {
                val time = TimeUtil.formatDuration(remaining, TimeUtil.TimeUnitStyle.SHORT, 2)
                player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You must wait $time before reporting this player again!")
                return
            }

            ReportTypeMenu(target).open(player)
        }
    }

    @Command("report cleanup")
    @Command("reports cleanup")
    @Permission(Perm.REPORT_ADMIN)
    fun onCleanup(sender: CommandSender) {
        ReportService.cleanupReports()
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSuccessfully cleaned up all reports!")
    }

    @Command("report evidence <id>")
    @Permission(Perm.REPORT_STAFF)
    fun onEvidence(sender: CommandSender, @Argument("id") reportID: String) {
        val reportDoc = ReportService.reportCollection.find(where("id").eq(reportID)).firstOrNull() ?: run {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Failed to find report!")
            return
        }

        val report = Report.fromDocument(reportDoc) ?: run {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Failed to parse report!")
            return
        }


        sender.sendMessage("&6============= &lReport Evidence&6 =============".translate())
        sender.sendMessage("&lBe careful: don’t click on suspicious links!".red())
        sender.sendMessage("&f".translate())
        sender.sendMessage(report.evidence.toString())
        sender.sendMessage("&f".translate())
        sender.sendMessage("&6==========================================".translate())
        
    }
}