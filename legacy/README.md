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

Batch 3 (big doors):

- Carriage and medieval doors (frame from the crafting grid, `malisisdoors:big_door` recipe), the eight 3x3 doors and
  the large double doors (`big_door_vanilla_3x3`), on `door_part` filler blocks instead of chunk collision
- Wood choice for wooden 3x3 doors (matched to the planks around them when placed); the plank re-texture and stretched
  vanilla doors are atlas sprite sources (`malisisdoors:planks_door`, `malisisdoors:stretched_door`)
- Frame and wood are item components (`malisisdoors:frame`, `malisisdoors:door_wood`), copied to and from the door
- Movements: `carriageDoor`, `door3x3`; sounds: `carriage_door`, `rustyDoor`

Batch 4 (rusty hatch):

- Rusty hatch (1.12.2 `rustyHatch`, now `rusty_hatch`) on door parts, with rungs up its shaft where there's a wall
  behind; rusty handle (`rusty_handle`) and rusty ladder (`rusty_ladder`, a vanilla ladder with the hatch's rungs)
- Movement: `rusty_hatch`
- The ladder recipe changed to `A A / AAA / A A` (iron): 1.12.2's was the same as the reinforced door's

Batch 5 (garage door, forcefield):

- Garage door: columns of panels opened by redstone, the columns beside them opening too; panels rise, tip onto the
  ceiling and roll back (movement `garage_door`)
- Forcefield (1.12.2 `forcefieldDoor`, now `forcefield`) and its controller (`forcefieldItem`, now `forcefield_item`):
  each block keeps its axis and open state instead of one block entity for the wall; the 50 frames are one animated
  texture, one tile per block (1.12.2 stretched a tile over 3 blocks); the controller's icon shows when a first corner
  is set (1.12.2 also turned red or green while aiming)

Batch 6 (door factory, custom door, digicode):

- Door factory (`door_factory`) with its slots and settings, its screen on Strata (a StrataContainerScreen);
  custom door (1.12.2 `customDoor`, now `custom_door`) made from a frame and two materials (also fire, nether portal,
  water and lava); modified doors keep their settings on the item (`malisisdoors:door_settings`), unchanged ones stay
  stackable; wooden 3x3 doors take a wood from the factory
- Digicode screen on Strata; the server checks the code (1.12.2 trusted the client)
- Strata is a required client dependency (compileOnly + localRuntime, like Almura 4.0)

Batch 7 (movements, trapdoor sounds, hi-tech door):

- Movements: `rotating_split_door`, `vault_door`, `sliding_4ways`, `rotating_4ways`, `rotate_around`, `rotate_slide`,
  `rotate_place`, `vanishing_door` (fades, drawn translucent while it does), `spinning_door`, `spinning_around_door`,
  `double_slide_left/right`, `double_rotate_left/right`; their open shapes come from their animations played to the end,
  and those 1.12.2 let through (no COLLISION box) keep their outline but no collision
- `trap_door` isn't ported: only the 1.12.2 wood trapdoors used it, and they become vanilla trapdoors
- Sounds: `wooden_trapdoor`, `iron_trapdoor`
- Hi-tech door (1.12.2 `hitechdoor`, now `hitech_door`): a 3x2 big door on door parts, opened by hand or redstone, walked
  through while open or moving; the latch turns, then the leaves slide apart (movement `hitech_door`, from
  hitechdoor.obj.anim); its glass is drawn translucent

Batch 8 (animated vanilla doors, trapdoors and fence gates):

- 1.12.2 replaced the vanilla blocks (`modifyVanillaDoors`); 26.3 keeps them, and mixins (`mixin/`, `malisisdoors.mixins.json`)
  give Minecraft's own doors (bottom half), trapdoors and fence gates a door block entity, with their behavior from the same
  code as the mod's blocks (`block/DoorLogic`, `TrapDoorLogic`, `GateLogic`); other mods' doors are left alone
- Doors and trapdoors are drawn from their own closed block model (so resource packs apply), moved by the movement; gates by the
  fence gate halves in their planks texture
- Movement `trap_door` (vanilla trapdoors); vanilla speed, sounds and redstone rules (iron by redstone only, copper and wood
  by hand too); the door factory modifies vanilla doors, trapdoors and gates
- Doors placed before the mod, or by world generation, get their block entity when their chunk loads (`vanilla/VanillaDoorChunks`)

Batch 9 (languages, config, settings on vanilla drops, custom door light):

- de_de, fr_fr, ru_ru, zh_cn, es_ar and pt_br (1.12.2 bt_br) from the 1.12.2 .lang files, matched by their English text; strings
  new in 26.3 fall back to English
- Startup config `animateVanillaDoors` (1.12.2 `modifyVanillaDoors`), in config/malisisdoors-startup.toml
- Vanilla doors, trapdoors and gates the factory changed drop with their settings (`vanilla/VanillaDoorDrops`)
- A custom door glows like the brightest block it is made of (NeoForge auxiliary light, both halves)

Batch 10 (fences, copper doors, item icons):

- Fences, panes, walls and bars connect to the mod's doors (a support face on the sides next to them, 1.12.2 isSideSolid);
  vanilla doors don't, as their support faces are cached per state
- Copper doors and trapdoors keep their block entity and factory settings as they oxidize or are waxed or scraped
- The hi-tech door, reinforced door and rusty handle items are drawn as their 3D models (special renderer `malisisdoors:obj_door`)

Batch 11 (custom door icon):

- The custom door item is drawn as its door, with the textures and tints of its materials (special renderer
  `malisisdoors:custom_door`; planks and glass without materials)
- Big doors and the rusty hatch put back missing part blocks on their first tick (where nothing else is), for doors converted
  from 1.12.2, which had none; the converter itself is Almura-4.0's `MalisisDoorsConversion`

Block entity data keeps the 1.12.2 keys (`movement`, `sound`, `openingTime`, `autoCloseTime`, `redstoneBehavior`,
`doubleDoor`, `proximityDetection`, `code`, `state`, `centered`), so the world converter only renames ids.

## To do

- Test the Almura-4.0 world converter mapping (`MalisisDoorsConversion`, written) on a 3.5 world
