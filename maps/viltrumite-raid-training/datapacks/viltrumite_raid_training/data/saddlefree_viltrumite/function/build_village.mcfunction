fill -56 64 -56 56 64 56 minecraft:grass_block
fill -2 65 -52 2 65 56 minecraft:dirt_path
fill -52 65 -2 56 65 2 minecraft:dirt_path
fill -56 65 -56 56 65 -56 minecraft:oak_fence
fill -56 65 56 56 65 56 minecraft:oak_fence
fill -56 65 -56 -56 65 56 minecraft:oak_fence
fill 56 65 -56 56 65 56 minecraft:oak_fence
setblock 0 65 -56 minecraft:oak_fence_gate[facing=north]
setblock 0 65 56 minecraft:oak_fence_gate[facing=south]
setblock 56 65 0 minecraft:oak_fence_gate[facing=east]
setblock -56 65 0 minecraft:oak_fence_gate[facing=west]
setblock 0 65 0 minecraft:bell
fill -6 65 -6 6 65 6 minecraft:stone_bricks
fill -5 66 -5 5 66 5 minecraft:air
setblock -8 65 -8 minecraft:composter
setblock 8 65 -8 minecraft:smithing_table
setblock -8 65 8 minecraft:cartography_table
setblock 8 65 8 minecraft:blast_furnace
fill -32 65 -26 -18 70 -12 minecraft:oak_planks
fill -31 66 -25 -19 69 -13 minecraft:air
fill -33 71 -27 -17 71 -11 minecraft:oak_slab[type=top]
setblock -25 66 -12 minecraft:oak_door[facing=south,half=lower]
setblock -25 67 -12 minecraft:oak_door[facing=south,half=upper]
setblock -30 66 -24 minecraft:red_bed[part=foot,facing=east]
setblock -29 66 -24 minecraft:red_bed[part=head,facing=east]
setblock -20 66 -24 minecraft:yellow_bed[part=foot,facing=west]
setblock -21 66 -24 minecraft:yellow_bed[part=head,facing=west]
fill 18 65 -26 32 70 -12 minecraft:spruce_planks
fill 19 66 -25 31 69 -13 minecraft:air
fill 17 71 -27 33 71 -11 minecraft:spruce_slab[type=top]
setblock 25 66 -12 minecraft:spruce_door[facing=south,half=lower]
setblock 25 67 -12 minecraft:spruce_door[facing=south,half=upper]
setblock 20 66 -24 minecraft:blue_bed[part=foot,facing=east]
setblock 21 66 -24 minecraft:blue_bed[part=head,facing=east]
setblock 30 66 -24 minecraft:green_bed[part=foot,facing=west]
setblock 29 66 -24 minecraft:green_bed[part=head,facing=west]
fill -32 65 14 -18 70 28 minecraft:birch_planks
fill -31 66 15 -19 69 27 minecraft:air
fill -33 71 13 -17 71 29 minecraft:birch_slab[type=top]
setblock -25 66 14 minecraft:birch_door[facing=north,half=lower]
setblock -25 67 14 minecraft:birch_door[facing=north,half=upper]
setblock -30 66 26 minecraft:lime_bed[part=foot,facing=east]
setblock -29 66 26 minecraft:lime_bed[part=head,facing=east]
setblock -20 66 26 minecraft:orange_bed[part=foot,facing=west]
setblock -21 66 26 minecraft:orange_bed[part=head,facing=west]
fill 18 65 14 32 70 28 minecraft:cobblestone
fill 19 66 15 31 69 27 minecraft:air
fill 17 71 13 33 71 29 minecraft:stone_brick_slab[type=top]
setblock 25 66 14 minecraft:oak_door[facing=north,half=lower]
setblock 25 67 14 minecraft:oak_door[facing=north,half=upper]
setblock 20 66 26 minecraft:white_bed[part=foot,facing=east]
setblock 21 66 26 minecraft:white_bed[part=head,facing=east]
setblock 30 66 26 minecraft:cyan_bed[part=foot,facing=west]
setblock 29 66 26 minecraft:cyan_bed[part=head,facing=west]
fill -45 64 35 45 64 45 minecraft:farmland[moisture=7]
fill -45 65 35 45 65 45 minecraft:wheat[age=7]
fill -45 64 34 45 64 34 minecraft:water
fill -45 64 46 45 64 46 minecraft:water
setblock 4 65 8 minecraft:chest[facing=south]
data merge block 4 65 8 {Items:[{Slot:0b,id:"minecraft:bread",count:32},{Slot:1b,id:"minecraft:golden_apple",count:4},{Slot:2b,id:"minecraft:crossbow",count:1},{Slot:3b,id:"minecraft:arrow",count:64},{Slot:4b,id:"minecraft:milk_bucket",count:1}]}
