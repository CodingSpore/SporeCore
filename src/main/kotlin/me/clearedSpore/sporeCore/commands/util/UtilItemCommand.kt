package me.clearedSpore.sporeCore.commands.util

import co.aikar.commands.annotation.CommandAlias
import co.aikar.commands.annotation.CommandPermission
import co.aikar.commands.annotation.Name
import co.aikar.commands.annotation.Subcommand
import com.google.gson.Gson
import me.clearedSpore.sporeAPI.annotation.RegisterCommand
import me.clearedSpore.sporeAPI.command.SporeCommand
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.red
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.ItemUtil
import me.clearedSpore.sporeAPI.util.ItemUtil.itemStackFromBase64
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeAPI.util.Message.sendSuccessMessage
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.util.Perm
import me.clearedSpore.sporeCore.util.button.TextButton
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission

@RegisterCommand
class UtilItemCommand : SporeCommand() {

    @Command("util item toBase64")
    @Permission(Perm.UTIL_ITEM)
    fun onToBase64(player: Player) {
        val item = player.itemInHand

        if (item.type == Material.AIR) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You must be holding an item!".red())
            return
        }

        val base64 = ItemUtil.itemStackToBase64(item)

        if (base64 == null) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Failed to load item from Base64!")
            return
        }

        val button = TextButton("[Click to copy]".blue())
            .copyToClipboard(base64)
            .hoverEvent("Click to copy")
            .build(player)


        player.sendMessage(button)
    }

    @Command("util item fromBase64 <string>")
    @Permission(Perm.UTIL_ITEM)
    fun fromBase64(player: Player, @Argument("string") base64: String) {
        try {
            val item = ItemUtil.itemStackFromBase64(base64)

            if (item == null) {
                player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Failed to load item from Base64!")
                return
            }

            player.inventory.addItem(item)
            player.sendMessage("Item loaded!")
        } catch (ex: Exception) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Invalid Base64 data.")
        }
    }


    @Command("util item toNBT")
    @Permission(Perm.UTIL_ITEM)
    fun onNBT(player: Player) {
        val item = player.itemInHand
        if (item.type == Material.AIR) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You must be holding an item!")
            return
        }

        val nbt = ItemUtil.itemToNBTString(item)
        val button = TextButton("[Click to copy]")
            .copyToClipboard(nbt)
            .hoverEvent("Copy NBT")
            .build(player)

        player.sendMessage("Item NBT:")
        player.sendMessage(button)
    }

    @Command("util item hash")
    @Permission(Perm.UTIL_ITEM)
    fun onHash(player: Player) {
        val item = player.itemInHand

        if (item.type == Material.AIR) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You must be holding an item!")
            return
        }

        val hash = ItemUtil.hash(item)
        player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fItem hash: $hash".blue())
        val button = TextButton("[Copy]".blue())
            .copyToClipboard(hash)
            .hoverEvent("Click to copy!")
            .build(player)
        player.sendMessage(button)
    }

    @Command("util item addNBT <key> <value>")
    @CommandPermission(Perm.UTIL_ITEM)
    fun onNBTAdd(player: Player, @Argument("key") key: String, @Argument("value") value: String) {
        val item = player.itemInHand

        if (item.type == Material.AIR) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You must be holding an item!")
            return
        }

        try {
            val updatedItem = ItemUtil.addNBTTag(SporeCore.instance, item, key, value)
            player.inventory.setItemInMainHand(updatedItem)
            player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fSuccessfully added NBT tag!".blue())
        } catch (e: Exception) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Failed to apply NBT tag!")
        }
    }

    @Command("util item hasNBT <key>")
    @Permission(Perm.UTIL_ITEM)
    fun onHasNBT(player: Player, @Argument("key") key: String) {
        val item = player.itemInHand

        if (item.type == Material.AIR) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You must be holding an item!")
            return
        }

        val hasTag = ItemUtil.hasNBTTag(SporeCore.instance, item, key)
        if (hasTag) {
            val value = ItemUtil.getNBTTag(SporeCore.instance, item, key) ?: "null"
            player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fItem has NBT tag '$key' with value '$value'")
        } else {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Item does not have NBT tag '$key'")
        }
    }

    @Command("item fromNBT <nbt>")
    @Permission(Perm.UTIL_ITEM)
    fun fromNBT(player: Player, @Argument("nbt") nbtString: String) {
        try {
            val item = ItemUtil.itemStackFromBase64(nbtString)

            if (item == null || item.type == Material.AIR) {
                player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Failed to load item from NBT!")
                return
            }

            player.inventory.addItem(item)
            player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fItem loaded successfully from NBT!".blue())
        } catch (ex: Exception) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Invalid NBT data provided!")
        }
    }

    fun itemStackFromBase64OrNull(data: String): ItemStack? = try {
        itemStackFromBase64(data)
    } catch (e: Exception) {
        null
    }


    @Command("util item clearNBT")
    @Permission(Perm.UTIL_ITEM)
    fun onClearNBT(player: Player) {
        val item = player.itemInHand

        if (item.type == Material.AIR) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You must be holding an item!")
            return
        }

        val meta = item.itemMeta ?: return
        meta.persistentDataContainer.keys.forEach { meta.persistentDataContainer.remove(it) }
        player.itemInHand.itemMeta = meta
        player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fCleared all NBT tags from the item.")
    }

    @Command("util item listNBT")
    @Permission(Perm.UTIL_ITEM)
    fun onListNBT(player: Player) {
        val item = player.itemInHand
        if (item.type == Material.AIR) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You must be holding an item!")
            return
        }
        val meta = item.itemMeta ?: return
        val keys = meta.persistentDataContainer.keys
        if (keys.isEmpty()) player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "No NBT tags found.")
        else {
            player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fNBT tags: " + keys.joinToString(", ") { it.key })
        }
    }

    @Command("util item toJson")
    @Permission(Perm.UTIL_ITEM)
    fun onToJson(player: Player) {
        val item = player.itemInHand

        if (item == null || item.type == Material.AIR) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "You must be holding an item!")
            return
        }

        val serialized = item.serialize().mapValues { (_, v) ->
            if (v is java.util.Optional<*>) v.orElse(null) else v
        }
        val json = Gson().toJson(serialized)
        player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fItem JSON: $json")
        val button = TextButton("[Copy]".blue())
            .copyToClipboard(json)
            .hoverEvent("Click to copy!")
            .build(player)
        player.sendMessage(button)
    }


}