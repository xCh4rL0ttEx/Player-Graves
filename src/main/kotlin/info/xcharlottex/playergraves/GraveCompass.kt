package info.xcharlottex.playergraves

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.event.inventory.PrepareItemCraftEvent
import org.bukkit.event.player.PlayerDropItemEvent
import org.bukkit.event.player.PlayerInteractEntityEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerRespawnEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.CompassMeta
import org.bukkit.persistence.PersistentDataType
import java.util.UUID

/** The compass that points to a grave. It can't be crafted with or put away, so nobody can farm them. */
internal class GraveCompass(private val plugin: PlayerGraves) : Listener {

    private val key = NamespacedKey(plugin, "grave")

    private fun graveId(item: ItemStack?): UUID? {
        if (item == null || item.type != Material.COMPASS) return null
        val id = item.persistentDataContainer.get(key, PersistentDataType.STRING) ?: return null
        return runCatching { UUID.fromString(id) }.getOrNull()
    }

    private fun isOurs(item: ItemStack?) = graveId(item) != null

    fun strip(drops: MutableList<ItemStack>) {
        drops.removeIf(::isOurs)
    }

    private fun make(grave: Grave): ItemStack {
        val item = ItemStack(Material.COMPASS)
        item.editMeta(CompassMeta::class.java) {
            it.lodestone = grave.middle()
            it.isLodestoneTracked = false
            it.displayName(plain("Your grave", NamedTextColor.WHITE))
            it.lore(listOf(plain("${grave.x}, ${grave.y}, ${grave.z} in ${grave.worldName()}", NamedTextColor.GRAY),
                plain("Gone once you've got your things", NamedTextColor.DARK_GRAY)))
            it.persistentDataContainer.set(key, PersistentDataType.STRING, grave.id.toString())
        }
        return item
    }

    private fun plain(text: String, colour: NamedTextColor): Component =
        Component.text(text, colour).decoration(TextDecoration.ITALIC, false)

    /** Points their compass at a grave, giving them one if they need it. False if there's no room. */
    fun give(player: Player, grave: Grave): Boolean {
        val slot = player.inventory.contents.indexOfFirst(::isOurs)
        if (slot >= 0) {
            player.inventory.setItem(slot, make(grave))
            return true
        }
        return player.inventory.addItem(make(grave)).isEmpty()
    }

    fun forget(grave: Grave) {
        clear(Bukkit.getPlayer(grave.owner) ?: return) { it == grave.id }
    }

    private fun clear(player: Player, gone: (UUID) -> Boolean) {
        val inventory = player.inventory
        inventory.contents.forEachIndexed { slot, item ->
            if (graveId(item)?.let(gone) == true) inventory.setItem(slot, null)
        }
        if (graveId(player.itemOnCursor)?.let(gone) == true) player.setItemOnCursor(null)
    }

    @EventHandler
    fun onRespawn(event: PlayerRespawnEvent) {
        if (event.respawnReason != PlayerRespawnEvent.RespawnReason.DEATH || !plugin.settings().compass()) return
        val player = event.player
        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            if (player.isOnline) plugin.graves().of(player.uniqueId).firstOrNull()?.let { give(player, it) }
        }, 2L)
    }

    // graves can go while they're offline
    @EventHandler
    fun onJoin(event: PlayerJoinEvent) = clear(event.player) { plugin.graves().get(it) == null }

    @EventHandler
    fun onDrop(event: PlayerDropItemEvent) {
        if (isOurs(event.itemDrop.itemStack)) event.itemDrop.remove()
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onClick(event: InventoryClickEvent) {
        val swapped = if (event.hotbarButton >= 0) event.whoClicked.inventory.getItem(event.hotbarButton) else null
        val items = listOf(event.currentItem, event.cursor, swapped)
        if (items.none(::isOurs)) return
        val elsewhere = event.view.topInventory.type != InventoryType.CRAFTING && event.view.topInventory.type != InventoryType.CREATIVE
        if (elsewhere || items.any { it != null && it.type.name.endsWith("BUNDLE") }) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onDrag(event: InventoryDragEvent) {
        if (isOurs(event.oldCursor) && event.view.topInventory.type != InventoryType.CRAFTING) event.isCancelled = true
    }

    @EventHandler
    fun onCraft(event: PrepareItemCraftEvent) {
        if (event.inventory.matrix.any(::isOurs)) event.inventory.result = null
    }

    @EventHandler(priority = EventPriority.LOW)
    fun onEntity(event: PlayerInteractEntityEvent) {
        if (isOurs(event.player.inventory.getItem(event.hand))) event.isCancelled = true
    }

    // lodestones would change it, and pots and shelves would take it
    @EventHandler(priority = EventPriority.LOW)
    fun onUse(event: PlayerInteractEvent) {
        if (event.action != Action.RIGHT_CLICK_BLOCK || !isOurs(event.item)) return
        val type = event.clickedBlock?.type ?: return
        if (type == Material.LODESTONE || type == Material.DECORATED_POT || type.name.endsWith("_SHELF")) event.isCancelled = true
    }
}
