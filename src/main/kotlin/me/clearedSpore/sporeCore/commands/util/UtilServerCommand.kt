package me.clearedSpore.sporeCore.commands.util

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.CommandAlias
import co.aikar.commands.annotation.CommandPermission
import co.aikar.commands.annotation.Subcommand
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.green
import me.clearedSpore.sporeAPI.util.CC.white
import me.clearedSpore.sporeAPI.util.Message.sendSuccessMessage
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeAPI.annotation.RegisterCommand
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeCore.util.Perm
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission
import java.lang.management.ManagementFactory
import java.lang.management.RuntimeMXBean
import java.text.DecimalFormat
import kotlin.math.min

@RegisterCommand
class UtilServerCommand : SporeCommand() {

    @Command("util server players")
    @Permission(Perm.UTIL_SERVER)
    fun players(sender: CommandSender) {
        val online = Bukkit.getOnlinePlayers().size
        val max = Bukkit.getMaxPlayers()
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fOnline players: &f$online&7/&f$max")
    }

    @Command("util server memory")
    @Permission(Perm.UTIL_SERVER)
    fun memory(sender: CommandSender) {
        val runtime = Runtime.getRuntime()
        val used = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024
        val max = runtime.maxMemory() / 1024 / 1024
        val free = runtime.freeMemory() / 1024 / 1024
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), 
            "Memory usage: " +
                    "Used: ".white() + "${used}MB".green() +
                    " &7| " + "Free: ".white() + "${free}MB".green() +
                    " &7| " + "Max: ".white() + "${max}MB".green()
        )

    }

    @Command("util server tps")
    @Permission(Perm.UTIL_SERVER)
    fun tps(sender: CommandSender) {

        val tps = try {
            round1(min(20.0, SporeCore.instance.server.tps[0]))
        } catch (ex: Exception) {
            20.0
        }

        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), 
            "Server TPS: $tps"
        )
    }

    private fun round1(value: Double): Double {
        return kotlin.math.round(value * 10.0) / 10.0
    }

    @Command("util server version")
    @Permission(Perm.UTIL_SERVER)
    fun version(sender: CommandSender) {
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), 
            "Server version: ".white() + Bukkit.getVersion().blue() +
                    " &7| " +
                    "Bukkit version: ".white() + Bukkit.getBukkitVersion().blue()
        )

    }

    @Command("util server uptime")
    @Permission(Perm.UTIL_SERVER)
    fun uptime(sender: CommandSender) {
        val runtime: RuntimeMXBean = ManagementFactory.getRuntimeMXBean()
        val uptimeMillis = runtime.uptime
        val uptimeSeconds = uptimeMillis / 1000 % 60
        val uptimeMinutes = uptimeMillis / (1000 * 60) % 60
        val uptimeHours = uptimeMillis / (1000 * 60 * 60) % 24
        val uptimeDays = uptimeMillis / (1000 * 60 * 60 * 24)
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fServer uptime: &f${uptimeDays}d ${uptimeHours}h ${uptimeMinutes}m ${uptimeSeconds}s")
    }

}
