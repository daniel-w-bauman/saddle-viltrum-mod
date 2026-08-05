fill 0 64 -2 180 64 2 minecraft:dirt_path
fill 132 64 -32 208 64 32 minecraft:coarse_dirt
fill 164 65 -12 196 65 12 minecraft:cobblestone
fill 169 66 -7 191 66 7 minecraft:dark_oak_planks
fill 171 67 -5 189 82 5 minecraft:dark_oak_log
fill 172 67 -4 188 81 4 minecraft:air
fill 168 82 -8 192 82 8 minecraft:dark_oak_planks
fill 166 83 -10 194 83 10 minecraft:dark_oak_fence
fill 176 66 -5 184 81 -5 minecraft:ladder[facing=north]
setblock 180 83 0 minecraft:bell
fill 144 65 -24 154 68 -14 minecraft:cobblestone
fill 145 66 -23 153 67 -15 minecraft:air
fill 143 69 -25 155 69 -13 minecraft:cobblestone_slab[type=top]
setblock 149 66 -14 minecraft:iron_door[facing=south,half=lower]
setblock 149 67 -14 minecraft:iron_door[facing=south,half=upper]
fill 146 66 18 158 68 26 minecraft:oak_planks
fill 147 66 19 157 67 25 minecraft:air
fill 145 69 17 159 69 27 minecraft:campfire
fill 205 65 -20 208 67 20 minecraft:dark_oak_fence
setblock 180 66 11 minecraft:chest[facing=south]
data merge block 180 66 11 {Items:[{Slot:0b,id:"minecraft:milk_bucket",count:1},{Slot:1b,id:"minecraft:cooked_beef",count:16},{Slot:2b,id:"minecraft:crossbow",count:1},{Slot:3b,id:"minecraft:arrow",count:64}]}
setblock 180 66 -14 minecraft:oak_sign[rotation=0]{front_text:{messages:['{"text":"Clear the"}','{"text":"outpost, then"}','{"text":"return to"}','{"text":"the village."}']}}
