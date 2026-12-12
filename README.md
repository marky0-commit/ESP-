# ESP+

Client-side Fabric mod for **Minecraft 26.3** that tracks players, mobs, dropped items and containers through walls.

## Features

- **Players** — box, tracer and label with health; color shifts green → red by health.
- **Hostile mobs** — red boxes and tracers.
- **Passive mobs** — green boxes and tracers.
- **Per-type mob filter** — checkbox list of every mob type; track only the ones you choose.
- **Dropped items** — yellow label with item name and stack count.
- **Containers** — chests, barrels, shulker boxes, hoppers and other container blocks, scanned from loaded chunks once per second.
- **Per-type container filter** — checkbox list of chest, trapped chest, barrel, shulker box, hopper, dispenser, dropper, furnace, smoker, blast furnace, brewing stand, crafter, chiseled bookshelf, shelf and decorated pot.
- **Spectators and invisible/vanished players** — still tracked, labeled `[SPEC]` or `[VANISH]`.
- **Team list** — add friends to get a custom highlight color and a `★` marker.
- **Ignore list** — hide specific players completely.
- **HUD status panel** — compact overview of all active settings.

Each target can show a hitbox, tracer, label and glow outline independently. Trace range is adjustable from 8 to 128 blocks.

## Controls

| Key | Action |
| --- | --- |
| `V` | Toggle ESP on/off |
| `Right Shift` | Open/close the settings screen |

Both keys can be rebound in **Options → Controls → Misc**.

## Settings screen

Open with `Right Shift`:

- **General** — master toggle, HUD
- **Tracked categories** — players, hostile mobs, passive mobs, dropped items, containers
- **Mob / container filters** — `Mobs...` and `Containers...` open scrollable, searchable checkbox lists (All / None / Done)
- **Special players** — spectators, invisible / vanished
- **Rendering** — box, tracer, labels, glow
- **Trace range** — slider, 8–128 blocks
- **Team / friends** — add or remove names, cycle highlight color
- **Ignored players** — add or remove names

Settings are stored in `config/esp.json`.

## Install

1. Install **Fabric Loader 0.20.1+** for Minecraft **26.3**.
2. Install **Fabric API** for 26.3.
3. Use **Java 25**.
4. Put `esp-plus-1.1.2.jar` into `.minecraft/mods`.
5. Launch the game.

## Build

```bash
# Windows
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot
gradlew.bat build
```

The jar is written to `build/libs/esp-plus-1.1.2.jar`.

## Compatibility

- Minecraft **26.3**
- Fabric Loader **0.20.1+**
- Fabric API for 26.3
- Java **25**

Glow outlines may not work with shader packs such as Iris.

## Disclaimer

ESP gives an unfair advantage and counts as cheating on most multiplayer servers. Use it only in singleplayer, on your own server, or where the server allows it. You are responsible for any consequences.

Some servers never send vanished or spectator players to normal clients. If the server does not send the entity, no client mod can display it.

## License

[MIT](LICENSE) © 2026 Mark Harvey Dolera
