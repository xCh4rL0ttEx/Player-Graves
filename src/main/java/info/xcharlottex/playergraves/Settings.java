package info.xcharlottex.playergraves;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

/** Everything read from config.yml. Times are in seconds, -1 for forever. */
record Settings(long lockedFor, long lastsFor, boolean dropAtEnd, int xpPercent, boolean pvpGraves, int maxGraves,
                boolean compass, List<String> disabledWorlds, Component prefix, Component menuTitle, FileConfiguration config) {

    static final MiniMessage MINI = MiniMessage.miniMessage();

    static Settings from(FileConfiguration config) {
        long lasts = Times.parseOrForever(config.getString("lasts-for"), 1800);
        return new Settings(
                Times.parseOrForever(config.getString("locked-for"), 300),
                // a grave that's gone straight away would be no use
                lasts == 0 ? -1 : lasts,
                !"delete".equalsIgnoreCase(config.getString("when-time-runs-out")),
                Math.clamp(config.getInt("xp-percent"), 0, 100),
                config.getBoolean("pvp-graves"),
                Math.max(0, config.getInt("max-graves")),
                config.getBoolean("compass"),
                config.getStringList("disabled-worlds"),
                MINI.deserialize(config.getString("prefix", "")),
                MINI.deserialize(config.getString("menu-title", "Graves")),
                config);
    }

    Component message(String key, TagResolver... tags) {
        return MINI.deserialize(config.getString("messages." + key, key), tags);
    }

    Component label(String key, TagResolver... tags) {
        return MINI.deserialize(config.getString("label." + key, key), tags);
    }
}
