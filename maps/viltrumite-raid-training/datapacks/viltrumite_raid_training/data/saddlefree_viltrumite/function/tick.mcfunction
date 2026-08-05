execute if entity @a[tag=sfr_viltrumite_active,tag=!sfr_outpost_cleared] unless entity @e[tag=sfr_outpost_mob] run function saddlefree_viltrumite:outpost_cleared
execute as @a[tag=sfr_viltrumite_active,tag=sfr_outpost_cleared,tag=!sfr_raid_hint_given] at @s if entity @s[x=-54,y=60,z=-54,dx=108,dy=60,dz=108] run function saddlefree_viltrumite:village_returned
