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

- **Reservoir:** several normal item slots for food (not ghost slots). Filled by hand, hoppers or Sorting Pipes.
- **Attracts eligible animals** within a set distance: they walk to it and eat one item (a new AI goal on animals, like
  vanilla's tempt goal but aimed at the block).
- **Modes:** breed, grow, or both (owner: a toggle, or two separate craftable blocks; to decide).
  - Breed: adults that are ready (not cooling down, not in love) eat and go into love mode.
  - Grow: babies eat and grow faster (vanilla: each feeding takes 10% off the time left).
- **Population cap**: the feeder stops breeding once there are N animals of that kind within its area, so it can't
  flood the area and slow the server.

## 4. Age gate (owner, 2026-12-12)

A gate that lets **only adults** or **only babies** past. With a grow feeder behind a babies-only gate, babies born in
the breeding pen walk through to the nursery; an adults-only gate out of the nursery lets them leave once grown.

- Idea: the block's collision depends on the entity trying to pass (Minecraft passes the entity to the collision check,
  as scaffolding does): empty for allowed animals, solid for the rest.
- **Risk to check early:** mob path-finding rates blocks without knowing which mob is asking, so animals may treat the
  gate as a wall even when allowed through. Needs a look at the 26.3 path-finding code.

## 5. Open questions

- Recipe and look of the feeder.
- Area size; how animals find it (a new AI goal, like vanilla's tempt goal).
- Which animals: all `Animal` subclasses with a breeding item, or a list.
- Whether babies are fed too.
