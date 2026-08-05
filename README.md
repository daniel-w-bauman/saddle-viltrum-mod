# Saddlefree Horses

A tiny Fabric mod for Minecraft 1.21.9 that lets players control more rideable animals.

Current behavior:

- Tamed horses, donkeys, and mules can be controlled without equipping a saddle.
- Adult pigs, cows, llamas, and sheep can be mounted and controlled without saddles or taming.
- Common animals use horse-style movement and charged jumping at 80% of an average horse's speed and 70% of its jump strength.
- Normal interactions still win before mounting, such as milking cows, shearing sheep, and feeding animals.
- Any mountable animal can be fitted with a chest for 15 slots of storage. Right-click with a chest to attach it, then sneak + right-click to open it (donkeys, mules, and llamas keep their built-in vanilla chests). The chest and its contents drop when the animal dies.
- The `/setspeed` multiplier also scales boat speed, so boats and rafts move faster or slower along with your mounts.
- Operators can toggle Viltrumite Mode with `/viltrumite on`, `/viltrumite off`, or `/viltrumite <player> on|off`.
- Operators can toggle Viltrumite wall destruction with `/destroy on|off` or `/viltrumite destroy on|off`.

## Viltrumite Mode

Viltrumite Mode is a session-only survival/adventure power mode. It resets when the player disconnects.

While active:

- The player can fly in survival/adventure without changing gamemode.
- While flying, holding forward + sprint/run switches into a fall-flying boost driven by the pointer/look direction; speed ramps up over about 10 seconds, and releasing the combo snaps back to hover.
- Boosting into terrain automatically breaks a player-sized path ahead, so you can fly through breakable blocks. Use `/destroy off` to disable this for safer flying with normal wall collisions, and `/destroy on` to re-enable tunneling.
- Server-side damage is cancelled, fire is cleared, and fall distance is reset.
- Mining is instant for breakable blocks, even while holding an item, and still drops items.
- Punching a block while holding sprint/run breaks a small blast-shaped area when wall destruction is enabled, even if collision has stopped the player, while unbreakable blocks stay protected.
- Bare-hand hits instantly kill ordinary mobs.
- Bare-hand hits deal 60 damage to Wardens, Withers, and the Ender Dragon instead of one-shotting them.

## Build

```sh
./gradlew build
```

The built mod jar appears in `build/libs/`.
