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

## 3. Feeder (idea)

- A trough block filled with breeding food, by hand or by pipes / hoppers.
- Grown animals nearby that are ready to breed (adult, not cooling down, not already in love) walk to it, eat one item,
  and go into love mode. Babies could eat to grow faster (to decide).
- **Population cap**: the feeder stops once there are N animals of that kind within its area, so it can't flood the
  area and slow the server. N set on the feeder (to decide: default and maximum).

## 4. Open questions

- Recipe and look of the feeder.
- Area size; how animals find it (a new AI goal, like vanilla's tempt goal).
- Which animals: all `Animal` subclasses with a breeding item, or a list.
- Whether babies are fed too.
