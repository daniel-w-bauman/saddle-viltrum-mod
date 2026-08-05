# Viltrumite Mode Plan

## Progress

- Phase 1: Complete. Command and session state foundation builds successfully.
- Phase 2: Complete. Active players cancel server-side damage, clear fire, reset fall distance, and keep survival/adventure flight permission.
- Phase 3: Complete. Client input sync and server-authoritative forward flight boost build successfully.
- Phase 4: Complete. Bare-hand instant mining/drop eligibility and speed-triggered impact block breaking build successfully.
- Phase 5: Complete. Bare-hand ordinary mob one-shot and high boss damage build successfully.
- Phase 6: Complete. README updated, `mod_version` bumped to 1.0.9, and the final jar builds successfully.
- Follow-up tuning: Complete. Thrust now uses fall-flying pose with fixed look-direction propulsion only while already flying, instant mining works while holding items, and sprint-held punches burst-break blocks even when collision has stopped player motion.
- Boost transition fix: Complete. Server now enters fall-flying only once per boost, avoids per-tick ability resync, and only snaps back to hover when an active boost actually ends.
- Propulsion experiment: Complete. Boost no longer calls vanilla fall-flying start/stop; it directly holds the fall-flying visual flag and applies continuous fixed look-direction velocity, like chained firework propulsion without real fireworks.
- Propulsion physics fix: Complete. Active boost now overrides server-side travel, bypassing vanilla elytra glide/gravity so motion follows the look direction at fixed speed.
- Client movement fix: Complete. Local player now applies the fixed look-direction boost client-side while holding flying + forward + sprint, so pitch/yaw changes immediately control powered motion.
- Boost ramp tuning: Complete. Viltrumite boost now accelerates over about 10 seconds from a fast start to the previous top speed.
- Terrain tunneling fix: Complete. Active boost now automatically breaks a short player-sized tunnel ahead so rough holes are less likely to catch the player.
- Tunnel ray fix: Complete. Boost packets now include the client's current eye position and look vector every boost tick, and the server carves from that ray instead of relying on corrected server position.
- Crosshair target tunnel fix: Complete. Boost packets now include the client's block hit target, and the server carves around that exact target to avoid parallel offset tunnels.
- Wide target tunnel fix: Complete. Boost tunneling now anchors on the client's looked-at block and carves an explicit 3x3 tunnel forward from that block.
- Held-item attack fix: Complete. Viltrumite attacks now apply super mob damage regardless of what the player is holding.

## Goal

Add a command-toggleable "Viltrumite Mode" that gives selected players survival/adventure superpowers:

- Near-total invincibility.
- Survival/adventure flight with hover and high-speed forward thrust.
- Super strength for block breaking.
- Impact destruction when punching blocks while sprint/run is held.
- Bare-hand instant kills for ordinary mobs, with very high boss damage instead of one-shot boss kills.

The mode can be session-only. It does not need to persist after logout or server restart.

## Command Design

Commands require permission level 2.

```text
/viltrumite
/viltrumite on
/viltrumite off
/viltrumite <player> on
/viltrumite <player> off
```

Behavior:

- Omitting `<player>` applies to the command caller.
- `/viltrumite` reports the caller's current status.
- Targeted commands can affect one or more selected players.
- On logout, Viltrumite Mode is cleared for that player.

## Phase 1: Command And State Foundation

Implement:

- `ViltrumiteMode` session-state helper.
- `ViltrumiteCommands` command registration.
- Toggle/report command messages.
- Survival/adventure flight permission while active.
- Cleanup on disconnect.

Verification:

- `./gradlew build`
- In game, confirm `/viltrumite on`, `/viltrumite off`, and `/viltrumite <player> on|off` are accepted by operators.
- Confirm survival/adventure players can start creative-style flight while active and lose that permission after deactivation.

## Phase 2: Invincibility

Implement:

- Cancel all incoming player damage while mode is active.
- Clear fire ticks every server tick while active.
- Prevent fall, fire, lava, projectile, explosion, mob, drowning, starvation, void-adjacent, and magic-style damage where Minecraft routes it through player damage handling.
- Keep the player in survival/adventure gamemode; do not switch to creative.

Verification:

- Test falls, lava/fire, hostile mobs, arrows, explosions, drowning, and hunger damage.
- Confirm damage behaves normally after `/viltrumite off`.

## Phase 3: Powered Flight

Implement:

- Preserve hover/creative-style flight when not boosting.
- Add client-to-server input sync for "forward + sprint/run key while flying".
- Apply forward thrust in the look direction while active, using fall-flying pose/physics for a more elytra-like boost.
- Tune speed caps and acceleration so it feels powerful but controllable.
- Apply only in survival/adventure; do not alter creative/spectator behavior.

Verification:

- Test hover, normal flying, vertical control, and forward thrust.
- Confirm custom keybinds are respected because the client reports actual key state.
- Confirm deactivation immediately stops special thrust behavior.

## Phase 4: Super Strength Blocks

Implement:

- Block breaking is instant for breakable blocks, even while holding an item.
- If a Viltrumite player punches a block while holding sprint/run, break a blast-shaped area around the impact point.
- Drop block items.
- Respect unbreakable/admin blocks such as bedrock, command blocks, barriers, structure blocks, portal frames, and similarly indestructible blocks.
- Keep destruction server-side and bounded to avoid runaway world edits.

Verification:

- Test ordinary blocks, hard blocks like obsidian, and protected/unbreakable blocks.
- Confirm normal block-breaking behavior returns after deactivation.

## Phase 5: Super Strength Combat

Implement:

- Bare-hand attacks instantly kill ordinary mobs.
- Bosses take large damage rather than dying instantly.
- Use roughly 60 damage per bare-hand hit as the first tuning pass:
  - Warden: 500 health, about 9 hits.
  - Wither: 300 health, about 5 hits.
  - Ender Dragon: 200 health, about 4 hits, but dragon damage routing may require special handling through dragon parts.
- Do not amplify weapon attacks; the fantasy is bare-hand super strength.

Verification:

- Test zombies, skeletons, creepers, cows, and other ordinary mobs.
- Test Warden, Wither, and Ender Dragon if practical.
- Confirm attacks are normal after deactivation.

## Phase 6: Polish, Documentation, And Playable Jar

Implement:

- Update `README.md` with commands and behavior.
- Bump `mod_version` in `gradle.properties` before producing the final playable jar.
- Run `./gradlew build`.
- Confirm the jar name uses the bumped version.

Final verification:

- Full in-game smoke test across commands, invincibility, flight, block strength, impact destruction, and combat.
- Confirm existing saddle-free animal, animal chest, boat speed, dog, and compass behavior still compiles and is not intentionally changed.
