package me.clearedSpore.sporeCore.commands.home

import me.clearedSpore.sporeAPI.command.SporeCommand
import co.aikar.commands.annotation.*
import me.clearedSpore.sporeAPI.util.CC.translate
import me.clearedSpore.sporeAPI.util.Message.sendErrorMessage
import me.clearedSpore.sporeAPI.util.Message.sendSuccessMessage
import me.clearedSpore.sporeCore.SporeCore
import me.clearedSpore.sporeCore.extension.PlayerExtension.userJoinFail
import me.clearedSpore.sporeCore.features.homes.HomeService
import me.clearedSpore.sporeCore.menu.util.confirm.ConfirmMenu
import me.clearedSpore.sporeCore.user.UserManager
import org.bukkit.entity.Player

@CommandAlias("delhome|deletehome")
class DelHomeCommand() : SporeCommand() {

    @Dependency
    lateinit var homeService: HomeService

    @Default
    @CommandCompletion("@homes")
    @Syntax("<name>")
    fun onDelete(player: Player, name: String) {
        val user = UserManager.get(player)

        if (user == null) {
            player.userJoinFail()
            return
        }

        val home = user.homes.find { input -> input.name.equals(name) }

        if (home == null) {
            player.sendErrorMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "That home does not exist!")
            return
        }

        ConfirmMenu(player) {
            homeService.deleteHome(user, name)
            player.sendSuccessMessage(SporeCore.instance.coreConfig.general.coloredPrefix.translate(), "&fDeleted home '$name'.")
        }.open(player)
    }
}

