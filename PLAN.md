# ESP+ — Fabric mod for Minecraft 26.3 (client-side)

## Goal
Client-only Fabric mod that makes important things easy to track:
1. See players, hostile/passive mobs, dropped items and containers through walls
2. Hitbox around each target, visible through walls
3. Tracer line from the crosshair to each target
4. Name + health / item count shown above each target
5. Keybind-opened settings menu (Right Shift) for all configuration
6. Team list (friends get a custom color, marked with ★) and ignore list (hidden)
7. Spectator and invisible/vanished players are still tracked and labelled

## Pushback (read first)
- **Hunger: dropped.** A vanilla server sends food/saturation **only for your own player**. Other players' hunger never reaches your client, so no client mod can show it. Faking it would be wrong data.
- **Health: works, with a limit.** Health is synced in entity metadata, so `LivingEntity.getHealth()` works on vanilla/most servers. Some anti-cheat plugins spoof it (send 1 or a random value). Result is then wrong; nothing a client can do.
- **Chest contents: not available.** The client only knows a container block exists, not what is inside it, until it is opened.
- **Ban risk.** ESP counts as cheating on most multiplayer servers. Use on singleplayer, your own server, or where allowed.

## Approach (as built)
| Feature | How |
|---|---|
| Through walls | `GlowMixin`: `Minecraft.shouldEntityAppearGlowing` returns `true` for tracked entities. |
| Hitbox | Vanilla 26.3 `Gizmos.cuboid(...).setAlwaysOnTop()`; interpolated bounding box. |
| Tracers | `Gizmos.line(...)` from 1 block in front of the camera to the target center, always on top. |
| Labels | `Gizmos.billboardText` above the target: `Name  18.0 HP`, item name/count, container name. |
| Containers | Loaded chunk block entities re-scanned every second (`Container`), filtered by selected block entity type and cached per level. |
| Type filters | `EspFilters` builds the full mob registry list and the supported container list. `EspFilterScreen` is a scrollable checkbox list with All / None / Done. |
| Config | `config/esp.json`, saved from the settings screen. |
| Settings UI | `EspScreen`: two-column panel with General, Tracked Categories, Special Players, Rendering, Range, Team and Ignored sections. |
| HUD | `EspHud` panel: category states, feature states, special-player states, team/ignore counts, range. |
| Toggle | `V` key (Options → Controls → Misc). |
| Settings | `Right Shift` key (Options → Controls → Misc). |

Gizmos are emitted from `DebugRendererMixin` (tail of `DebugRenderer.emitGizmos`, runs every frame). No custom render pipeline needed.

Colors: players are green → red by health (team color overrides), spectators purple, invisible/vanished pink, hostile red, passive green, items yellow, containers orange.

## Settings screen
- General: Enabled, HUD
- Tracked Categories: Players, Hostile mobs, Passive mobs, Dropped items, Containers
- Special Players: Spectators, Invisible / vanished
- Rendering: Box, Tracer, Labels, Glow
- Trace Range: 8–128 blocks
- Team / Friends: add/remove names, cycle highlight color
- Ignored Players: add/remove names
- Mob / Container Filters: scrollable, searchable checkbox lists of every mob and supported container type
- Team and ignore lists cannot contain the same name at once.

## Keys
```
V        toggle ESP on/off
RShift   open/close settings screen
```

## Stack
- Minecraft **26.3**, unobfuscated (Mojang names, no Yarn/intermediary)
- Fabric Loader **0.20.x**, Fabric API **0.169.x+26.3**
- Loom plugin `net.fabricmc.fabric-loom` (non-remap), Gradle 9.x wrapper
- **Java 25** required.

## Layout
```
Esp/
  build.gradle, settings.gradle, gradle.properties, gradlew(.bat)
  src/main/resources/fabric.mod.json, esp.mixins.json
  src/main/java/esp/
    EspClient.java               init, keybinds, tracking + gizmo rendering
    EspConfig.java               config load/save, categories, team/ignore lists, type filters
    EspCategory.java             tracked category definitions + colors
    EspFilters.java              registry-backed mob list and container type list
    EspFilterScreen.java         scrollable checkbox list screen
    EspScreen.java               keybind-opened settings screen
    EspHud.java                  on-screen status panel
    mixin/DebugRendererMixin.java per-frame hook
    mixin/GlowMixin.java          through-walls outline
```

## Build / install
```
$env:JAVA_HOME='C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot'
.\gradlew.bat build
```
Jar: `build/libs/esp-plus-1.1.2.jar` → `.minecraft/mods` with Fabric Loader 0.20.1+ and Fabric API for 26.3.
Test in dev: `.\gradlew.bat runClient`.

## Risks / unknowns
- Glow outline fails if a server/other mod overrides outline rendering, or with shaders (Iris) active.
- Container scan only sees loaded chunks; unloaded chests are unknown to any client mod.

## Done when
`gradlew build` produces a jar; in a 26.3 world all categories show, `RShift` opens the settings screen, and team/ignore/special-player settings apply.
