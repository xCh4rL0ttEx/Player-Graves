package info.xcharlottex.playergraves;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/** Keeps each grave in its own file, so one broken file can't lose the rest. */
final class GraveStore {

    private final PlayerGraves plugin;
    private final Path folder;

    GraveStore(PlayerGraves plugin) {
        this.plugin = plugin;
        this.folder = plugin.getDataFolder().toPath().resolve("graves");
    }

    private Path file(UUID id) {
        return folder.resolve(id + ".yml");
    }

    /** True if it's safely on the disk. */
    boolean save(Grave grave) {
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("owner", grave.owner.toString());
        yml.set("name", grave.ownerName);
        yml.set("world", grave.world);
        yml.set("x", grave.x);
        yml.set("y", grave.y);
        yml.set("z", grave.z);
        yml.set("made", grave.made);
        yml.set("lock-left", grave.lockLeft);
        yml.set("lasts-left", grave.lastsLeft);
        yml.set("xp", grave.xp);
        List<String> items = new ArrayList<>();
        for (Grave.Kept kept : grave.items) {
            items.add(kept.slot() + " " + Base64.getEncoder().encodeToString(kept.item().serializeAsBytes()));
        }
        yml.set("items", items);
        try {
            Files.createDirectories(folder);
            // written next to it first, so a crash can't leave half a file
            Path temp = folder.resolve(grave.id + ".tmp");
            Files.writeString(temp, yml.saveToString());
            Files.move(temp, file(grave.id), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            plugin.getLogger().severe("Couldn't save the grave of " + grave.ownerName + ": " + e.getMessage());
            return false;
        }
    }

    void delete(Grave grave) {
        try {
            Files.deleteIfExists(file(grave.id));
        } catch (IOException e) {
            plugin.getLogger().severe("Couldn't delete the grave of " + grave.ownerName + ": " + e.getMessage());
        }
    }

    List<Grave> load() {
        List<Grave> graves = new ArrayList<>();
        if (!Files.isDirectory(folder)) return graves;
        try (Stream<Path> files = Files.list(folder)) {
            for (Path path : files.filter(f -> f.toString().endsWith(".yml")).toList()) {
                try {
                    graves.add(read(path));
                } catch (IOException | InvalidConfigurationException | RuntimeException e) {
                    // the file is left alone, so nothing in it is lost
                    plugin.getLogger().severe("Couldn't read the grave in " + path.getFileName() + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Couldn't read the graves folder: " + e.getMessage());
        }
        return graves;
    }

    private static Grave read(Path path) throws IOException, InvalidConfigurationException {
        YamlConfiguration yml = new YamlConfiguration();
        yml.loadFromString(Files.readString(path));
        String name = path.getFileName().toString();
        Grave grave = new Grave(UUID.fromString(name.substring(0, name.length() - 4)),
                UUID.fromString(yml.getString("owner", "")), yml.getString("name", "?"), yml.getString("world", ""),
                yml.getInt("x"), yml.getInt("y"), yml.getInt("z"), yml.getLong("made"));
        grave.lockLeft = yml.getLong("lock-left");
        grave.lastsLeft = yml.getLong("lasts-left");
        grave.xp = yml.getInt("xp");
        for (String line : yml.getStringList("items")) {
            int space = line.indexOf(' ');
            ItemStack item = ItemStack.deserializeBytes(Base64.getDecoder().decode(line.substring(space + 1)));
            grave.items.add(new Grave.Kept(item, Integer.parseInt(line.substring(0, space))));
        }
        return grave;
    }
}
