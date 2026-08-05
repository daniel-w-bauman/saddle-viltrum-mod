function saddlefree_viltrumite:cleanup
gamerule doDaylightCycle false
gamerule doWeatherCycle false
gamerule keepInventory true
time set noon
weather clear
worldborder center 70 0
worldborder set 420
spawnpoint @a 0 66 0
tp @a 0 66 0 90 0
tag @a remove sfr_outpost_cleared
tag @a remove sfr_raid_hint_given
tag @a add sfr_viltrumite_active
function saddlefree_viltrumite:build_village
function saddlefree_viltrumite:build_outpost
function saddlefree_viltrumite:spawn_village
function saddlefree_viltrumite:spawn_outpost
give @a minecraft:bread 32
give @a minecraft:shield 1
give @a minecraft:bow 1
give @a minecraft:arrow 64
give @a minecraft:milk_bucket 1
tellraw @a [{"text":"Viltrumite Raid Training is ready.","color":"green"},{"text":" Village: 0, 65, 0. Outpost: 180, 65, 0. Clear the outpost, then return to the village to trigger the raid.","color":"white"}]
