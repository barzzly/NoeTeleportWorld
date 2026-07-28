package com.noesantara.noeteleportworld.model;

/**
 * Immutable temporary-access grant for a single (player, world) pair.
 *
 * <p>{@code expiresAt} is an absolute epoch-millis timestamp. A value of
 * {@link #PERMANENT} means the grant never expires (used for admin-set
 * permanent allowances). Expiry is evaluated lazily at teleport time — there
 * is no scheduled cleanup task, so this class stays a plain value holder.
 */
public final class AccessEntry {

    /** Sentinel expiry value meaning "never expires". */
    public static final long PERMANENT = Long.MAX_VALUE;

    private final long expiresAt;

    public AccessEntry(long expiresAt) {
        this.expiresAt = expiresAt;
    }

    public long expiresAt() {
        return expiresAt;
    }

    /**
     * @param now current epoch millis (pass {@code System.currentTimeMillis()})
     * @return {@code true} if this grant is still valid at {@code now}
     */
    public boolean isValid(long now) {
        return expiresAt == PERMANENT || now < expiresAt;
    }

    /** @return remaining seconds until expiry, or -1 if permanent */
    public long remainingSeconds(long now) {
        if (expiresAt == PERMANENT) {
            return -1;
        }
        long ms = expiresAt - now;
        return ms > 0 ? ms / 1000L : 0;
    }
}
