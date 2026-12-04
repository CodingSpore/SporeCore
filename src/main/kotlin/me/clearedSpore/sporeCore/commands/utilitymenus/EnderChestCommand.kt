package me.clearedSpore.sporeCore.commands.utilitymenus

import me.clearedSpore.sporeAPI.command.SporeCommand
import me.clearedSpore.sporeCore.util.Perm
import org.bukkit.entity.Player
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission

class EnderChestCommand : SporeCommand() {
    @Command("enderchest")
    @Command("ec")
    @Command("echest")
    @Permission(Perm.ENDERCHEST)
    fun onEnderChest(player: Player) {
        player.openInventory(player.enderChest)
    }
}