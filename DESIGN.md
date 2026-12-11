# Animal Breeder: design

Status: **design stage** (started 2026-12-12).
Target: Fabric 26.3. Mod id `animal_breeder`, slug `animal-breeder` (free on Modrinth on 2026-12-12), package
`dev.animalbreeder`. **Licence: MPL-2.0** for everything (code and art). All art original.

## 1. Goal (owner, 2026-12-12)

Automate some of animal breeding, for example with a **breeder that animals can eat from**. A separate mod, made to
work alongside **XP Pipes** (`mods/xp-pipes`): breeding drops experience, and the XP Pipes funnel collects it. Neither
mod depends on the other. It should also work with Sorting Pipes (pipes refilling the feeder).

## 2. How breeding works (vanilla; checked in 26.3 where noted)

- An adult fed its breeding item goes **into love** for 30 seconds (600 ticks) and seeks an in-love partner of the same
  kind nearby (about 8 blocks).
- A baby is born; both parents get a **5 minute** cooldown (`setAge(6000)`, checked in 26.3).
- **1–7 experience** drops whenever the `mob_drops` game rule is on, whatever started the breeding: no player needed
  (checked in 26.3, `Animal.finalizeSpawnChildFromBreeding`). `setInLove` takes a player only to credit stats and
  advancements.
- Babies grow up in **20 minutes**; feeding a baby speeds that up.
- Breeding items include wheat (cow, sheep, mooshroom, goat), seeds (chicken), carrots / potatoes / beetroot (pig),
  carrots / dandelions / golden carrots (rabbit), golden apples / carrots (horse, donkey), hay bales (llama),
  seagrass (turtle). To list in full from the code before building.

## 3. Feeder (owner, 2026-12-12)

Built **first**, before XP Pipes, so it's ready to produce experience when XP Pipes is tested.

- **Two blocks** (owner, 2026-12-12): the **Breeder** (adults ready to breed eat and go into love mode) and the
  **Nursery** (babies eat and grow faster; vanilla: each feeding takes 10% off the time left). Both are feeders.
- **Reservoir:** 27 normal item slots for food, like a barrel (owner: "the amount other 1 block storage items use").
  Filled by hand, hoppers or Sorting Pipes.
- **Attracts eligible animals within 8 blocks** (owner): they walk to it and eat one item (a new AI goal on animals, like
  vanilla's tempt goal but aimed at the block).
- **Population cap** (owner): feeding stops once there are **16 of that kind within the 8 block area**, so it can't
  flood the area and slow the server.

## 4. Age gate (owner, 2026-12-12)

**Two separate gates** (owner, 2026-12-12): an **adult gate** lets only adults past, a **baby gate** only babies. With a grow feeder behind a babies-only gate, babies born in
the breeding pen walk through to the nursery; an adults-only gate out of the nursery lets them leave once grown.

- Idea: the block's collision depends on the entity trying to pass (Minecraft passes the entity to the collision check,
  as scaffolding does): empty for allowed animals, solid for the rest.
- **Path-finding (checked in 26.3, 2026-12-12):** the level-wide path cache rates a block the same for every mob, but
  `WalkNodeEvaluator` asks per mob (`getPathTypeOfMob(context, x, y, z, mob)`, with a per-mob cache). A small mixin
  there can rate the gate open for allowed animals and blocked for the rest, so allowed animals plan routes through it
  and the others don't try. Risk resolved, pending a test.

## 5. Decided 2026-12-12 (owner)

- **Breeder recipe:** a half barrel, shaped like a boat (planks in a U) with **slabs along the bottom row** and a
  **food item in the centre**. **Any food** (`#c:foods` convention tag), so a player isn't held back by where they
  spawned. Vanilla crafting takes one item per slot, so "16 wheat" isn't possible in a normal recipe (see open
  questions).
- **Nursery recipe:** to decide; owner's idea: a bottle or bucket, "hand raising a calf".
- **Look:** a **trough**; placing a second next to the first **extends it**, as chests join into a double chest.
- **Gates:** no golden carrot. Something that takes some effort and isn't animal specific, **or** make the gates
  animal specific (a gate with a carrot sorts pigs, with wheat sorts cows). Breeding foods overlap, so this needs the
  food list (below).
- **Players can't pass the gates** (for now).
- **Animals:** every animal that can breed.

## 6. Breeding foods (26.3 item tags `minecraft:*_food`, 2026-12-12)

| Food | Animals |
|---|---|
| Wheat | cow, mooshroom, sheep, goat; llama (hay bale) |
| Carrot, potato, beetroot | pig (carrot also rabbit) |
| Carrot, golden carrot, dandelion | rabbit |
| Seeds (wheat, melon, pumpkin, beetroot, torchflower), pitcher pod | chicken |
| Golden apple, golden carrot | horse, donkey (tamed) |
| Hay bale | llama, trader llama (tamed) |
| Meat | wolf (tamed) |
| Raw cod, raw salmon | cat (tamed), ocelot |
| Cactus | camel |
| Torchflower seeds | sniffer (lays an egg) |
| Seagrass | turtle (lays eggs on sand) |
| Slime ball | frog (lays frogspawn) |
| Bucket of tropical fish | axolotl |
| Flowers | bee |
| Sweet berries, glow berries | fox |
| Bamboo | panda (needs bamboo nearby) |
| Warped fungus | strider |
| Crimson fungus | hoglin |
| Spider eye | armadillo |
| To check in code | nautilus, sulfur cube |

Overlaps: wheat (cow, mooshroom, sheep, goat), carrot (pig, rabbit), raw fish (cat, ocelot). Not breedable: mule,
parrot, polar bear, skeleton / zombie horse, camel husk, happy ghast, villagers (they breed their own way).

## 7. Open questions

- Recipes and looks of the Breeder, Nursery and the two gates.
- Whether players pass the gates (open like a fence gate?).
- Which animals: all `Animal` subclasses with a breeding item, or a list.
