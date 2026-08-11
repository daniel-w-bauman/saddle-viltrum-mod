# Saddlefree Horses

A tiny Fabric mod for Minecraft 1.21.9 that lets players control more rideable animals.

Current behavior:

- Tamed horses, donkeys, and mules can be controlled without equipping a saddle.
- Adult pigs, cows, mooshrooms, sheep, goats, camels, llamas, trader llamas, pandas, polar bears, and sniffers can be mounted and controlled without saddles or taming.
- Common animals use horse-style movement and charged jumping at 80% of an average horse's speed and 70% of its jump strength.
- Normal interactions still win before mounting, such as milking cows, shearing sheep, and feeding animals.
- Any mountable animal can be fitted with a chest for 15 slots of storage. Right-click with a chest to attach it, then sneak + right-click to open it (donkeys, mules, llamas, and trader llamas keep their built-in vanilla chests). The chest and its contents drop when the animal dies.
- The `/setspeed` multiplier also scales boat speed, so boats and rafts move faster or slower along with your mounts.
- Operators can toggle Viltrumite Mode with `/viltrumite on`, `/viltrumite off`, or `/viltrumite <player> on|off`.
- Operators can toggle Viltrumite wall destruction with `/destroy on|off` or `/viltrumite destroy on|off`.

## Viltrumite Mode

Viltrumite Mode is a session-only survival/adventure power mode. It resets when the player disconnects.

While active:

- The player can fly in survival/adventure without changing gamemode.
- While flying, holding forward + sprint/run switches into a fall-flying boost driven by the pointer/look direction; speed ramps up over about 10 seconds, and releasing the combo snaps back to hover.
- Boosting into terrain automatically breaks a player-sized path ahead, so you can fly through breakable blocks. Use `/destroy off` to disable this for safer flying with normal wall collisions, and `/destroy on` to re-enable tunneling.
- While wall destruction is enabled, boosting through living entities kills anything caught in the tunnel radius.
- Tunneling damages Wardens, Withers, the Ender Dragon, and Iron Colossus Aberrations like a sprinting Viltrumite hit, and kills them once they are at or below 20% health with a boss death particle burst.
- Wardens, Withers, End Dragons, and Iron Colossus Aberrations get a boss health bar while nearby players are fighting them. The bar turns red and notched at 20% health or lower, which means tunneling can finish the boss.
- Server-side damage is cancelled, fire is cleared, and fall distance is reset.
- Mining is instant for breakable blocks, even while holding an item, and still drops items.
- Punching a block while holding sprint/run breaks a small blast-shaped area when wall destruction is enabled, even if collision has stopped the player, while unbreakable blocks stay protected.
- Bare-hand hits instantly kill ordinary mobs.
- Bare-hand hits deal 60 damage to Wardens, Withers, the Ender Dragon, and Iron Colossus Aberrations instead of one-shotting them.

## Viltrumite Boss Mobs

The Iron Colossus Aberration is a huge hostile Viltrumite-mode boss. It does not spawn naturally, but operators can summon it with `/summon saddlefree_horses:iron_colossus_aberration`, and it also has a creative spawn egg.

It uses a scaled iron-golem body for the first playable version, has 1200 health, heavy armor, high knockback resistance, a long melee reach, and a shockwave stomp when enemies get close.

The Primeval Tyrant is a giant dinosaur-style hostile boss. It does not spawn naturally, but operators can summon it with `/summon saddlefree_horses:primeval_tyrant`, and it also has a creative spawn egg.

It uses a custom theropod-style model with a heavy body, long tail, jaws, thick legs, and small forearms. It has 1350 health, high knockback resistance, a long bite reach, and a close-range shockwave stomp.

## Build

```sh
./gradlew build
```

The built mod jar appears in `build/libs/`.
