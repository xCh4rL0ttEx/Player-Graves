package info.xcharlottex.playergraves

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabExecutor
import org.bukkit.entity.Player

/** /graves, and for staff /graves <player> and /graves reload. */
internal class GraveCommands(private val plugin: PlayerGraves) : TabExecutor {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        val settings = plugin.settings()
        val wanted = args.firstOrNull()
        if (wanted != null && !sender.hasPermission("graves.admin")) {
            plugin.tell(sender, settings.message("no-permission"))
            return true
        }
        if (wanted.equals("reload", true)) {
            plugin.load()
            plugin.tell(sender, plugin.settings().message("reloaded"))
            return true
        }
        val player = sender as? Player ?: return true.also { plugin.tell(sender, settings.message("players-only")) }
        val graves = if (wanted == null) plugin.graves().of(player.uniqueId) else plugin.graves().of(wanted)
        when {
            graves.isNotEmpty() -> GraveMenu(plugin, player, graves, wanted != null).open()
            wanted == null -> plugin.tell(player, settings.message("none"))
            else -> plugin.tell(player, settings.message("none-theirs", unparsed("player", wanted)))
        }
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, label: String, args: Array<out String>): List<String> =
        if (args.size == 1 && sender.hasPermission("graves.admin"))
            (plugin.graves().owners() + "reload").filter { it.startsWith(args[0], true) }
        else emptyList()
}
