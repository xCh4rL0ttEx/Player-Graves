package info.xcharlottex.playergraves

import io.papermc.paper.datacomponent.item.ResolvableProfile
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import org.bukkit.Bukkit
import org.bukkit.GameMode
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.block.Skull
import org.bukkit.block.data.Waterlogged
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.Display
import org.bukkit.entity.ExperienceOrb
import org.bukkit.entity.Player
import org.bukkit.entity.TextDisplay
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.PlayerQuitEvent
import java.util.UUID

/** Makes graves, hands the things back and runs the timers. */
internal class Graves(private val plugin: PlayerGraves, private val store: GraveStore) : Listener {

    private val graves = LinkedHashMap<UUID, Grave>()
    private val labels = HashMap<UUID, TextDisplay>()
    // where players last stood, for falling into the void or lava
    private val lastSafe = HashMap<UUID, Location>()
    private var seconds = 0

    fun start() {
        store.load().sortedBy { it.made }.forEach { graves[it.id] = it }
        Bukkit.getScheduler().runTaskTimer(plugin, Runnable { tick() }, 20L, 20L)
    }

    fun stop() {
        graves.values.forEach { store.save(it) }
        labels.values.forEach { it.remove() }
        labels.clear()
    }

    fun at(block: Block): Grave? = graves.values.find { it.isAt(block.world, block.x, block.y, block.z) }

    fun get(id: UUID): Grave? = graves[id]

    /** Newest first. */
    fun of(owner: UUID): List<Grave> = graves.values.filter { it.owner == owner }.reversed()

    fun of(name: String): List<Grave> = graves.values.filter { it.ownerName.equals(name, true) }.reversed()

    fun owners(): List<String> = graves.values.map { it.ownerName }.distinct()

    // ---- dying ----

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onDeath(event: PlayerDeathEvent) {
        val player = event.player
        plugin.compass().strip(event.drops)

        val settings = plugin.settings()
        if (!player.hasPermission("graves.use") || player.world.name in settings.disabledWorlds()) return
        if (!settings.pvpGraves() && player.killer.let { it != null && it != player }) return

        val drops = if (event.keepInventory) emptyList() else event.drops.filter { !it.type.isAir }.map { it.clone() }
        // leave the XP alone if something else is already keeping some of it
        val takeXp = settings.xpPercent() > 0 && !event.keepLevel && event.shouldDropExperience()
                && event.newLevel == 0 && event.newExp == 0 && event.newTotalExp == 0
        val xp = if (takeXp) (player.calculateTotalExperiencePoints() * settings.xpPercent().toLong() / 100).toInt() else 0
        if (drops.isEmpty() && xp == 0) return

        // with nowhere to put it, things just drop like normal
        val spot = spotFor(player) ?: return
        val grave = Grave(UUID.randomUUID(), player.uniqueId, player.name, player.world.key.toString(),
            spot.x, spot.y, spot.z, System.currentTimeMillis())
        grave.lockLeft = settings.lockedFor()
        grave.lastsLeft = settings.lastsFor()
        grave.xp = xp
        val slots = Slots.match(drops, player.inventory.contents.toList())
        drops.forEachIndexed { i, item -> grave.items.add(Grave.Kept(item, slots[i])) }
        if (!store.save(grave)) return

        graves[grave.id] = grave
        if (!event.keepInventory) event.drops.clear()
        if (takeXp) event.droppedExp = 0
        place(grave, spot)
        label(grave)
        saveSoon(player)

        plugin.tell(player, settings.message("made", *tags(grave)))
        if (grave.lockLeft > 0) plugin.tell(player, settings.message("made-locked", *tags(grave)))
        else if (grave.locked()) plugin.tell(player, settings.message("made-always-locked"))

        val max = settings.maxGraves()
        if (max > 0) of(grave.owner).drop(max).forEach { finish(it) }
    }

    private fun spotFor(player: Player): Block? {
        val world = player.world
        val low = world.minHeight
        val high = world.maxHeight - 1
        val look = Spots.Look { x, y, z -> kind(world.getBlockAt(x, y, z)) }
        fun near(at: Location) = Spots.find(look, at.blockX, at.blockY, at.blockZ, low, high)
        fun above(at: Location) = Spots.above(look, at.blockX, at.blockY, at.blockZ, low, high)

        val died = player.location
        val safe = lastSafe[player.uniqueId]?.takeIf { it.world == world }
        val spot = near(died)
            ?: safe?.let { near(it) }
            ?: (if (died.blockY >= low) above(died) else null)
            ?: near(world.spawnLocation)
            ?: above(world.spawnLocation)
            ?: return null
        return world.getBlockAt(spot.x(), spot.y(), spot.z())
    }

    private fun kind(block: Block): Spots.Kind = when {
        at(block) != null -> Spots.Kind.SOLID
        block.type == Material.LAVA -> Spots.Kind.LAVA
        block.type in WET -> Spots.Kind.WATER
        block.type == Material.LIGHT || block.type == Material.STRUCTURE_VOID -> Spots.Kind.SOLID
        block.isReplaceable -> Spots.Kind.FREE
        else -> Spots.Kind.SOLID
    }

    private fun place(grave: Grave, block: Block) {
        val wet = block.type in WET
        val data = Material.PLAYER_HEAD.createBlockData()
        if (data is Waterlogged) data.isWaterlogged = wet
        block.blockData = data
        val skull = block.state as? Skull ?: return
        val profile = Bukkit.getPlayer(grave.owner)?.playerProfile ?: Bukkit.createProfile(grave.owner, grave.ownerName)
        skull.setProfile(ResolvableProfile.resolvableProfile(profile))
        skull.update(true, false)
    }

    // ---- opening ----

    fun open(player: Player, grave: Grave) {
        if (grave.ending || player.gameMode == GameMode.SPECTATOR || player.isDead) return
        val mine = player.uniqueId == grave.owner
        val staff = player.hasPermission("graves.admin")
        if (mine || !grave.locked() || (staff && player.isSneaking)) return take(player, grave, mine)

        val settings = plugin.settings()
        plugin.tell(player, settings.message(if (grave.lockLeft > 0) "still-locked" else "always-locked", *tags(grave)))
        if (staff) plugin.tell(player, settings.message("staff-hint"))
    }

    private fun take(player: Player, grave: Grave, mine: Boolean) {
        val before = grave.items.sumOf { it.item().amount }
        val inventory = player.inventory
        // the owner gets things back where they were, as long as that slot is empty
        val (back, rest) = grave.items.partition { kept ->
            mine && kept.slot() in 0 until inventory.size && inventory.getItem(kept.slot()).let { it == null || it.type.isAir }
                    && !stuck(kept)
        }
        back.forEach { inventory.setItem(it.slot(), it.item()) }
        val left = rest.flatMap { kept -> inventory.addItem(kept.item().clone()).values.map { Grave.Kept(it, kept.slot()) } }

        val xp = grave.xp
        if (xp > 0) player.giveExp(xp)
        grave.xp = 0
        grave.items = left.toMutableList()
        // the player is saved first, so a crash can't lose anything
        player.saveData()
        if (left.isEmpty()) remove(grave) else store.save(grave)

        val settings = plugin.settings()
        val still = left.sumOf { it.item().amount }
        if (still < before || xp > 0) {
            plugin.tell(player, settings.message(if (mine) "got-it" else "got-theirs", *tags(grave)))
            if (!mine) Bukkit.getPlayer(grave.owner)?.let {
                plugin.tell(it, settings.message("taken", unparsed("player", player.name)))
            }
        }
        if (still > 0) plugin.tell(player, settings.message("full", unparsed("count", still.toString())))
    }

    // Curse of Binding armour would be stuck on them again
    private fun stuck(kept: Grave.Kept) = kept.slot() in 36..39 && kept.item().containsEnchantment(Enchantment.BINDING_CURSE)

    // ---- time ----

    private fun tick() {
        seconds++
        for (player in Bukkit.getOnlinePlayers()) {
            if (player.isDead) continue
            val feet = player.location.block
            if (feet.getRelative(BlockFace.DOWN).isSolid && kind(feet) == Spots.Kind.FREE) lastSafe[player.uniqueId] = player.location
        }
        for (grave in graves.values.toList()) {
            if (grave.lockLeft > 0) grave.lockLeft--
            if (grave.lastsLeft > 0) grave.lastsLeft--
            if (grave.lastsLeft == 0L) finish(grave) else label(grave)
            if (seconds % 60 == 0 && grave.id in graves) store.save(grave)
        }
    }

    /** The time ran out. The chunk might not be loaded, so wait for it. */
    private fun finish(grave: Grave) {
        if (grave.ending) return
        val world = grave.world() ?: return
        grave.ending = true
        grave.lastsLeft = 0
        world.getChunkAtAsync(grave.x shr 4, grave.z shr 4).whenComplete { chunk, _ ->
            if (!plugin.isEnabled || grave.id !in graves) return@whenComplete
            if (chunk == null) {
                grave.ending = false
                return@whenComplete
            }
            val drop = plugin.settings().dropAtEnd()
            remove(grave)
            if (drop) spill(grave)
            Bukkit.getPlayer(grave.owner)?.let {
                plugin.tell(it, plugin.settings().message(if (drop) "dropped" else "deleted", *tags(grave)))
            }
        }
    }

    private fun spill(grave: Grave) {
        val at = grave.middle() ?: return
        grave.items.forEach { at.world.dropItemNaturally(at, it.item()) }
        if (grave.xp > 0) at.world.spawn(at, ExperienceOrb::class.java) { it.experience = grave.xp }
    }

    /** Takes the grave out of the world. Its chunk has to be loaded. */
    private fun remove(grave: Grave) {
        graves.remove(grave.id)
        store.delete(grave)
        labels.remove(grave.id)?.remove()
        plugin.compass().forget(grave)
        val block = grave.world()?.getBlockAt(grave.x, grave.y, grave.z) ?: return
        if (block.type != Material.PLAYER_HEAD) return
        val wet = (block.blockData as? Waterlogged)?.isWaterlogged == true
        block.type = if (wet) Material.WATER else Material.AIR
    }

    // ---- the text above it ----

    private fun label(grave: Grave) {
        val world = grave.world() ?: return
        if (!world.isChunkLoaded(grave.x shr 4, grave.z shr 4)) return
        val block = world.getBlockAt(grave.x, grave.y, grave.z)
        // put the head back if something got rid of it
        if (block.type != Material.PLAYER_HEAD && (block.type in WET || block.isReplaceable)) place(grave, block)
        val text = labelText(grave)
        val old = labels[grave.id]
        if (old != null && old.isValid) return old.text(text)
        labels[grave.id] = spawnLabel(world, grave, text)
    }

    private fun spawnLabel(world: World, grave: Grave, text: Component): TextDisplay =
        world.spawn(Location(world, grave.x + 0.5, grave.y + 0.75, grave.z + 0.5), TextDisplay::class.java) {
            // made again each time the chunk loads, so none get left behind
            it.isPersistent = false
            it.billboard = Display.Billboard.CENTER
            it.text(text)
        }

    private fun labelText(grave: Grave): Component {
        val settings = plugin.settings()
        val name = unparsed("player", grave.ownerName)
        val lines = mutableListOf(settings.label("name", name))
        lines += when {
            grave.lockLeft > 0 -> settings.label("locked", name, unparsed("time", Times.show(grave.lockLeft)))
            grave.locked() -> settings.label("always-locked", name)
            else -> settings.label("open", name)
        }
        if (grave.lastsLeft > 0) lines += settings.label("ends", name, unparsed("time", Times.show(grave.lastsLeft)))
        return Component.join(net.kyori.adventure.text.JoinConfiguration.newlines(), lines)
    }

    // ---- small things ----

    fun tags(grave: Grave): Array<TagResolver> = arrayOf(
        unparsed("player", grave.ownerName), unparsed("x", grave.x.toString()), unparsed("y", grave.y.toString()),
        unparsed("z", grave.z.toString()), unparsed("world", grave.worldName()), unparsed("time", Times.show(grave.lockLeft)),
        unparsed("count", grave.items.sumOf { it.item().amount }.toString()), unparsed("xp", grave.xp.toString()))

    // once the death is finished, so a crash can't leave them with their things and a grave
    private fun saveSoon(player: Player) {
        Bukkit.getScheduler().runTask(plugin, Runnable { if (player.isOnline) player.saveData() })
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        lastSafe.remove(event.player.uniqueId)
    }

    private companion object {
        val WET = setOf(Material.WATER, Material.BUBBLE_COLUMN, Material.SEAGRASS, Material.TALL_SEAGRASS)
    }
}
