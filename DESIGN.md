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

## 5. Open questions

- Recipes and looks of the Breeder, Nursery and the two gates.
- Whether players pass the gates (open like a fence gate?).
- Which animals: all `Animal` subclasses with a breeding item, or a list.
