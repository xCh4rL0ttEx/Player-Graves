package info.xcharlottex.playergraves;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One grave. Times are seconds left, -1 for forever. */
final class Grave {

    /** An item and the inventory slot it came from, or -1. */
    record Kept(ItemStack item, int slot) {
    }

    final UUID id;
    final UUID owner;
    final String ownerName;
    final String world;
    final int x;
    final int y;
    final int z;
    final long made;
    long lockLeft;
    long lastsLeft;
    int xp;
    List<Kept> items = new ArrayList<>();
    // its time ran out and it's waiting for the chunk to load
    boolean ending;

    Grave(UUID id, UUID owner, String ownerName, String world, int x, int y, int z, long made) {
        this.id = id;
        this.owner = owner;
        this.ownerName = ownerName;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.made = made;
    }

    boolean locked() {
        return lockLeft != 0;
    }

    /** Null if the world isn't loaded. */
    World world() {
        NamespacedKey key = NamespacedKey.fromString(world);
        return key == null ? null : Bukkit.getWorld(key);
    }

    /** The middle of its block, or null if the world isn't loaded. */
    Location middle() {
        World in = world();
        return in == null ? null : new Location(in, x + 0.5, y + 0.25, z + 0.5);
    }

    boolean isAt(World in, int x, int y, int z) {
        return this.x == x && this.y == y && this.z == z && in.getKey().toString().equals(world);
    }

    String worldName() {
        World in = world();
        return switch (world) {
            case "minecraft:overworld" -> "the Overworld";
            case "minecraft:the_nether" -> "the Nether";
            case "minecraft:the_end" -> "the End";
            default -> in == null ? world : in.getName();
        };
    }
}
