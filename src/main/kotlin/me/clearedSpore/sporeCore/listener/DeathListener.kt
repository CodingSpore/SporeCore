package me.clearedSpore.sporeCore.listener

import me.clearedSpore.sporeAPI.exception.LoggedException
import me.clearedSpore.sporeAPI.task.Tasks
import me.clearedSpore.sporeAPI.util.Logger
import me.clearedSpore.sporeAPI.util.StringUtil.firstPart
import me.clearedSpore.sporeAPI.util.StringUtil.hasFlag
import me.clearedSpore.sporeAPI.util.Webhook
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeAPI.annotation.RegisterListener
import me.clearedSpore.sporeCore.CoreConfig
import me.clearedSpore.sporeCore.DatabaseManager
import me.clearedSpore.sporeCore.features.discord.DiscordService
import me.clearedSpore.sporeCore.inventory.InventoryManager
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.PlayerRespawnEvent

@RegisterListener
class DeathListener : Listener {

    @EventHandler(priority = EventPriority.LOWEST)
    fun onDeath(event: PlayerDeathEvent) {
        val player = event.player
        val config = SporeCore.instance.coreConfig
        val deathMessage = event.deathMessage


        if (config.discord.deathMessages && config.discord.chat.isNotEmpty()) {
            val embed = Webhook.Embed()
                .setColor(0x00FF00)
                .setDescription("**${deathMessage}**")

            val webhook = Webhook(config.discord.chat)
                .setProfileURL(DiscordService.getAvatarURL(player.uniqueId))
                .setUsername(player.name)
                .addEmbed(embed)
            Tasks.runAsync {
                try {
                    webhook.send(debug = SporeCore.instance.coreConfig.general.debug)
                } catch (ex: Exception) {
                    throw LoggedException(
                        userMessage = "Failed to send message to Discord.",
                        internalMessage = "Failed to send message to Discord",
                        channel = LoggedException.Channel.GENERAL,
                        developerOnly = false,
                        cause = ex
                    ).also { it.log() }
                }
            }
        }
        if (config.features.invRollback) {
            val config = config.inventories.storeReasons

            if (!config.death) return
            if (player.hasMetadata("NPC")) return

            val reason: String?

            val killer = player.killer
            if (killer != null) {
                reason = "Killed by ${killer.name}"
            } else {
                val cause = player.lastDamageCause
                reason = if (cause == null) {
                    "Died"
                } else {
                    when (cause.cause) {
                        EntityDamageEvent.DamageCause.FALL -> "Fell from a high place"
                        EntityDamageEvent.DamageCause.FIRE,
                        EntityDamageEvent.DamageCause.FIRE_TICK -> "Burned to death"

                        EntityDamageEvent.DamageCause.LAVA -> "Burned in lava"
                        EntityDamageEvent.DamageCause.DROWNING -> "Drowned"
                        EntityDamageEvent.DamageCause.SUFFOCATION -> "Suffocated in a wall"
                        EntityDamageEvent.DamageCause.VOID -> "Fell into the void"
                        EntityDamageEvent.DamageCause.LIGHTNING -> "Struck by lightning"
                        EntityDamageEvent.DamageCause.STARVATION -> "Starved to death"
                        EntityDamageEvent.DamageCause.POISON -> "Poisoned"
                        EntityDamageEvent.DamageCause.MAGIC -> "Killed by magic"
                        EntityDamageEvent.DamageCause.THORNS -> "Killed by thorns"
                        EntityDamageEvent.DamageCause.WITHER -> "Withered away"
                        EntityDamageEvent.DamageCause.ENTITY_ATTACK -> "Killed by an entity"
                        EntityDamageEvent.DamageCause.ENTITY_EXPLOSION,
                        EntityDamageEvent.DamageCause.BLOCK_EXPLOSION -> "Killed by an explosion"

                        EntityDamageEvent.DamageCause.PROJECTILE -> "Killed by a projectile"
                        EntityDamageEvent.DamageCause.CUSTOM -> "Died"
                        EntityDamageEvent.DamageCause.FLY_INTO_WALL -> "Flew into a wall"
                        EntityDamageEvent.DamageCause.HOT_FLOOR -> "Burned on magma"
                        EntityDamageEvent.DamageCause.CRAMMING -> "Died from cramming"
                        EntityDamageEvent.DamageCause.DRAGON_BREATH -> "Killed by dragon breath"
                        EntityDamageEvent.DamageCause.DRYOUT -> "Dried out"
                        EntityDamageEvent.DamageCause.FREEZE -> "Froze to death"
                        EntityDamageEvent.DamageCause.FALLING_BLOCK -> "Killed by a falling block"
                        EntityDamageEvent.DamageCause.MELTING -> "Melted"
                        else -> "Died"
                    }
                }
            }

            InventoryManager.addPlayerInventory(player, reason)
        } else { return }
    }

    @EventHandler
    fun onRespawn(event: PlayerRespawnEvent) {
        val player = event.player
        val config = SporeCore.instance.coreConfig
        val serverData = DatabaseManager.getServerData()

        if (serverData.spawn != null) {
            player.teleportAsync(serverData.spawn!!)
        }

        val kitService = if (config.features.kits) SporeCore.instance.kitService else return

        if (config.kits.deathKit.isNotEmpty()) {
            val kitName = config.kits.deathKit.firstPart()
            val shouldClear = config.kits.deathKit.hasFlag("clear")
            val kits = kitService.getAllKits()

            val kit = kits.find { it.name.equals(kitName, ignoreCase = true) }

            if (kit == null) {
                Logger.error("Failed to give death kit to ${player.name}")
                return
            }

            if (shouldClear) {
                player.inventory.clear()
            }

            kitService.giveKit(player, kitName)
        }
    }
}