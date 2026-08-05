# Saddlefree Horses

A small Minecraft Java **Fabric** mod that lets players ride and directly control more animals without saddles, plus a lightweight named-waypoint compass system.

Project path: `/Users/daniel/Desktop/dev/saddlefree-horses`

> **History:** This started from the official Fabric example mod template (`https://github.com/FabricMC/fabric-example-mod.git`) and was retargeted from the template's defaults to Java 21 / Minecraft 1.21.x. It has since moved to Minecraft 1.21.9 and gained a compass feature beyond the original "saddle-free horses" scope.
>
> **`plan.md` is obsolete** — it was the early rideable-common-animals design doc and is no longer used. Trust the code, `gradle.properties`, `README.md`, and `CLAUDE.md` for current behavior.

## Target Platform

- Minecraft `1.21.9`, Java `21`
- Fabric Loader `0.19.3`, Fabric Loom `1.17-SNAPSHOT`, Fabric API `0.134.1+1.21.9`
- **Official Mojang mappings** (`loom.officialMojangMappings()`) — class/method names in mixins are Mojang names (e.g. `AbstractHorse`, `mobInteract`), not Yarn.
- Mixin compatibility level `JAVA_21`.

## Identity

- Mod id: `saddlefree_horses`
- Base package: `dev.daniel.saddlefreehorses`
- Entrypoint: `dev.daniel.saddlefreehorses.SaddlefreeHorses` (`ModInitializer`)
- Environment: `*` (client + server)
- License: CC0-1.0

## Features

### Saddle-free riding & control (`.../mixin/`)

- `AbstractHorseMixin` — tamed horses, donkeys, mules controllable without a saddle; adds llama control.
- `PigMixin` — adult pigs mountable/controllable without saddle or carrot-on-a-stick.
- `AnimalMixin` — adds mounting + horse-style control to cows and sheep (no vanilla ride behavior).
- `MobMixin`, `LivingEntityMixin` — shared riding/control hooks.
- `RideableAnimals` — shared helper: supported `EntityType`s, adult-only checks, mounted speed/jump constants, ridden-input math.
- Vanilla interactions win first (milking, shearing, feeding/breeding). Baby animals do not mount.

### Animal chests

- Any mountable animal can carry a 15-slot chest (like a donkey): right-click with a chest to attach, sneak + right-click to open.
- Plain horses reuse vanilla `AbstractHorse` inventory (via `AbstractHorseMixin`). Cow/sheep/pig use a custom `SimpleContainer` + `AnimalChestMenu`/`AnimalChestScreen` (`AnimalMixin`, `ModMenus`, `AnimalChest`, `SaddlefreeChestAnimal`); death-drops via `LivingEntityMixin`. Donkeys/mules/llamas keep vanilla chests.

### Boat speed

- `/setspeed` also scales boat/raft speed via `AbstractBoatMixin` (scales `AbstractBoat.controlBoat` thrust by `MountSpeed`). Reuses the existing sync.

### Compass waypoint system

- `CompassCommands` — Brigadier commands to save/select named locations.
- `CompassLocationStore` — per-player `SavedData` persisting named `GlobalPos` waypoints + active selection.
- `CompassTargeting` — retargets a vanilla compass to the active waypoint via the `LodestoneTracker` component; tags managed compasses.
- `CompassStarterItems` — gives a compass on first join / on death-respawn.
- `CompassItemMixin` — hooks compass item behavior.

## Build & Test

```sh
./gradlew build
```

Output jar: `build/libs/saddlefree_horses-<mod_version>.jar`.

**Before producing a new playable jar, increment `mod_version` in `gradle.properties`** so the artifact gets a new filename (e.g. `1.0.4` → `1.0.5`) instead of overwriting/reusing an older jar. This preserves older jars for rollback/testing.

Test in a Fabric 1.21.9 Modrinth instance with Fabric API installed alongside the built jar.

## Conventions

- Indentation is **tabs** (match existing files).
- New mixins must be registered in `src/main/resources/saddlefree_horses.mixins.json` (package `dev.daniel.saddlefreehorses.mixin`).
- Keep server/client compatibility in mind (environment `*`).

## User Preference

The user writes feature specs and wants the coding agent to do most of the implementation. Keep changes small and explain test steps clearly.
