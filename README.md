# Fapcraft: Jenny Fabric port

Minecraft 1.21.4 Fabric port containing:

- the `sexmod:jenny` entity;
- a Jenny spawn egg;
- the original dressed and nude Jenny geometry assets;
- the original Jenny texture and animation file;
- idle, walk, fast-walk, run, and greeting animation selection;
- all 106 original Jenny sound clips, including ambient, greeting, hurt, and
  death voices;
- the original base AI parameters: swimming, door use, wandering, looking at
  nearby players, and following emeralds, diamonds, gold ingots, or ender
  pearls;
- owner bonding and the persistent `wander`, `follow`, and `stay` NPC modes;
- the original sitting, payment, ender-pearl throw, and three attack animations;
- owner defense with melee attacks;
- the original renderer's default helper/scene/armor bone visibility rules.

Jenny's paid interaction scenes are included. Other characters and the rest of
the original mod are not included yet.

## Requirements

- Minecraft 1.21.4
- Java 21
- Fabric Loader 0.16.9 or newer
- Fabric API 0.119.4+1.21.4
- GeckoLib Fabric 4.8.5 for Minecraft 1.21.4

## Build

```powershell
.\gradlew.bat build
```

The remapped mod JAR is written to `build/libs/`.

## Test

Install the mod together with Fabric API and GeckoLib. In Creative mode, open
the `Fapcraft: Jenny` item group and use the Jenny spawn egg. It can also be
obtained with:

```text
/give @s sexmod:jenny_spawn_egg
```

Right-click Jenny to bond her to the first player and greet her. Sneak +
right-click to cycle between wandering near home, following her owner, and
waiting in place. The owner, home position, and selected mode are saved with
the entity.

After bonding, right-click Jenny again to open her action menu. The restored
original Jenny prices from Fapcraft 1.12.2 are:

- Blowjob: 3 emeralds
- Boobjob: 2 ender pearls
- Doggy: 2 diamonds
- Strip: 1 gold ingot
- Dress up: free

The selected payment is consumed only after a menu choice, then the original
payment animation transitions into the selected action chain. Clothing state
switches during the original strip animation and is saved with the entity.
The same menu also provides follow, stop following, go home, and set new home.
If her owner is attacked, Jenny targets the attacker and uses one of her three
original melee animations.

During a paid scene, the original arousal meter appears in the upper-left
corner. Hold Shift to repeat the fast animation cycle. The meter fills at the
same animation markers and rates as in the 1.12.2 mod. Once it is full, press
Space to start the scene's finish animation.
