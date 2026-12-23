package info.xcharlottex.playergraves

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.SkullMeta

/** A list of graves. Players point their compass from it, staff go to the grave. */
internal class GraveMenu(private val plugin: PlayerGraves, private val viewer: Player, graves: List<Grave>,
                         private val visiting: Boolean) : InventoryHolder {

    private val shown = graves.take(54)
    private val menu: Inventory = Bukkit.createInventory(this, ((shown.size + 8) / 9).coerceIn(1, 6) * 9, plugin.settings().menuTitle())

    override fun getInventory() = menu

    fun open() {
        shown.forEachIndexed { slot, grave -> menu.setItem(slot, icon(grave)) }
        viewer.openInventory(menu)
    }

    private fun icon(grave: Grave): ItemStack {
        val lore = mutableListOf(plain("${grave.x}, ${grave.y}, ${grave.z} in ${grave.worldName()}"))
        val at = grave.middle()
        if (at != null && at.world == viewer.world) lore += plain("${at.distance(viewer.location).toInt()} blocks away")
        val count = grave.items.sumOf { it.item().amount }
        lore += plain("$count item${if (count == 1) "" else "s"}" + if (grave.xp > 0) " and ${grave.xp} XP" else "")
        lore += Component.empty()
        lore += when {
            grave.lockLeft > 0 -> plain("Locked for ${Times.show(grave.lockLeft)}", NamedTextColor.GREEN)
            grave.locked() -> plain("Locked", NamedTextColor.GREEN)
            else -> plain("Anyone can open it", NamedTextColor.GOLD)
        }
        if (grave.lastsLeft > 0) lore += plain("Gone in ${Times.show(grave.lastsLeft)}")
        if (visiting) lore += plain("Click to go there", NamedTextColor.DARK_GRAY)
        else if (plugin.settings().compass()) lore += plain("Click to point your compass there", NamedTextColor.DARK_GRAY)

        val item = ItemStack(Material.PLAYER_HEAD)
        item.editMeta(SkullMeta::class.java) {
            it.playerProfile = Bukkit.getPlayer(grave.owner)?.playerProfile ?: Bukkit.createProfile(grave.owner, grave.ownerName)
            it.displayName(plain("${grave.ownerName}'s grave", NamedTextColor.WHITE))
            it.lore(lore)
        }
        return item
    }

    private fun plain(text: String, colour: NamedTextColor = NamedTextColor.GRAY): Component =
        Component.text(text, colour).decoration(TextDecoration.ITALIC, false)

    fun click(slot: Int) {
        // it might have gone while the menu was open
        val grave = shown.getOrNull(slot)?.let { plugin.graves().get(it.id) } ?: return
        val settings = plugin.settings()
        if (visiting) {
            if (!viewer.hasPermission("graves.admin")) return viewer.closeInventory()
            val to = grave.middle() ?: return plugin.tell(viewer, settings.message("no-world"))
            viewer.closeInventory()
            viewer.teleportAsync(to.add(0.0, 0.25, 0.0)).thenAccept {
                if (it) plugin.tell(viewer, settings.message("visited", *plugin.graves().tags(grave)))
            }
        } else if (settings.compass()) {
            viewer.closeInventory()
            plugin.tell(viewer, settings.message(if (plugin.compass().give(viewer, grave)) "compass" else "compass-full"))
        }
    }
}

/** Stops items being taken out of the menu and passes clicks on. */
internal class MenuListener : Listener {

    @EventHandler
    fun onClick(event: InventoryClickEvent) {
        val menu = event.view.topInventory.getHolder(false) as? GraveMenu ?: return
        event.isCancelled = true
        if (event.rawSlot in 0 until event.view.topInventory.size) menu.click(event.rawSlot)
    }

    @EventHandler
    fun onDrag(event: InventoryDragEvent) {
        if (event.view.topInventory.getHolder(false) is GraveMenu) event.isCancelled = true
    }
}
