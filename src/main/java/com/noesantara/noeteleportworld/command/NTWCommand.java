package com.noesantara.noeteleportworld.command;

import com.noesantara.noeteleportworld.NoeTeleportWorld;
import com.noesantara.noeteleportworld.config.ConfigManager;
import com.noesantara.noeteleportworld.service.TeleportAccessService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Handles {@code /ntw allow|remove|reload}. Admin path only — never touched on
 * teleport. Player resolution is restricted to currently-online players so no
 * blocking offline-lookup I/O ever occurs.
 */
public final class NTWCommand implements TabExecutor {

    private final NoeTeleportWorld plugin;
    private final TeleportAccessService access;
    private final ConfigManager config;

    private static final String PERM_ADMIN = "noeteleportworld.admin";

    public NTWCommand(NoeTeleportWorld plugin, TeleportAccessService access, ConfigManager config) {
        this.plugin = plugin;
        this.access = access;
        this.config = config;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage(msg("No permission.", NamedTextColor.RED));
            return true;
        }
        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "allow" -> handleAllow(sender, args);
            case "remove" -> handleRemove(sender, args);
            case "reload" -> handleReload(sender);
            default -> sendUsage(sender);
        }
        return true;
    }

    private void handleAllow(CommandSender sender, String[] args) {
        // /ntw allow <player> <world> <seconds|perm>
        if (args.length != 4) {
            sender.sendMessage(msg("Usage: /ntw allow <player> <world> <seconds|perm>", NamedTextColor.YELLOW));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(msg("Player not online: " + args[1], NamedTextColor.RED));
            return;
        }
        World world = Bukkit.getWorld(args[2]);
        if (world == null) {
            sender.sendMessage(msg("World not found: " + args[2], NamedTextColor.RED));
            return;
        }

        String durationArg = args[3].toLowerCase(Locale.ROOT);
        if (durationArg.equals("perm") || durationArg.equals("permanent") || durationArg.equals("-1")) {
            access.allowPermanent(target.getUniqueId(), world.getName());
            sender.sendMessage(msg("Granted " + target.getName() + " PERMANENT access to "
                    + world.getName() + ".", NamedTextColor.GREEN));
            return;
        }

        long seconds;
        try {
            seconds = Long.parseLong(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage(msg("Seconds must be a number or 'perm'.", NamedTextColor.RED));
            return;
        }
        if (seconds <= 0) {
            sender.sendMessage(msg("Seconds must be positive (or use 'perm').", NamedTextColor.RED));
            return;
        }
        long max = config.maxAllowSeconds();
        if (seconds > max) {
            seconds = max;
            sender.sendMessage(msg("Clamped to max " + max + "s.", NamedTextColor.GRAY));
        }
        access.allow(target.getUniqueId(), world.getName(), seconds);
        sender.sendMessage(msg("Granted " + target.getName() + " access to "
                + world.getName() + " for " + seconds + "s.", NamedTextColor.GREEN));
    }

    private void handleRemove(CommandSender sender, String[] args) {
        // /ntw remove <player> <world>
        if (args.length != 3) {
            sender.sendMessage(msg("Usage: /ntw remove <player> <world>", NamedTextColor.YELLOW));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(msg("Player not online: " + args[1], NamedTextColor.RED));
            return;
        }
        boolean removed = access.remove(target.getUniqueId(), args[2]);
        if (removed) {
            sender.sendMessage(msg("Removed " + target.getName() + " access to " + args[2] + ".",
                    NamedTextColor.GREEN));
        } else {
            sender.sendMessage(msg("No grant found for " + target.getName() + " in " + args[2] + ".",
                    NamedTextColor.GRAY));
        }
    }

    private void handleReload(CommandSender sender) {
        config.reload();
        access.setProtectedWorlds(config.protectedWorlds());
        sender.sendMessage(msg("Reloaded. Protected worlds: "
                + String.join(", ", config.protectedWorlds()), NamedTextColor.GREEN));
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(msg("/ntw allow <player> <world> <seconds>", NamedTextColor.YELLOW));
        sender.sendMessage(msg("/ntw remove <player> <world>", NamedTextColor.YELLOW));
        sender.sendMessage(msg("/ntw reload", NamedTextColor.YELLOW));
    }

    private static Component msg(String text, NamedTextColor color) {
        return Component.text("[NTW] " + text, color);
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                       @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            return filter(List.of("allow", "remove", "reload"), args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if ((sub.equals("allow") || sub.equals("remove")) && args.length == 2) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                names.add(p.getName());
            }
            return filter(names, args[1]);
        }
        if ((sub.equals("allow") || sub.equals("remove")) && args.length == 3) {
            List<String> worlds = new ArrayList<>();
            for (World w : Bukkit.getWorlds()) {
                worlds.add(w.getName());
            }
            return filter(worlds, args[2]);
        }
        if (sub.equals("allow") && args.length == 4) {
            return filter(List.of("60", "300", "600", "3600", "perm"), args[3]);
        }
        return Collections.emptyList();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String o : options) {
            if (o.toLowerCase(Locale.ROOT).startsWith(lower)) {
                out.add(o);
            }
        }
        return out;
    }
}
