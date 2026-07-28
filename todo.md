# Update Requirement - NoeTeleportWorld

## Platform Target

### Supported Platforms

* Paper 1.21.1
* Purpur 1.21.1
* Java 21

### Build Configuration

* Gradle Kotlin DSL atau Maven
* Compile against Paper API 1.21.1
* Gunakan paperweight-userdev (jika Gradle)

### Plugin Metadata

Name:

```text
NoeTeleportWorld
```

Main Class:

```text
com.noesantara.noeteleportworld.NoeTeleportWorld
```

Version:

```text
1.0.0
```

Author:

```text
Noesantara
```

API Version:

```yaml
api-version: '1.21'
```

### Compatibility Requirements

Plugin harus bekerja dengan:

* EssentialsX `/tp`
* EssentialsX `/warp`
* Multiverse-Core
* CMI
* Vanilla commands
* Portal teleport
* Plugin teleport lainnya yang menggunakan Bukkit/Paper teleport API

### Required Event Hooks

Wajib menangani:

```java
PlayerTeleportEvent
```

Opsional (recommended):

```java
PlayerPortalEvent
```

Karena sebagian plugin dan portal Nether/End dapat memicu teleport melalui portal event.

### Bypass Permission

Tambahkan bypass bawaan:

```text
noeteleportworld.bypass
```

Jika player memiliki permission tersebut:

```text
Selalu boleh masuk ke protected world.
```

Tanpa perlu akses sementara.

### Plugin Commands

```text
/ntw allow <player> <world> <seconds>
/ntw remove <player> <world>
/ntw reload
```

### Performance Goal

Server target:

```text
100-300 player online
```

Requirement:

```text
0 database query saat teleport
0 file read saat teleport
0 repeating task per tick
O(1) lookup menggunakan HashMap
```

### Package Structure

```text
com.noesantara.noeteleportworld

├── NoeTeleportWorld
├── command
│   └── NTWCommand
├── listener
│   └── TeleportListener
├── service
│   └── TeleportAccessService
├── config
│   └── ConfigManager
└── model
    └── AccessEntry
```

### Release Target

```text
Paper 1.21.1
Java 21
Production Ready
```

Kalau servermu memang **Paper/Purpur 1.21.1**, aku juga menyarankan agent menambahkan pengecekan **`PlayerTeleportEvent.TeleportCause.COMMAND`**, **PLUGIN**, **END_PORTAL**, **NETHER_PORTAL**, dan **UNKNOWN**, supaya player tidak bisa bypass proteksi lewat plugin lain atau portal.
