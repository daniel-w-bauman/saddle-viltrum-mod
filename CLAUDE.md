# CLAUDE.md

Guidance for Claude Code working in this repository. See `AGENTS.md` for the project overview. (`plan.md` is obsolete historical design notes — do not use it as a source of truth.)

## What this is

**Saddlefree Horses** is a small Minecraft Java **Fabric** mod. It lets players ride and directly control more animals without saddles, and adds a lightweight named-waypoint compass system.

- Mod id: `saddlefree_horses`
- Base package: `dev.daniel.saddlefreehorses`
- Entrypoint: `dev.daniel.saddlefreehorses.SaddlefreeHorses` (`ModInitializer`)
- License: CC0-1.0

### Target platform

- Minecraft `1.21.9`, Java `21` (compile release 21, `JAVA_21` mixin compat level)
- Fabric Loader `0.19.3`, Fabric Loom `1.17-SNAPSHOT`, Fabric API `0.134.1+1.21.9`
- Uses **official Mojang mappings** (`loom.officialMojangMappings()`), so class/method names in mixins are Mojang names (e.g. `AbstractHorse`, `mobInteract`), not Yarn.

> Note: `AGENTS.md` references Minecraft 1.21.8 / an early "no compass yet" plan. The repo has since moved to 1.21.9 and the compass feature is implemented. Trust the code and `gradle.properties` over the older handoff prose.

## Features

### Saddle-free / control mixins (`.../mixin/`)
- `AbstractHorseMixin` — tamed horses, donkeys, mules controllable without a saddle; adds llama control.
- `PigMixin` — adult pigs mountable/controllable without saddle or carrot-on-a-stick.
- `AnimalMixin` — adds mounting + horse-style control to cows and sheep (animals with no vanilla ride behavior).
- `MobMixin`, `LivingEntityMixin` — shared riding/control hooks.
- `RideableAnimals` — shared helper: which `EntityType`s are supported, adult-only checks, mounted speed/jump constants, ridden-input math. Keep movement math here to avoid copy-paste across mixins.
- Vanilla interactions take priority: milking cows, shearing sheep, feeding/breeding all win before mounting. Baby animals do not mount.

### Animal chests (`AnimalChest`, `AnimalChestMenu`, `ModMenus`, `SaddlefreeChestAnimal`, client `AnimalChestScreen`)
- Any mountable animal can carry a 15-slot chest (3 × `AnimalChest.COLUMNS`), matching a vanilla donkey. Attach by right-clicking with a chest; open by sneak + right-click.
- **Plain horses** reuse vanilla's own `AbstractHorse` inventory: `AbstractHorseMixin` sets a `hasChest` flag, overrides `getInventoryColumns` to return 5, and equips/saves/drops via vanilla infra (`createInventory`, `HorseInventoryMenu`). No custom UI needed for horses.
- **Cow / sheep / pig** have no vanilla inventory, so `AnimalMixin` (implements `SaddlefreeChestAnimal`) holds a lazily-created 15-slot `SimpleContainer`, and opens the custom `AnimalChestMenu` (registered via `ModMenus`, rendered by `AnimalChestScreen`). NBT save/load and death-drops go through `AnimalChest` helpers; the drop hook lives in `LivingEntityMixin.dropEquipment`.
- **Donkeys, mules, llamas** already support chests in vanilla and are deliberately left alone (they override `getInventoryColumns`, so the horse mixin never touches them; `AnimalChest.canCarryChest` excludes llamas).

### Boat speed (`AbstractBoatMixin`)
- The `/setspeed` multiplier also scales boat/raft speed. `AbstractBoatMixin` uses `@ModifyArgs` on the `Vec3.add(DDD)` thrust call in `AbstractBoat.controlBoat` to scale the per-tick acceleration by `MountSpeed.getMultiplier()`. Reuses the existing `MountSpeed` client sync — no new networking.

### Mount speed multiplier (`/setspeed`)
- `MountSpeed` — holds the active multiplier for the current side (server or client).
- `MountSpeedStore` — world `SavedData` persisting the value; default `1.0`, clamped `0.1`–`10.0`.
- `MountSpeedSync` / `MountSpeedPayload` — S2C sync. **Required:** ridden mounts are simulated on the rider's client, so both sides must hold the same value or the rider rubber-bands. Sent on join and on every `/setspeed`.
- `MountSpeedCommands` — `/setspeed <n>` sets it world-wide (permission level 2); bare `/setspeed` reports it.
- Speed and jump scale linearly and together. Speed is applied in the `getRiddenSpeed` hooks; jump in the `getJumpPower(F)F` hook in `LivingEntityMixin` (horse family) and in `RideableAnimals.executeJump` (pig/cow/sheep).
- `MountFallProtection` — cancels fall damage for a player-ridden mount and its rider via Fabric's `ALLOW_DAMAGE` event. Uses the event rather than a `causeFallDamage` mixin because both `AbstractHorse` and `Player` override that method. Dismounting mid-air is intentionally unprotected.
- `SaddlefreeHorsesClient` (in `src/client/java`) — client entrypoint, exists only to receive the sync packet.

### Compass waypoint system (plain classes, no mixin except `CompassItemMixin`)
- `CompassCommands` — Brigadier commands to save/select named locations.
- `CompassLocationStore` — per-player `SavedData` persisting named `GlobalPos` waypoints + active selection.
- `CompassTargeting` — retargets a vanilla compass to the active waypoint via `LodestoneTracker` component; tags managed compasses.
- `CompassStarterItems` — gives a compass on first join / on death-respawn.
- `CompassItemMixin` — hooks compass item behavior.

## Build & run

```sh
./gradlew build
```

Output jar: `build/libs/saddlefree_horses-<mod_version>.jar`.

**Before producing a new playable jar, bump `mod_version` in `gradle.properties`** so the filename changes (e.g. `1.0.4` → `1.0.5`) instead of overwriting older jars — the user keeps old jars for rollback/testing.

Test in a Fabric 1.21.9 instance (Modrinth) with Fabric API installed alongside the built jar.

## Conventions

- Indentation is **tabs** (match existing files).
- New mixins must be registered in `src/main/resources/saddlefree_horses.mixins.json` (package is `dev.daniel.saddlefreehorses.mixin`).
- The mod is environment `*` (both client and server); keep server/client compatibility in mind.
- Keep changes small and self-contained; the user writes feature specs and prefers Claude to do the implementation with clear test steps.
