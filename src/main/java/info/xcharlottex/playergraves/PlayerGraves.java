package info.xcharlottex.playergraves;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class PlayerGraves extends JavaPlugin {

    private Settings settings;
    private Graves graves;
    private GraveCompass compass;

    @Override
    public void onEnable() {
        load();
        compass = new GraveCompass(this);
        graves = new Graves(this, new GraveStore(this));
        graves.start();
        getServer().getPluginManager().registerEvents(graves, this);
        getServer().getPluginManager().registerEvents(compass, this);
        getServer().getPluginManager().registerEvents(new Protection(graves), this);
        getServer().getPluginManager().registerEvents(new MenuListener(), this);

        PluginCommand command = getCommand("graves");
        if (command != null) command.setExecutor(new GraveCommands(this));
    }

    @Override
    public void onDisable() {
        if (graves != null) graves.stop();
    }

    void load() {
        saveDefaultConfig();
        reloadConfig();
        settings = Settings.from(getConfig());
    }

    Settings settings() {
        return settings;
    }

    Graves graves() {
        return graves;
    }

    GraveCompass compass() {
        return compass;
    }

    /** For Player Waypoints: where someone's graves are, newest first. */
    public List<Location> gravesOf(UUID player) {
        List<Location> found = new ArrayList<>();
        for (Grave grave : graves.of(player)) {
            Location at = grave.middle();
            if (at != null && !grave.ending) found.add(at);
        }
        return found;
    }

    void tell(CommandSender to, Component message) {
        to.sendMessage(Component.textOfChildren(settings.prefix(), Component.space(), message).colorIfAbsent(NamedTextColor.GRAY));
    }
}
