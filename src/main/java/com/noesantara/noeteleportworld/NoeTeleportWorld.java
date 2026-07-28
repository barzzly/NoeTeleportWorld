package com.noesantara.noeteleportworld;

import com.noesantara.noeteleportworld.command.NTWCommand;
import com.noesantara.noeteleportworld.config.ConfigManager;
import com.noesantara.noeteleportworld.listener.TeleportListener;
import com.noesantara.noeteleportworld.service.TeleportAccessService;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * NoeTeleportWorld — protects configured worlds. Entry is blocked for players
 * without the bypass permission or a valid temporary grant, on every teleport
 * path (commands, plugins, portals).
 *
 * <p>Design constraints (see todo.md): zero DB queries, zero file reads, and
 * zero repeating tasks on the teleport hot path; all lookups are O(1) HashMap.
 * Grants live in memory only and reset on restart by design.
 */
public final class NoeTeleportWorld extends JavaPlugin {

    private TeleportAccessService accessService;
    private ConfigManager configManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.accessService = new TeleportAccessService();
        this.configManager = new ConfigManager(this);
        configManager.reload();
        accessService.setProtectedWorlds(configManager.protectedWorlds());

        getServer().getPluginManager().registerEvents(
                new TeleportListener(accessService, configManager), this);

        PluginCommand cmd = getCommand("ntw");
        if (cmd != null) {
            NTWCommand handler = new NTWCommand(this, accessService, configManager);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        } else {
            getLogger().severe("Command 'ntw' missing from plugin.yml; disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getLogger().info("NoeTeleportWorld enabled. Protected worlds: "
                + String.join(", ", configManager.protectedWorlds()));
    }

    @Override
    public void onDisable() {
        if (accessService != null) {
            accessService.clearAll();
        }
    }
}
