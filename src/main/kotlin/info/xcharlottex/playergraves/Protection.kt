package info.xcharlottex.playergraves

import com.destroystokyo.paper.event.block.BlockDestroyEvent
import org.bukkit.block.Block
import org.bukkit.event.Cancellable
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockExplodeEvent
import org.bukkit.event.block.BlockFromToEvent
import org.bukkit.event.block.BlockPistonExtendEvent
import org.bukkit.event.block.BlockPistonRetractEvent
import org.bukkit.event.entity.EntityChangeBlockEvent
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.world.StructureGrowEvent
import org.bukkit.inventory.EquipmentSlot

/** Opens graves on a click, and stops anything else breaking them. */
internal class Protection(private val graves: Graves) : Listener {

    private fun isGrave(block: Block) = graves.at(block) != null

    private fun guard(event: Cancellable, blocks: List<Block>) {
        if (blocks.any(::isGrave)) event.isCancelled = true
    }

    // clicks are cancelled first, so land protection can't stop someone getting their things back
    @EventHandler(priority = EventPriority.LOWEST)
    fun onClick(event: PlayerInteractEvent) {
        if (event.action != Action.RIGHT_CLICK_BLOCK) return
        val grave = graves.at(event.clickedBlock ?: return) ?: return
        event.isCancelled = true
        if (event.hand == EquipmentSlot.HAND) graves.open(event.player, grave)
    }

    @EventHandler(priority = EventPriority.LOWEST)
    fun onBreak(event: BlockBreakEvent) {
        val grave = graves.at(event.block) ?: return
        event.isCancelled = true
        graves.open(event.player, grave)
    }

    @EventHandler(priority = EventPriority.LOWEST)
    fun onExplode(event: EntityExplodeEvent) {
        event.blockList().removeIf(::isGrave)
    }

    @EventHandler(priority = EventPriority.LOWEST)
    fun onExplode(event: BlockExplodeEvent) {
        event.blockList().removeIf(::isGrave)
    }

    @EventHandler(ignoreCancelled = true)
    fun onPush(event: BlockPistonExtendEvent) = guard(event, event.blocks)

    @EventHandler(ignoreCancelled = true)
    fun onPull(event: BlockPistonRetractEvent) = guard(event, event.blocks)

    @EventHandler(ignoreCancelled = true)
    fun onFlow(event: BlockFromToEvent) = guard(event, listOf(event.toBlock))

    @EventHandler(ignoreCancelled = true)
    fun onDestroy(event: BlockDestroyEvent) = guard(event, listOf(event.block))

    @EventHandler(ignoreCancelled = true)
    fun onMob(event: EntityChangeBlockEvent) = guard(event, listOf(event.block))

    @EventHandler(ignoreCancelled = true)
    fun onGrow(event: StructureGrowEvent) {
        event.blocks.removeIf { isGrave(it.block) }
    }
}
