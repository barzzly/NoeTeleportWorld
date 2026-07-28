package com.noesantara.noeteleportworld.config;

import com.noesantara.noeteleportworld.NoeTeleportWorld;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Loads and caches config values once. Nothing here is read on the teleport
 * hot path — the listener reads only pre-parsed fields held in memory.
 * {@link #reload()} re-reads config.yml and re-parses everything.
 */
public final class ConfigManager {

    private final NoeTeleportWorld plugin;
    private final MiniMessage mini = MiniMessage.miniMessage();

    private Set<String> protectedWorlds = Set.of();
    private Component denyMessage = Component.empty();
    private long maxAllowSeconds = 86400L; // clamp for /ntw allow, prevents overflow abuse

    public ConfigManager(NoeTeleportWorld plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        plugin.reloadConfig();
        FileConfiguration cfg = plugin.getConfig();

        List<String> worlds = cfg.getStringList("protected-worlds");
        Set<String> parsed = new HashSet<>(worlds.size());
        for (String w : worlds) {
            if (w != null && !w.isBlank()) {
                parsed.add(w.toLowerCase());
            }
        }
        this.protectedWorlds = Set.copyOf(parsed);

        String deny = cfg.getString("messages.deny-entry",
                "<red>You do not have access to this world.</red>");
        this.denyMessage = mini.deserialize(deny);

        this.maxAllowSeconds = Math.max(1L, cfg.getLong("max-allow-seconds", 86400L));
    }

    public Set<String> protectedWorlds() {
        return protectedWorlds;
    }

    public Component denyMessage() {
        return denyMessage;
    }

    public long maxAllowSeconds() {
        return maxAllowSeconds;
    }
}
