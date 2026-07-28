# NoeTeleportWorld

Paper/Purpur plugin that protects worlds from unauthorized teleport entry. Blocks
every teleport path — commands, plugins, portals — unless the player has a bypass
permission or a valid access grant.

- **Platform:** Paper / Purpur 1.21.1
- **Java:** 21
- **Version:** 1.0.0
- **Author:** Noesantara

## Features

- Blocks entry to protected worlds on **all** teleport causes: `COMMAND`
  (EssentialsX `/tp`, `/warp`, CMI, Multiverse-Core, vanilla), `PLUGIN`,
  `NETHER_PORTAL`, `END_PORTAL`, `UNKNOWN`.
- Also hooks `PlayerPortalEvent` for portal setups that fire it instead of a
  teleport event.
- Runs at `HIGHEST` priority — final say on entry, no plugin/portal bypass.
- Temporary **and** permanent per-world grants.
- Permission-based bypass for staff/VIP.
- Built for 100–300 players online with **zero** hot-path overhead.

## Performance

Designed for a busy server. On every teleport:

- **0** database queries
- **0** file reads
- **0** repeating tasks / per-tick work
- **O(1)** `HashMap` lookup

Config is parsed once at load/reload. Grant expiry is evaluated lazily — expired
entries are pruned only when read, so no cleanup task runs. Grants live in memory
only and reset on restart (matches the "0 file read" design goal). Use the bypass
permission for access that must survive restarts.

## Installation

1. Drop `NoeTeleportWorld-1.0.0.jar` into `plugins/`.
2. Start the server once — this generates `plugins/NoeTeleportWorld/config.yml`.
3. Edit `protected-worlds` in the config.
4. Run `/ntw reload`.

## Commands

| Command | Description |
|---------|-------------|
| `/ntw allow <player> <world> <seconds>` | Grant temporary access (clamped to `max-allow-seconds`). |
| `/ntw allow <player> <world> perm` | Grant permanent access (also accepts `permanent` or `-1`). |
| `/ntw remove <player> <world>` | Revoke a grant. |
| `/ntw reload` | Reload config and re-apply protected worlds. |

Player argument resolves online players only (no blocking offline lookup).

## Permissions

| Permission | Default | Description |
|------------|---------|-------------|
| `noeteleportworld.admin` | `op` | Access to `/ntw` management commands. |
| `noeteleportworld.bypass` | `false` | Always allowed into protected worlds without a grant. |

### Access precedence

A player may enter a protected world if **either**:

1. They have `noeteleportworld.bypass` (applies to all protected worlds, survives
   restarts via your permission plugin), **or**
2. They hold a valid grant from `/ntw allow` (per-world, memory-only).

Otherwise entry is cancelled and the deny message is shown.

## Configuration (`config.yml`)

```yaml
# Worlds that block entry unless the player has bypass or a grant.
# Case-insensitive; matches the world folder/name.
protected-worlds:
  - world_vip
  - world_event

# Max duration (seconds) accepted by /ntw allow. Larger values are clamped.
# 86400 = 24 hours.
max-allow-seconds: 86400

messages:
  # MiniMessage format: https://docs.advntr.dev/minimessage/format.html
  deny-entry: "<red>You do not have access to this world.</red>"
```

## Compatibility

Works alongside EssentialsX (`/tp`, `/warp`), Multiverse-Core, CMI, vanilla
commands, and any plugin using the Bukkit/Paper teleport API — the listener runs
after them and enforces the final entry decision.

## Building from source

Requires JDK 21.

```bash
./gradlew build
```

Output: `build/libs/NoeTeleportWorld-1.0.0.jar`.

## Project structure

```
com.noesantara.noeteleportworld
├── NoeTeleportWorld          # plugin bootstrap
├── command/NTWCommand        # /ntw + tab-complete
├── listener/TeleportListener # PlayerTeleportEvent + PlayerPortalEvent
├── service/TeleportAccessService # in-memory O(1) grant store
├── config/ConfigManager      # cached config, no hot-path reads
└── model/AccessEntry         # immutable grant with lazy expiry
```

## License

Provided as-is by Noesantara.
