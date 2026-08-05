tag @a[tag=sfr_viltrumite_active,tag=!sfr_outpost_cleared] add sfr_outpost_cleared
effect give @a[tag=sfr_viltrumite_active] minecraft:bad_omen 600 0 true
title @a[tag=sfr_viltrumite_active] title {"text":"Outpost cleared","color":"gold"}
title @a[tag=sfr_viltrumite_active] subtitle {"text":"Bad Omen gained. Return to the village to start the raid.","color":"yellow"}
tellraw @a[tag=sfr_viltrumite_active] [{"text":"Outpost cleared. You now have Bad Omen for 10 minutes. Go back through the east gate and enter the village walls to trigger the raid.","color":"gold"}]
