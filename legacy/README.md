# MalisisDoors 1.12.2 sources

`1.12.2/` is the MalisisDoors 7.4.0 tree (Minecraft 1.12.2, MalisisCore 6.6) as it was when the 26.3 port started.
It is not compiled. The 26.3 code under `src/main` is written fresh on NeoForge, without MalisisCore, and brings these
features forward batch by batch.

## Ported

Batch 1 (skeleton and simple doors):

- Door block (two halves, vanilla placement and hinges), door block entity (state, timing, double doors, redstone
  behaviors, proximity detection, auto close, centering between fences, walls, panes and bars), door renderer
- Movements: `rotating_door`, `sliding_door`, `sliding_up_door`, `sliding_split_door`, `curtain`
- Sounds: `silent_door`, `vanilla_door`, `iron_door`, `glass_door`, `jail_door`, `pneumatic_door`, `shoji_door`
- Doors: wooden and iron glass doors, jail, laboratory, factory and shoji doors, the 16 curtains
- English names (`en_us.json`), recipes, loot tables

Batch 2 (trapdoor, fence gate, OBJ doors):

- Sliding trapdoor, camo fence gate (1.12.2 `camoFenceGate`, now `camo_fence_gate`), saloon door, reinforced door
  (1.12.2 `verticalHatch`, now `vertical_hatch`), drawn from their OBJ models (client/ObjModel)
- Movements: `sliding_trapdoor`, `fence_gate`, `saloon_door`, `vertical_hatch`; sounds: `fence_gate`, `rusty_hatch`
- The 1.12.2 wood trapdoors (`trapdoor_acacia` and the like) aren't ported: 26.3 has them, so the converter turns
  them into vanilla trapdoors (animated with the vanilla doors)

Block entity data keeps the 1.12.2 keys (`movement`, `sound`, `openingTime`, `autoCloseTime`, `redstoneBehavior`,
`doubleDoor`, `proximityDetection`, `code`, `state`, `centered`), so the world converter only renames ids.

## To do

- Movements: `vault_door`, `trap_door`, `rotating_split_door`, `sliding_4ways`, `rotating_4ways`, `rotate_around`,
  `rotate_slide`, `rotate_place`, `rusty_hatch`, `carriageDoor`, `vanishing_door`, `spinning_door`,
  `spinning_around_door`, `double_slide_left/right`, `double_rotate_left/right`, `door3x3`
- Sounds: `wooden_trapdoor`, `iron_trapdoor`, `carriage_door`, `rustyDoor`
- Rusty hatch, rusty handle and rusty ladder (with the big doors: the hatch is a multi-block), hi-tech door
- A proper item icon for the reinforced door (it uses its model's texture sheet for now)
- Big doors (carriage, medieval, 3x3 doors, large double doors) on filler blocks; their wood choice, plank re-texture
  and stretched vanilla door textures as sprite sources
- Garage door, forcefield
- Door factory, custom door, digicode (Strata screens); door items keeping their descriptor
- Animated vanilla doors, trapdoors and fence gates (`modifyVanillaDoors`, mixins)
- Doors connecting to fences and panes (1.12.2 isSideSolid)
- The other languages
- Almura-4.0 world converter mapping (`MalisisDoorsConversion`)
