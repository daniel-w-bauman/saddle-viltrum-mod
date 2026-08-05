# Viltrumite Raid Training

This is a Minecraft 1.21.9 datapack map generator for testing Saddlefree Horses' Viltrumite powers.

It creates a compact superflat training map:

- Village at `0 65 0`
- Pillager outpost at `180 65 0`
- Road between them
- Villagers, beds, jobs, bell, iron golem, supplies, and rideable animals
- Pillagers and a vindicator at the outpost
- Automatic Bad Omen reward after all tagged outpost enemies are defeated

## Build The Map In Game

1. Open your Fabric 1.21.9 Modrinth profile.
2. Make sure Saddlefree Horses is installed in the profile's `mods` folder.
3. Create a new singleplayer world.
4. Use `Superflat` world type.
5. Turn `Allow Cheats` on.
6. Create the world, pause, and choose `Open World Folder`.
7. Open the world's `datapacks` folder.
8. Copy `viltrumite_raid_training.zip` into that `datapacks` folder.
9. Go back to Minecraft and run `/reload`.
10. Run `/function saddlefree_viltrumite:setup`.

## Play Loop

Start in the village, follow the dirt path east to the outpost, defeat every outpost enemy, then return to the village walls. The datapack gives you Bad Omen when the outpost is cleared, so returning to the village should trigger the raid.

If the raid does not begin immediately, stand near the bell for a few seconds. As a fallback, run:

```mcfunction
/effect give @s minecraft:bad_omen 600 0 true
```

Then step outside and back through a village gate.

## Files

- Datapack folder: `datapacks/viltrumite_raid_training`
- Packaged zip: `viltrumite_raid_training.zip`
