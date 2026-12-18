package me.clearedSpore.sporeCore.commands

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.*
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.legacyToMiniMessage
import me.clearedSpore.sporeAPI.util.CC.red
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.Logger
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeAPI.util.Message.sendSuccessMessage
import me.clearedSpore.sporeAPI.util.log
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.acf.targets.`object`.TargetPlayers
import me.clearedSpore.sporeCore.features.chat.channel.ChatChannelService.chatService
import me.clearedSpore.sporeCore.features.kit.KitService
import me.clearedSpore.sporeCore.menu.kits.KitsMenu
import me.clearedSpore.sporeCore.menu.util.confirm.ConfirmMenu
import me.clearedSpore.sporeCore.util.Perm
import org.bukkit.Material
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission

@CommandPermission(Perm.KITS)
class KitCommand : SporeCommand() {

    @Dependency
    lateinit var kitService: KitService

    @Command("kit [kit]")
    @Command("kits [kit]")
    @Permission(Perm.KITS)
    fun kit(player: Player, @Argument("kit", suggestions = "kits") name: String?) {
        val kits = kitService.getAllKits()

        if (name.isNullOrEmpty()) {
            KitsMenu(player).open(player)
            return
        }

        val kit = kits.find { it.name.equals(name, ignoreCase = true) }

        if (kit == null) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "There was no kit found with that name!")
            return
        }

        if (kit.permission != null && !player.hasPermission(kit.permission)) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You don't have permission to use this kit!")
            return
        }

        kitService.giveKit(player, name)
    }

    @Command("kit givekit <kit> <player>")
    @Permission(Perm.KIT_ADMIN)
    fun onGiveKit(
        player: Player,
        @Argument("kit", suggestions = "kits") kitName: String,
        @Argument("player", suggestions = "players") target: Player
    ) {
        val kit = kitService.getAllKits()
            .find { it.name.equals(kitName, ignoreCase = true) }

        if (kit == null) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "There was no kit found with that name!")
            return
        }

        if (kit.permission != null && !player.hasPermission(kit.permission)) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You don't have permission to use this kit!")
            return
        }

        if (!target.isOnline) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "That player is not online!")
            return
        }

        kitService.giveKit(target, kitName)
        player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fYou gave kit ${kit.name} to ${target}!")
        target.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fYou received kit ${kit.name}!")
    }


    @Command("kit create <name> [permission]")
    @Command("kits create <name> [permission]")
    @Permission(Perm.KIT_ADMIN)
    fun createKit(player: Player, @Argument("name") name: String, @Argument("permission") permission: String?) {
        var suffix = chatService?.getPlayerSuffix(player)?.legacyToMiniMessage() ?: ""
        val kits = kitService.getAllKits()
        val kit = kits.find { it.name.equals(name, ignoreCase = true) }

        if (kit != null) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "There is already a kit with that name!")
            return
        }

        kitService.createKit(name, player, permission)
        player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fYou have successfully created a new kit called '$name'")
        Logger.log(SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(), suffix, player, Perm.LOG, "created a new kit called '$name'", SporeCore.instance.coreConfig.general.senderReceiveStaffLogs)
    }

    @Command("kits delete <kit>")
    @Permission(Perm.KIT_ADMIN)
    fun deleteKit(player: Player, @Argument("kit", suggestions = "kits") name: String) {
        var suffix = chatService?.getPlayerSuffix(player)?.legacyToMiniMessage() ?: ""
        val kit = kitService.getAllKits().find { it.name.equals(name, ignoreCase = true) }

        if (kit != null) {
            ConfirmMenu(player) {
                kitService.deleteKit(name)
                player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fKit '$name' has been deleted.")
            }.open(player)
        } else {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "No kit found with the name '$name'.")
        }

        Logger.log(SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(), suffix, player, Perm.LOG, "deleted a kit called '$name'", SporeCore.instance.coreConfig.general.senderReceiveStaffLogs)
    }

    @Command("kit setpermission <kit> [permission]")
    @Command("kits setpermission <kit> [permission]")
    @Permission(Perm.KIT_ADMIN)
    fun permission(
        player: Player,
        @Argument("kit", suggestions = "kits") name: String,
        @Argument("permission") permission: String?
    ) {
        val kit = kitService.getAllKits().find { it.name.equals(name, ignoreCase = true) }

        if (kit == null) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "No kit found with the name '$name'.")
            return
        }

        if (permission == null) {
            kitService.deletePermission(name)
            player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fCleared permission for kit '$name'.")
            return
        }
        kitService.setPermission(name, permission)
        player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSet permission for kit '$name' to '$permission'.")
    }

    @Command("kit setdisplayitem <kit> [displayitem]")
    @Permission(Perm.KIT_ADMIN)
    fun onSetDisplayItem(
        player: Player,
        @Argument("kit", suggestions = "kits") name: String,
        @Argument("displayitem", suggestions = "materials") materialStr: String?
    ) {
        val kit = kitService.getAllKits().find { it.name.equals(name, ignoreCase = true) }

        if (kit == null) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "No kit found with the name '$name'.")
            return
        }

        val material: Material = if (!materialStr.isNullOrEmpty()) {
            try {
                Material.valueOf(materialStr.uppercase())
            } catch (e: IllegalArgumentException) {
                player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Invalid material: '$materialStr'.")
                return
            }
        } else {
            val itemInHand = player.inventory.itemInMainHand
            if (itemInHand == null || itemInHand.type.isAir) {
                player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You must either specify a material or hold an item in your hand.")
                return
            }
            itemInHand.type
        }

        kitService.setDisplayItem(name, material)
        player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSet display item for kit '$name' to ${material.name.lowercase()}.")
    }

    @Command("kit setcooldown <kit> [time]")
    @Permission(Perm.KIT_ADMIN)
    fun onSetCooldown(
        player: Player,
        @Argument("kit", suggestions = "kits") name: String,
        @Argument("time", suggestions = "time") time: String?) {
        val kit = kitService.getAllKits().find { it.name.equals(name, ignoreCase = true) }
        var suffix = chatService?.getPlayerSuffix(player)?.legacyToMiniMessage() ?: ""

        if (kit == null) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "No kit found with the name '$name'.")
            return
        }

        if (time == null) {
            kitService.setCooldown(name, null)
        }

        try {
            kitService.setCooldown(name, time)
            player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSet cooldown for kit '$name' to $time.")
            Logger.log(SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(), suffix, player, Perm.LOG, "set the kit cooldown for kit: '$name'. To $time", SporeCore.instance.coreConfig.general.senderReceiveStaffLogs)
        } catch (e: Exception) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Invalid time format! Use formats like 10s, 5m, 2h, or 1d.")
        }
    }

    @Command("kit setitems <kit>")
    @Permission(Perm.KIT_ADMIN)
    fun onSetKitItems(player: Player, @Argument("kit", suggestions = "kits") name: String) {
        var suffix = chatService?.getPlayerSuffix(player)?.legacyToMiniMessage() ?: ""
        val kit = kitService.getAllKits().find { it.name.equals(name, ignoreCase = true) }

        if (kit == null) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "No kit found with the name '$name'.")
            return
        }

        kitService.setKitItems(name, player)
        player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fYou have updated the items for kit '$name'.")
        Logger.log(SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(), suffix, player, Perm.LOG, "updated the kit items for the kit '$name'", SporeCore.instance.coreConfig.general.senderReceiveStaffLogs)
    }

    @Command("kits reload")
    @Permission(Perm.ADMIN)
    fun reload(sender: CommandSender) {
        try {
            kitService.reloadKits()
            sender.sendMessage("You have reloaded all kits.".blue())
            Logger.info("Kits reloaded by ${sender.name}")
        } catch (ex: Exception) {
            sender.sendMessage("Failed to reload kits: ${ex.message}".red())
            ex.printStackTrace()
        }
    }
}
