package me.clearedSpore.sporeCore.commands

import co.aikar.commands.CommandHelp
import co.aikar.commands.annotation.*
import co.aikar.commands.annotation.Optional
import de.exlll.configlib.ConfigurationException
import de.exlll.configlib.YamlConfigurations
import me.clearedSpore.sporeAPI.Extension.uuid
import me.clearedSpore.sporeAPI.annotation.RegisterCommand
import me.clearedSpore.sporeAPI.command.SporeCommand
import me.clearedSpore.sporeAPI.exception.LoggedException
import me.clearedSpore.sporeAPI.task.Tasks
import me.clearedSpore.sporeAPI.util.CC.blue
import me.clearedSpore.sporeAPI.util.CC.gray
import me.clearedSpore.sporeAPI.util.CC.green
import me.clearedSpore.sporeAPI.util.CC.legacyToMiniMessage
import me.clearedSpore.sporeAPI.util.CC.red
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.CC.white
import me.clearedSpore.sporeAPI.util.Cooldown
import me.clearedSpore.sporeAPI.util.Logger
import me.clearedSpore.sporeAPI.util.Message
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeAPI.util.Message.sendSuccessMessage
import me.clearedSpore.sporeAPI.util.Webhook
import me.clearedSpore.sporeAPI.util.log
import me.clearedSpore.sporeAPI.util.time.TimeUtil
import me.clearedSpore.sporeCore.CoreConfig
import me.clearedSpore.sporeCore.Database
import me.clearedSpore.sporeCore.DatabaseManager
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.SporeCore.Companion.version
import me.clearedSpore.sporeCore.Version
import me.clearedSpore.sporeCore.extension.PlayerExtension.userFail
import me.clearedSpore.sporeCore.extension.PlayerExtension.userJoinFail
import me.clearedSpore.sporeCore.features.chat.channel.ChatChannelService.chatService
import me.clearedSpore.sporeCore.features.currency.CurrencySystemService
import me.clearedSpore.sporeCore.features.currency.`object`.CreditAction
import me.clearedSpore.sporeCore.features.currency.`object`.CreditLog
import me.clearedSpore.sporeCore.features.currency.`object`.PackagePurchase
import me.clearedSpore.sporeCore.features.discord.DiscordService
import me.clearedSpore.sporeCore.features.discord.`object`.DiscordLinks
import me.clearedSpore.sporeCore.features.eco.EconomyService
import me.clearedSpore.sporeCore.features.logs.LogsService.cleanupLogs
import me.clearedSpore.sporeCore.features.mode.ModeService
import me.clearedSpore.sporeCore.features.punishment.PunishmentService
import me.clearedSpore.sporeCore.features.punishment.`object`.PunishmentType
import me.clearedSpore.sporeCore.features.stats.StatService
import me.clearedSpore.sporeCore.inventory.InventoryManager
import me.clearedSpore.sporeCore.menu.rollback.StaffRollbackPreviewMenu
import me.clearedSpore.sporeCore.user.User
import me.clearedSpore.sporeCore.user.UserManager
import me.clearedSpore.sporeCore.util.Perm
import me.clearedSpore.sporeCore.util.Util.niceName
import me.clearedSpore.sporeCore.util.Util.noTranslate
import me.clearedSpore.sporeCore.util.button.CallbackRegistry
import me.clearedSpore.sporeCore.util.button.TextButton
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.command.ConsoleCommandSender
import org.bukkit.entity.Player
import org.dizitart.no2.filters.FluentFilter
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.Permission
import java.awt.Color
import java.io.File
import java.util.*
import java.util.concurrent.CompletableFuture
import kotlin.random.Random

@RegisterCommand
class CoreCommand : SporeCommand() {

    private val startTime = System.currentTimeMillis()

    @Command("core help")
    @Command("sporecore help")
    fun onHelp(help: CommandHelp) {
        help.showHelp()
    }

    @Command("core reload")
    @Command("sporecore reload")
    @Permission(Perm.ADMIN)
    fun onReload(sender: CommandSender) {
        val plugin = SporeCore.instance
        val config = plugin.coreConfig
        sender.sendMessage("Reloading SporeCore asynchronously...".blue())
        var suffix = if (sender is Player) chatService?.getPlayerSuffix(sender)?.legacyToMiniMessage() ?: "" else ""

        val startTime = System.currentTimeMillis()
        Logger.initialize(config.general.prefix)
        Message.init(true)
        reloadConfig(plugin, sender)
            .thenCompose { reloadEconomy() }
            .thenCompose { reloadWarps(plugin) }
            .thenCompose { reloadKits(plugin) }
            .thenCompose { reloadDatabase() }
            .thenRun {
                if (config.features.currency.enabled) {
                    CurrencySystemService.reload()
                }

                if (config.features.punishments) {
                    PunishmentService.load()
                }

                if (config.features.modes) {
                    ModeService.initialize()
                }

                if (config.discord.enabled && DiscordService.initialized) {
                    DiscordService.reload()
                }

                Cooldown.updateCooldownDuration("report", config.reports.reportCooldown)
                val duration = System.currentTimeMillis() - startTime
                sender.sendMessage("Reload complete. Took ${duration}ms.".blue())
                plugin.logStartupBanner()
                Logger.info("SporeCore reloaded in ${duration}ms, by ${sender.name}.")
                Logger.log(SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(), suffix, sender, Perm.ADMIN_LOG, "reloaded the plugin", SporeCore.instance.coreConfig.general.senderReceiveStaffLogs)
            }

            .exceptionally { ex ->
                sender.sendMessage("Reload failed: ${ex.message}".red())
                Logger.error("Reload error: ${ex.message}")
                ex.printStackTrace()
                null
            }
    }


    private fun reloadConfig(plugin: SporeCore, sender: CommandSender): CompletableFuture<Void> {
        return CompletableFuture.runAsync {
            Logger.info("Reloading config...")
            try {
                val configFile = File(plugin.dataFolder, "config.yml").toPath()
                plugin.coreConfig = YamlConfigurations.update(configFile, CoreConfig::class.java)
                Logger.initialize(plugin.coreConfig.general.prefix)
                Logger.info("Config reloaded successfully.")

                sender.sendMessage("Config reloaded successfully!".blue())
            } catch (ex: ConfigurationException) {
                val shortMessage = ex.message?.lineSequence()?.firstOrNull() ?: "Invalid configuration!"
                sender.sendMessage("Failed to reload config: $shortMessage".red())

                Logger.error("Failed to reload config.yml!")
                Logger.error("Reason: $shortMessage")
                ex.printStackTrace()
            }
        }
    }


    private fun reloadEconomy(): CompletableFuture<Void> {
        return CompletableFuture.runAsync {
            Logger.info("Reloading Vault economy...")
            try {
                EconomyService.reloadAsync()
            } catch (ex: Exception) {
                Logger.error("Failed to reload EconomyService: ${ex.message}")
                ex.printStackTrace()
            }
        }
    }


    private fun reloadWarps(plugin: SporeCore): CompletableFuture<Void> {
        return CompletableFuture.runAsync {
            if (plugin.coreConfig.features.warps) {
                Logger.info("Reloading warps")
                plugin.warpService.reloadWarps()
                Logger.info("Warps reloaded successfully.")
            } else {
                Logger.warn("Warps are disabled in config.")
            }
        }
    }


    private fun reloadKits(plugin: SporeCore): CompletableFuture<Void> {
        return CompletableFuture.runAsync {
            if (plugin.coreConfig.features.kits) {
                Logger.info("Reloading kits")
                plugin.kitService.reloadKits()
                Logger.info("Kits reloaded successfully.")
            } else {
                Logger.warn("Kits are disabled in config.")
            }
        }
    }

    private fun reloadDatabase(): CompletableFuture<Void> {
        return CompletableFuture.runAsync {
            Logger.infoDB("Reloading database...")
            DatabaseManager.saveServerData()
            Logger.infoDB("Database reloaded successfully.")
        }
    }

    @Command("core checkupdate")
    @Command("sporecore checkupdate")
    @Permission(Perm.UPDATECHEKER)
    fun onCheck(sender: CommandSender) {
        val plugin = SporeCore.instance
        val checker = plugin.updateChecker
        checker.checkForUpdates()


        if (checker.updateAvailable) {
            sender.sendMessage("[SporeCore] &fA new update is available!".blue())
            sender.sendMessage("[SporeCore] &fCurrent version: &e${plugin.description.version}".blue())
            sender.sendMessage("[SporeCore] &fLatest version: &e${checker.latestVersion}".blue())
            sender.sendMessage("[SporeCore] &fDownload at: &ehttps://modrinth.com/plugin/sporecore/version/${checker.latestVersion}".blue())
        } else {
            sender.sendMessage("[SporeCore] Plugin is up to date!".blue())
        }
    }

    @Command("core version")
    @Command("sporecore version")
    fun onVersion(sender: CommandSender) {
        val desc = SporeCore.instance.description
        val formattedVersion = when (version) {
            Version.PUBLIC -> "Release"
            Version.DEV -> "Developer Build"
            Version.PRE_RELEASE -> "Pre-Release Build"
        }
        sender.sendMessage("Version: ".white() + " v${desc.version} &7(${formattedVersion})".green())
        sender.sendMessage("Author(s): ".white() + desc.authors.joinToString(", ").blue())
    }

    @Command("core info")
    @Command("sporecore info")
    fun onInfo(sender: CommandSender) {
        val uptime = System.currentTimeMillis() - startTime
        val uptimeFormatted = formatDuration(uptime)
        val desc = SporeCore.instance.description
        val formattedVersion = when (version) {
            Version.PUBLIC -> "Release"
            Version.DEV -> "Developer Build"
            Version.PRE_RELEASE -> "Pre-Release Build"
        }

        sender.sendMessage("=== Plugin Info ===".blue())
        sender.sendMessage("Name: ".white() + desc.name.green())
        sender.sendMessage("Version: ".white() + "${desc.version.green()} &7(${formattedVersion})".translate())
        sender.sendMessage("Authors: ".white() + desc.authors.joinToString(", ").green())
        sender.sendMessage("Uptime: ".white() + uptimeFormatted.green())
    }


    @Command("core user <player> get <field>")
    @Command("sporecore user <player> get <field>")
    @Permission(Perm.ADMIN)
    fun onUserGet(
        sender: CommandSender,
        @Argument("player", suggestions = "players") playerName: String,
        @Argument("field") fieldName: String
    ) {
        val target = Bukkit.getOfflinePlayer(playerName)

        if (!target.hasPlayedBefore() && !target.isOnline) {
            sender.sendMessage("That player has never joined before!".red())
            return
        }

        val user = UserManager.get(target) ?: run {
            sender.userJoinFail()
            return
        }

        val field = user::class.java.declaredFields.find { it.name == fieldName }
        if (field == null) {
            sender.sendMessage("Field '$fieldName' not found in user data.".red())
            return
        }

        field.isAccessible = true
        val value = field.get(user) ?: "null"
        sender.sendMessage("Value of '$fieldName' for ${target.name}: ".blue() + value.toString().noTranslate())
    }

    @Command("core staffrollback <player> <time> [confirm]")
    @Command("sporecore staffrollback <player> <time> [confirm]")
    @Permission("*")
    fun onStaffRollback(
        sender: CommandSender,
        @Argument("player", suggestions = "players") staffName: String,
        @Argument("time", suggestions = "time") timeArg: String,
        @Argument("confirm") confirm: String?
    ) {
        val start = System.currentTimeMillis()
        sender.sendMessage("Processing...".blue())
        var suffix = if (sender is Player) chatService?.getPlayerSuffix(sender)?.legacyToMiniMessage() ?: "" else ""

        Tasks.runAsync {
            val staffPlayer = Bukkit.getOfflinePlayers()
                .firstOrNull { it.name.equals(staffName, ignoreCase = true) }

            if (staffPlayer == null) {
                sender.sendMessage("Staff member '$staffName' not found.".red())
                return@runAsync
            }

            val millisBack = TimeUtil.parse(timeArg).millis
            if (millisBack <= 0) {
                sender.sendMessage("Invalid time: '$timeArg'.".red())
                return@runAsync
            }

            val cutoff = System.currentTimeMillis() - millisBack

            val staffUser = UserManager.get(staffPlayer.uniqueId)
            if (staffUser == null) {
                sender.sendMessage("Staff member not found in database.".red())
                return@runAsync
            }

            val statsToRollback = staffUser.staffStats
                .filter { it.date.time >= cutoff }
                .filter {
                    it.type in setOf(
                        PunishmentType.BAN, PunishmentType.TEMPBAN,
                        PunishmentType.MUTE, PunishmentType.TEMPMUTE,
                        PunishmentType.WARN, PunishmentType.TEMPWARN
                    )
                }
                .sortedByDescending { it.date.time }

            if (statsToRollback.isEmpty()) {
                sender.sendMessage("No punishments by $staffName within $timeArg.".red())
                return@runAsync
            }

            if (confirm == null || confirm != "confirm") {
                if (sender is Player) {
                    val viewer = sender

                    Tasks.run {
                        if (statsToRollback.isEmpty()) {
                            sender.sendMessage("No punishments by $staffName within $timeArg.".red())
                            return@run
                        }
                        val menu = StaffRollbackPreviewMenu(viewer, staffPlayer, timeArg, statsToRollback)
                        menu.open(viewer)
                    }

                    return@runAsync
                } else {
                    sender.sendMessage("Console must use confirm to execute rollbacks.".red())
                    sender.sendMessage("Run /sporecore staffrollback $staffName $timeArg confirm".blue())
                    sender.sendMessage("To confirm".blue())
                    return@runAsync
                }
            }

            val senderUser: User = if (sender is Player) {
                UserManager.get(sender) ?: run {
                    sender.userFail()
                    return@runAsync
                }
            } else {
                UserManager.getConsoleUser()
            }

            var rollbackCount = 0
            statsToRollback.forEach { stat ->
                val targetUser = UserManager.get(stat.targetUuid) ?: return@forEach

                val punishment = targetUser.punishments.firstOrNull {
                    it.id == stat.punishmentId && it.isActive()
                } ?: return@forEach

                val removed = when (punishment.type) {
                    PunishmentType.BAN, PunishmentType.TEMPBAN ->
                        targetUser.unban(
                            UserManager.getConsoleUser(),
                            punishment.id,
                            "Staff rollback - Issued by ${senderUser.playerName}"
                        )

                    PunishmentType.MUTE, PunishmentType.TEMPMUTE ->
                        targetUser.unmute(
                            UserManager.getConsoleUser(),
                            punishment.id,
                            "Staff rollback - Issued by ${senderUser.playerName}"
                        )

                    PunishmentType.WARN, PunishmentType.TEMPWARN ->
                        targetUser.unwarn(
                            UserManager.getConsoleUser(),
                            punishment.id,
                            "Staff rollback - Issued by ${senderUser.playerName}"
                        )

                    else -> false
                }

                if (removed) rollbackCount++
                UserManager.save(targetUser, SporeCore.instance.coreConfig.general.debug)
            }

            val end = System.currentTimeMillis()
            sender.sendMessage(
                "Rolled back $rollbackCount punishments from $staffName in the last $timeArg (took ${end - start}ms).".blue()
            )
            Logger.log(SporeCore.instance.coreConfig.general.coloredStaffPrefix.translate(), suffix, sender, Perm.ADMIN_LOG, "rolled back punishments made by $staffName", SporeCore.instance.coreConfig.general.senderReceiveStaffLogs)
            val config = SporeCore.instance.coreConfig.discord
            val webhook = Webhook(config.staffRollback)
            if (config.staffRollbackPing.isNullOrBlank()) {
                webhook.setMessage("${sender.name} has rolled back $rollbackCount punishments from $staffName in the last $timeArg")
            } else {
                val ping = config.staffRollbackPing
                webhook.setMessage(
                    "$ping ${sender.name} has rolled back $rollbackCount punishments from $staffName in the last $timeArg"
                )
            }
            webhook.setUsername("SporeCore Logs")
                .setProfileURL("https://cdn.modrinth.com/data/8X4HqUuD/980c64224cb4fb48829d90a0d51c36b565ad8a05_96.webp")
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
    }


    @Command("core dumpdb")
    @Command("sporecore dumpdb")
    @Permission(Perm.ADMIN)
    fun onDumpDB(sender: CommandSender) {
        sender.sendMessage("Dumping database to JSON...".blue())

        Tasks.runAsync {
            try {
                val plugin = SporeCore.instance
                val file = File(plugin.dataFolder, "database_dump.json")

                val userCollection = DatabaseManager.getUserCollection()
                val serverCollection = DatabaseManager.getServerCollection()
                val inventoryCollection = DatabaseManager.getInventoryCollection()
                val logCollection = DatabaseManager.getLogsCollection()
                val reportCollection = DatabaseManager.getReportCollection()
                val investigationCollection = DatabaseManager.getInvestigationCollection()

                val dump: MutableMap<String, List<Map<String, Any>>> = mutableMapOf()

                dump["users"] = userCollection.find().map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    (doc as Map<String, Any>).mapValues { it.value }
                }.toList()

                dump["serverData"] = serverCollection.find().map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    (doc as Map<String, Any>).mapValues { it.value }
                }.toList()

                dump["inventories"] = inventoryCollection.find().map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    (doc as Map<String, Any>).mapValues { it.value }
                }.toList()

                dump["logs"] = logCollection.find().map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    (doc as Map<String, Any>).mapValues { it.value }
                }.toList()

                dump["reports"] = reportCollection.find().map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    (doc as Map<String, Any>).mapValues { it.value }
                }.toList()

                dump["investigations"] = investigationCollection.find().map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    (doc as Map<String, Any>).mapValues { it.value }
                }.toList()

                val json = com.google.gson.GsonBuilder()
                    .setPrettyPrinting()
                    .create()
                    .toJson(dump)

                file.writeText(json)

                sender.sendMessage("Database successfully dumped to ${file.name}".green())
                Logger.infoDB("Database dump saved to ${file.absolutePath}")
            } catch (ex: Exception) {
                sender.sendMessage("Failed to dump database: ${ex.message}".red())
                Logger.error("Database dump failed: ${ex.message}")
                ex.printStackTrace()
            }
        }
    }

    @Command("core wiki [feature]")
    @Command("sporecore wiki [feature]")
    @Permission("sporecore.wiki")
    fun onWiki(sender: CommandSender, @Argument("feature", suggestions = "features") feature: String?) {

        val base = "https://spore-plugins.gitbook.io/sporecore/"

        val pages = mapOf(
            "currency" to "${base}custom-currency",
            "punishments" to "${base}punishments",
            "channels" to "${base}channels",
            "modes" to "${base}modes",
            "inventory" to "${base}inventory",
            "discord" to "${base}hooks/discord",
            "selector" to "${base}selector",
            "reports" to "${base}reports",
            "investigation" to "${base}investigation"
        )

        if (feature.isNullOrEmpty()) {
            sender.sendMessage("Wiki&7:&f $base".blue())
            return
        }

        val key = feature.lowercase()
        val url = pages[key]

        if (url == null) {
            sender.sendMessage("Unknown wiki page. Use: currency, punishments, channels, modes, inventory, discord, selector".red())
            return
        }

        sender.sendMessage("Wiki for &e$key&7: &f$url".blue())
    }

    @Command("core simulate-lag <milliseconds>")
    @Command("sporecore simulate-lag <milliseconds>")
    @Permission("*")
    fun simulatelag(sender: CommandSender, @Argument("milliseconds") ms: Long) {
        sender.sendMessage("Server will now lag for " + ms + " milliseconds!".blue())

        try {
            Thread.sleep(ms)
        } catch (e: InterruptedException) {
            sender.sendRichMessage("Interrupted!".red())
        }
    }

    @Command("sporecore generateusers <amount>")
    @Command("core generateusers <amount>")
    @Permission("*")
    fun onGenerate(sender: CommandSender, @Argument("amount") amountArg: Int?) {

        if (sender is Player) {
            sender.sendMessage("You can only run this command trough console!".red())
            return
        }

        val amount = (amountArg ?: 500).coerceIn(1, 5000)
        sender.sendMessage("Starting generation of $amount fake users...".blue())

        Tasks.runAsync {
            try {
                val databaseCollection = DatabaseManager.getServerCollection()
                val database = DatabaseManager.getServerData()

                val userCollection = DatabaseManager.getUserCollection()

                val packageNames = CurrencySystemService.getCategories().values
                    .flatMap { it.items.values.mapNotNull { si -> si.name } }
                    .ifEmpty { listOf("TestPackage", "StarterPack", "Rank-Upgrade", "KeysBundle") }

                var created = 0
                val now = System.currentTimeMillis()
                val sixtyDaysMs = 60L * 24 * 60 * 60 * 1000

                repeat(amount) {
                    val uuid = UUID.randomUUID()
                    val name = "TestUser${Random.nextInt(100_000, 999_999)}"

                    val user = User.create(uuid, name, userCollection)

                    val purchased = Random.nextInt(1, 1001).toDouble()

                    val totalSpent = Random.nextInt(0, purchased.toInt() + 1).toDouble()
                    val spentEntriesCount = if (totalSpent <= 0.0) 0 else Random.nextInt(1, 5)
                    val spentSplits = mutableListOf<Double>()
                    var remaining = totalSpent
                    repeat(spentEntriesCount) { idx ->
                        val remainingSlots = spentEntriesCount - idx
                        val take = if (remainingSlots == 1) remaining else {
                            val maxTake = (remaining / remainingSlots * 2).coerceAtLeast(1.0)
                            Random.nextDouble(1.0, maxTake.coerceAtMost(remaining))
                        }
                        spentSplits.add(kotlin.math.min(take, remaining))
                        remaining -= spentSplits.last()
                    }

                    user.creditLogs.add(
                        0,
                        CreditLog(CreditAction.ADDED, purchased, "Test purchase", now - Random.nextLong(0, sixtyDaysMs))
                    )

                    var spentSoFar = 0.0
                    for (s in spentSplits) {
                        val timestamp = now - Random.nextLong(0, sixtyDaysMs)
                        user.creditLogs.add(0, CreditLog(CreditAction.SPENT, s, "Test spend", timestamp))
                        spentSoFar += s


                        if (Random.nextBoolean()) {
                            val timestamp = System.currentTimeMillis()
                            val pkgName = packageNames.random()
                            val amount = Random.nextInt(1, 1000)

                            val purchase = PackagePurchase(pkgName, amount, timestamp)
                            database.packagePurchases.add(purchase)
                        }

                    }

                    user.credits = (purchased - spentSoFar).coerceAtLeast(0.0)
                    user.balance = Random.nextInt(0, 2000).toDouble()

                    UserManager.save(user, SporeCore.instance.coreConfig.general.debug)
                    created++
                }

                database.save(databaseCollection)

                sender.sendMessage("Generation complete: created $created fake users.".blue())
                Logger.info("Currency test data: created $created fake users for load testing.")
            } catch (ex: Exception) {
                sender.sendMessage("Failed generating test data: ${ex.message}".red())
                Logger.warn("Failed generating test data: ${ex.message}")
                ex.printStackTrace()
            }
        }
    }

    @Command("sporecore user <player> clear")
    @Command("core user <player> clear")
    @Permission("*")
    fun onUserClear(
        sender: CommandSender,
        @Argument("player", suggestions = "players") targetName: String
    ): Boolean {
        val dcConfig = SporeCore.instance.coreConfig.discord
        check(sender is ConsoleCommandSender) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Only console can use this command!")
            return false
        }

        val target = Bukkit.getOfflinePlayer(targetName)
        if (!target.hasPlayedBefore() && !target.isOnline) {
            sender.sendMessage("That player has never joined before!".red())
            return false
        }

        val user = UserManager.get(target) ?: run {
            sender.userJoinFail()
            return false
        }

        if (target.isOnline) {
            Bukkit.getPlayer(targetName)?.kick(Component.text("Your data is being reset!", NamedTextColor.RED))
        }

        val userCollection = DatabaseManager.getUserCollection()
        val inventoryCollection = DatabaseManager.getInventoryCollection()

        UserManager.remove(user.uuid)
        user.discordID?.let { DiscordLinks.unlink(it) }
        val result = userCollection.remove(FluentFilter.where("uuidStr").eq(user.uuid.toString()))
        Logger.info("Successfully deleted ${target.name} from the database.")

        if (dcConfig.rollback.isNotEmpty()) {
            Tasks.runAsync {
                try {

                    val webhook = Webhook(dcConfig.rollback)

                    if (dcConfig.rollbackPing.isNotEmpty()) {
                        webhook.setMessage(dcConfig.rollbackPing)
                    }

                    val embed = Webhook.Embed()
                        .setTitle("User Cleared")
                        .setColor(0xFF0000)
                        .setAuthor("SporeCore Logs", "https://cdn.modrinth.com/data/8X4HqUuD/980c64224cb4fb48829d90a0d51c36b565ad8a05_96.webp")
                        .setDescription("All user data in relation to SporeCore for **${target.name}** was cleared through Console. If this wasn't authorized, please check console logs to see who executed this.")


                    webhook.setUsername("SporeCore Logs")
                        .setProfileURL("https://cdn.modrinth.com/data/8X4HqUuD/980c64224cb4fb48829d90a0d51c36b565ad8a05_96.webp")
                    webhook.addEmbed(embed)

                    webhook.send(debug = SporeCore.instance.coreConfig.general.debug)
                } catch (e: Exception) {
                    Logger.error("Failed to send discord message!")
                    e.printStackTrace()
                }
            }
        }

        return result.affectedCount > 0
    }


    @Command("sporecore user <player> set <field> <value>")
    @Command("core user <player> set <field> <value>")
    @Permission(Perm.ADMIN)
    fun onUserSet(
        sender: CommandSender,
        @Argument("player", suggestions = "players") playerName: String,
        @Argument("field") fieldName: String,
        @Argument("value") value: String
    ) {
        val target = Bukkit.getOfflinePlayer(playerName)

        if (!target.hasPlayedBefore() && !target.isOnline) {
            sender.sendMessage("That player has never joined before!".red())
            return
        }

        val user = UserManager.get(target) ?: run {
            sender.userJoinFail()
            return
        }

        val field = user::class.java.declaredFields.find { it.name == fieldName }
        if (field == null) {
            sender.sendMessage("Field '$fieldName' not found in user data.".red())
            return
        }

        try {
            field.isAccessible = true
            val castValue = when (field.type) {
                Boolean::class.java -> value.toBoolean()
                Int::class.java -> value.toInt()
                Double::class.java -> value.toDouble()
                Float::class.java -> value.toFloat()
                List::class.java -> value.toList()
                else -> value
            }
            field.set(user, castValue)
            UserManager.save(user, SporeCore.instance.coreConfig.general.debug)
            sender.sendMessage("Set '$fieldName' for ${target.name} to $value.".blue())
        } catch (ex: Exception) {
            sender.sendMessage("Failed to set value: ${ex.message}".red())
            ex.printStackTrace()
        }
    }

    @Command("sporecore callback <id>")
    @Command("core callback <id>")
    private fun onCallback(sender: CommandSender, @Argument("id") id: String) {
        CallbackRegistry.execute(sender, id)
    }


    @Command("sporecore user info <player>")
    @Command("core user info <player>")
    @Permission(Perm.ADMIN)
    fun onUserInfo(sender: CommandSender, @Argument("player", suggestions = "players") playerName: String) {
        val target = Bukkit.getOfflinePlayer(playerName)
        val user = UserManager.get(target.uniqueId)

        if (user == null) {
            sender.userJoinFail()
            return
        }

        val config = SporeCore.instance.coreConfig

        sender.sendMessage("=== User Info for ${target.name} ===".blue())
        sender.sendMessage("UUID: ".white() + target.uniqueId.toString().green() + " (uuidStr)".gray())
        sender.sendMessage("First Join: ".white() + (user.firstJoin ?: "Unknown").green() + " (firstJoin)".gray())
        sender.sendMessage("Homes: ".white() + user.homes.size.toString().green() + " (homes)".gray())

        sender.sendMessage(
            "Messages: ".white() + user.messages.size.toString().green() + " (messages)".gray()
        )
        if (user.messages.isNotEmpty()) {
            val msgButton = TextButton("[Click to view]".blue())
                .hoverEvent("Click to view messages")
                .runCommand("messages admin view ${target.name}")
                .build(sender)

            sender.sendMessage(msgButton)
        } else {
            sender.sendMessage("   User has no messages".red())
        }
        sender.sendMessage("Balance: ".white() + EconomyService.format(user.balance).green() + " (balance)".gray())
        sender.sendMessage("Last join: ".white() + user.lastJoin?.green() + " (lastJoin)".gray())
        sender.sendMessage(
            "Playtime: ".white() + StatService.getTotalPlaytime(user).toString().green() + " (totalPlaytime)".gray()
        )
        sender.sendMessage("Credits: ".white() + user.credits.toString().gray() + " (credits)".gray())
        sender.sendMessage("Credits Spent: ".white() + user.creditsSpent.toString().green() + " (creditsSpent)".gray())
        sender.sendMessage("TPS Bar: ".white() + user.tpsBar.toString().niceName().green() + " (tpsBar)".gray())
        if(config.discord.enabled) {
            sender.sendMessage("Discord ID: ".white() + (user.discordID ?: "Not linked").green() + " (discordID)".gray())
        }

        sender.sendMessage("Past Reports: ".white() + user.pastReports.size.toString().green() + " (pastReports)".gray())

        sender.sendMessage(
            "Last Location: ".white() +
                    (user.lastLocation?.let { loc ->
                        "X: %.1f, Y: %.1f, Z: %.1f, World: ${loc.world?.name}"
                            .format(loc.x, loc.y, loc.z)
                    } ?: "None").green() + " (lastLocation)".gray()
        )

        sender.sendMessage(
            "Channel: ".white() +
                    (if (user.channel.isNullOrBlank()) "Public" else user.channel)?.green() +
                    " (channel)".gray()
        )

        sender.sendMessage("Pending Inventories: ".white() + "(pendingInventories)".gray())

        if (user.pendingInventories.isNotEmpty()) {
            val button = TextButton("[Click to view]".blue())
                .hoverEvent("Click to view all inventories")
                .onClick { s ->
                    displayPendingInventories(s, user)
                }
                .build(sender)

            sender.sendMessage(button)
        } else {
            sender.sendMessage("   User has no pending inventories".red())
        }
    }

    @Command("sporecore deletealllogs [confirm]")
    @Command("core deletealllogs [confirm]")
    @Permission(Perm.ADMIN)
    fun onDeleteLogs(sender: CommandSender, @Argument("confirm") confirm: String?) {
        val dcConfig = SporeCore.instance.coreConfig.discord
        check(sender is ConsoleCommandSender) {
            sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Only console can execute this command")
            return
        }

        if (confirm.isNullOrEmpty() || confirm != "confirm") {
            Logger.error("")
            Logger.error("            §c§lWARNING              ")
            Logger.error("§9Are you sure you want to do this?")
            Logger.error("§9You are about to clear all logs")
            Logger.error("§c§nThis action cannot be undone!")
            Logger.error("§9Run §f/sporecore deletealllogs confirm" + "§9 to confirm")
            Logger.error("")
            return
        }

        if (dcConfig.rollback.isNotEmpty()) {
            Tasks.runAsync {
                try {

                    val webhook = Webhook(dcConfig.rollback)

                    if (dcConfig.rollbackPing.isNotEmpty()) {
                        webhook.setMessage(dcConfig.rollbackPing)
                    }

                    val embed = Webhook.Embed()
                        .setTitle("Logs Cleared")
                        .setColor(0xFF0000)
                        .setAuthor("SporeCore Logs", "https://cdn.modrinth.com/data/8X4HqUuD/980c64224cb4fb48829d90a0d51c36b565ad8a05_96.webp")
                        .setDescription("All logs have been cleared through Console. If this wasn't authorized, please check console logs to see who executed this.")


                    webhook.setUsername("SporeCore Logs")
                        .setProfileURL("https://cdn.modrinth.com/data/8X4HqUuD/980c64224cb4fb48829d90a0d51c36b565ad8a05_96.webp")
                    webhook.addEmbed(embed)

                    webhook.send(debug = SporeCore.instance.coreConfig.general.debug)
                } catch (e: Exception) {
                    Logger.error("Failed to send discord message!")
                    e.printStackTrace()
                }
            }
        }

        cleanupLogs(true)
    }


    fun displayPendingInventories(sender: CommandSender, user: User) {
        if (user.pendingInventories.isEmpty()) {
            sender.sendMessage("User has no pending inventories".red())
            return
        }

        user.pendingInventories.forEachIndexed { index, id ->
            val inventory = InventoryManager.getInventory(id)

            if (inventory == null) {
                sender.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "Failed to load inventory!")
                return
            }

            sender.sendMessage("${index + 1}:")
            sender.sendMessage("  ID: ".white() + "${inventory.id}\n".blue())
            sender.sendMessage("  Timestamp: ".white() + "${inventory.formattedAge()}\n".blue())
            sender.sendMessage("  Store reason: ".white() + " ${inventory.storeReason}\n".blue())
            sender.sendMessage("  Rollback issuer: ".white() + "${inventory.rollbackIssuer}\n".blue())
            sender.sendMessage("${index + 1}:")
            val button = TextButton("  [Click to remove]".red())
                .onClick {
                    try {
                        user.pendingInventories.remove(inventory.id)
                        sender.sendMessage("Successfully removed the inventory.".blue())
                        UserManager.save(user, SporeCore.instance.coreConfig.general.debug)
                    } catch (e: Exception) {
                        sender.sendMessage("Failed to delete inventory!".red())
                    }
                }
                .hoverEvent("Click to delete")
                .build(sender)

            sender.sendMessage(button)
        }
    }

    private fun formatDuration(ms: Long): String {
        val seconds = ms / 1000 % 60
        val minutes = ms / (1000 * 60) % 60
        val hours = ms / (1000 * 60 * 60) % 24
        val days = ms / (1000 * 60 * 60 * 24)

        return buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0) append("${hours}h ")
            if (minutes > 0) append("${minutes}m ")
            append("${seconds}s")
        }.trim()
    }

}
