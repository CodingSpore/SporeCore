package me.clearedSpore.sporeCore.commands.util

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.*
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.white
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeAPI.util.Message.sendSuccessMessage
import me.clearedSpore.sporeAPI.annotation.RegisterCommand
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.util.Perm
import me.clearedSpore.sporeCore.util.button.TextButton
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission

@CommandAlias("util")
@CommandPermission(Perm.UTIL_COMMAND)
@RegisterCommand
class UtilWorldCommand : SporeCommand() {

    @Command("util world name <world>")
    @Permission(Perm.UTIL_WORLD)
    fun worldName(sender: CommandSender, @Argument("world", suggestions = "worlds") worldName: String? = null) {
        val world = if (worldName != null) Bukkit.getWorld(worldName) else (sender as? Player)?.world

        if (world == null) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "World not found!")
            return
        }

        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fWorld name: &f${world.name}")
        val button = TextButton("[Copy]".blue())
            .copyToClipboard(world.name)
            .hoverEvent("Click to copy!")
            .onClick {
                sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSuccessfully copied!")
            }
            .build(sender)
        if (sender is Player) {
            sender.sendMessage(button)
        }

    }

    @Command("util world getspawn <world>")
    @Permission(Perm.UTIL_WORLD)
    fun getSpawn(sender: CommandSender, @Argument("world", suggestions = "worlds") worldName: String? = null) {
        val world = if (worldName != null) Bukkit.getWorld(worldName) else (sender as? Player)?.world

        if (world == null) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "World not found!")
            return
        }

        val loc = world.spawnLocation
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSpawn of ${world.name}: x=${loc.blockX} y=${loc.blockY} z=${loc.blockZ}")
        val copyString = "${loc.blockX}, ${loc.blockY}, ${loc.blockZ}, ${loc.world?.name ?: "world"}"
        val button = TextButton("[Copy]".blue())
            .copyToClipboard(copyString)
            .hoverEvent("Click to copy!")
            .onClick {
                sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSuccessfully copied!")
            }
            .build(sender)
        if (sender is Player) {
            sender.sendMessage(button)
        }
    }
/*
    @Subcommand("util world setspawn")
    @CommandPermission(Perm.UTIL_WORLD)
    @CommandCompletion("@nothing @nothing @nothing @worlds")
    fun setSpawn(
        sender: CommandSender,
        @Name("x") x: Int,
        @Name("y") y: Int,
        @Name("z") z: Int,
        @Optional @Name("world") worldName: String? = null
    ) {
        val world = if (worldName != null) Bukkit.getWorld(worldName) else (sender as? Player)?.world

        if (world == null) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "World not found!")
            return
        }

        world.spawnLocation = Location(world, x.toDouble(), y.toDouble(), z.toDouble())
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSet spawn of ${world.name} to x=$x y=$y z=$z")
    }


    @Command("util world weather")
    @CommandPermission(Perm.UTIL_WORLD)
    @CommandCompletion("@worlds")
    fun setWeather(
        sender: CommandSender,
        @Name("type") weatherType: String,
        @Optional @Name("world") worldName: String? = null
    ) {
        val world = if (worldName != null) Bukkit.getWorld(worldName) else (sender as? Player)?.world

        if (world == null) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "World not found!")
            return
        }

        when (weatherType.lowercase()) {
            "clear" -> world.setStorm(false)
            "rain" -> world.setStorm(true)
            "thunder" -> {
                world.isThundering = true; world.setStorm(true)
            }

            else -> {
                sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Invalid weather type! Use clear, rain, or thunder.")
                return
            }
        }
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSet weather in ${world.name} to $weatherType")
    }


    @Subcommand("world time")
    @CommandPermission(Perm.UTIL_WORLD)
    @CommandCompletion("@nothing @worlds")
    fun setTime(sender: CommandSender, @Name("time") time: Long, @Optional @Name("world") worldName: String? = null) {
        val world = if (worldName != null) Bukkit.getWorld(worldName) else (sender as? Player)?.world

        if (world == null) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "World not found!")
            return
        }

        world.time = time
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSet time in ${world.name} to $time")
    }

    @Subcommand("world day")
    @CommandPermission(Perm.UTIL_WORLD)
    @CommandCompletion("@worlds")
    fun setDay(sender: CommandSender, @Optional @Name("world") worldName: String? = null) {
        val world = if (worldName != null) Bukkit.getWorld(worldName) else (sender as? Player)?.world

        if (world == null) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "World not found!")
            return
        }

        world.time = 1000
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSet ${world.name} to day")
    }

    @Subcommand("world night")
    @CommandPermission(Perm.UTIL_WORLD)
    @CommandCompletion("@worlds")
    fun setNight(sender: CommandSender, @Optional @Name("world") worldName: String? = null) {
        val world = if (worldName != null) Bukkit.getWorld(worldName) else (sender as? Player)?.world

        if (world == null) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "World not found!")
            return
        }

        world.time = 13000
        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSet ${world.name} to night")
    }

 */

    @Command("util world list")
    @Permission(Perm.UTIL_WORLD)
    fun listWorlds(sender: CommandSender) {
        val worlds = Bukkit.getWorlds()

        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fLoaded worlds:")
        worlds.forEach { world ->
            sender.sendMessage("- ".blue() + " ${world.name}".white())
        }

    }

    @Command("util world info <world>")
    @Permission(Perm.UTIL_WORLD)
    fun worldInfo(sender: CommandSender, @Argument("world", suggestions = "worlds") worldName: String? = null) {
        val world = if (worldName != null) Bukkit.getWorld(worldName) else (sender as? Player)?.world

        if (world == null) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "World not found!")
            return
        }

        sender.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), 
            "World info for ${world.name}: \nSeed=${world.seed} \nEnvironment=${world.environment} \nPlayers=${world.players.size}"
        )
    }

}
