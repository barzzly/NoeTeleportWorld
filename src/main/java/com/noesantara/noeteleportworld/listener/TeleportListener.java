package com.noesantara.noeteleportworld.listener;

import com.noesantara.noeteleportworld.config.ConfigManager;
import com.noesantara.noeteleportworld.service.TeleportAccessService;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Enforces protected-world entry on every teleport path.
 *
 * <p>Handles {@link PlayerTeleportEvent} — which covers all
 * {@link PlayerTeleportEvent.TeleportCause} values: COMMAND (EssentialsX /tp,
 * CMI, Multiverse, vanilla /tp), PLUGIN (any plugin using the teleport API),
 * END_PORTAL, NETHER_PORTAL, UNKNOWN, etc. — and {@link PlayerPortalEvent},
 * which some setups fire instead of a teleport event for portal traversal.
 *
 * <p>Priority is HIGHEST + ignoreCancelled so this runs after other plugins'
 * logic but still gets the final say on entry into a protected world.
 * The bypass permission short-circuits before any map lookup.
 */
public final class TeleportListener implements Listener {

    private final TeleportAccessService access;
    private final ConfigManager config;

    private static final String BYPASS_PERMISSION = "noeteleportworld.bypass";

    public TeleportListener(TeleportAccessService access, ConfigManager config) {
        this.access = access;
        this.config = config;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getTo() == null) {
            return;
        }
        World dest = event.getTo().getWorld();
        if (dest == null) {
            return;
        }
        Player player = event.getPlayer();
        if (isDenied(player, dest)) {
            event.setCancelled(true);
            player.sendMessage(config.denyMessage());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent event) {
        if (event.getTo() == null) {
            return;
        }
        World dest = event.getTo().getWorld();
        if (dest == null) {
            return;
        }
        Player player = event.getPlayer();
        if (isDenied(player, dest)) {
            event.setCancelled(true);
            player.sendMessage(config.denyMessage());
        }
    }

    /**
     * @return true if the player must be blocked from entering {@code dest}.
     *         Fast path: non-protected world returns immediately; bypass
     *         permission returns immediately without any map lookup.
     */
    private boolean isDenied(Player player, World dest) {
        String worldName = dest.getName();
        if (!access.isProtected(worldName)) {
            return false;
        }
        if (player.hasPermission(BYPASS_PERMISSION)) {
            return false;
        }
        return !access.hasAccess(player.getUniqueId(), worldName);
    }
}
