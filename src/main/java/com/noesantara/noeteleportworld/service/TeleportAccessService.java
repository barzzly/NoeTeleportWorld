package com.noesantara.noeteleportworld.service;

import com.noesantara.noeteleportworld.model.AccessEntry;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory access store. All operations are O(1) hash lookups; no scheduled
 * task runs, and no I/O happens on the teleport hot path. Expiry is evaluated
 * lazily whenever a grant is read, and expired entries are pruned on read.
 *
 * <p>Backed by {@link ConcurrentHashMap} so command execution and event
 * handling can safely touch it without external locking. World keys are the
 * lower-cased world name; player keys are {@link UUID}.
 */
public final class TeleportAccessService {

    /** player UUID -> (world-name-lower -> grant). */
    private final Map<UUID, Map<String, AccessEntry>> grants = new ConcurrentHashMap<>();

    /** Set of protected world names (lower-cased). Immutable per reload. */
    private volatile Set<String> protectedWorlds = Set.of();

    public void setProtectedWorlds(Set<String> worlds) {
        this.protectedWorlds = Set.copyOf(worlds);
    }

    public boolean isProtected(String worldName) {
        return protectedWorlds.contains(worldName.toLowerCase());
    }

    public Set<String> protectedWorlds() {
        return protectedWorlds;
    }

    /**
     * Grant temporary access.
     *
     * @param seconds duration in seconds; use a non-positive value together with
     *                {@link AccessEntry#PERMANENT} semantics is not supported here —
     *                callers wanting permanent access pass {@code Long.MAX_VALUE / 1000}
     *                is discouraged; use {@link #allowPermanent} instead.
     */
    public void allow(UUID player, String worldName, long seconds) {
        long expiresAt = System.currentTimeMillis() + seconds * 1000L;
        grants.computeIfAbsent(player, k -> new ConcurrentHashMap<>())
              .put(worldName.toLowerCase(), new AccessEntry(expiresAt));
    }

    public void allowPermanent(UUID player, String worldName) {
        grants.computeIfAbsent(player, k -> new ConcurrentHashMap<>())
              .put(worldName.toLowerCase(), new AccessEntry(AccessEntry.PERMANENT));
    }

    /** @return true if a grant existed and was removed. */
    public boolean remove(UUID player, String worldName) {
        Map<String, AccessEntry> worlds = grants.get(player);
        if (worlds == null) {
            return false;
        }
        boolean removed = worlds.remove(worldName.toLowerCase()) != null;
        if (worlds.isEmpty()) {
            grants.remove(player);
        }
        return removed;
    }

    /**
     * O(1) check on the teleport hot path. Prunes the entry if expired.
     *
     * @return true if the player currently holds a valid grant for the world
     */
    public boolean hasAccess(UUID player, String worldName) {
        Map<String, AccessEntry> worlds = grants.get(player);
        if (worlds == null) {
            return false;
        }
        String key = worldName.toLowerCase();
        AccessEntry entry = worlds.get(key);
        if (entry == null) {
            return false;
        }
        if (entry.isValid(System.currentTimeMillis())) {
            return true;
        }
        // lazy prune
        worlds.remove(key);
        if (worlds.isEmpty()) {
            grants.remove(player);
        }
        return false;
    }

    public AccessEntry peek(UUID player, String worldName) {
        Map<String, AccessEntry> worlds = grants.get(player);
        return worlds == null ? null : worlds.get(worldName.toLowerCase());
    }

    /** Wipe all grants (used on reload if desired). Cheap. */
    public void clearAll() {
        grants.clear();
    }
}
