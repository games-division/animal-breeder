# Mob Breeder (was Animal Breeder): design

Renamed to **Mob Breeder** on 2026-12-12 (owner: "We might extend it to monsters later"); the CurseForge project is
Mob Breeder. Mod id `animal_breeder`, package `dev.animalbreeder` and the GitHub repo name are unchanged.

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

## 3a. Water (owner, 2026-12-12; built in 0.4.0)

- Every trough is waterloggable (no air gap underwater).
- **Aquatic Breeder / Aquatic Nursery**: prismarine trough with a lattice top (reef feeding station). Recipe: prismarine
  shard, sea pickle or kelp (Breeder) / milk bucket (Nursery), shard over a row of prismarine slabs.
- **Trough recipes are two rows, like a boat** (owner, 2026-12-13; 0.9.6; were three, a leftover from the food in
  the centre): `P P` / `SSS` (Breeding), `PFP` / `SSS` (Nursery: milk bucket; aquatic ones as above).

## 4a. Double farm gates (owner, 2026-12-12; built in 0.3.0)

- **Placed like doors, one way** (owner, 2026-12-12, 0.5.1; replaces the chest-style pairing below): facing = the way
  the player looks = the way it opens = the only way animals cross. Hinge on the clicked side, or opposite a gate
  already beside it (same facing) so they meet; two side by side with opposite hinges open together.
- **Single blocks that pair** (owner, 2026-12-12, 0.5.0; was one item placing two blocks): a lone gate is a one-wide
  gate; a matching gate placed beside it (same kind, same facing) pairs into the double gate, each half hung on its own
  outer post, "French door style". Sneak-place to stop pairing. Recipes make 2.
- **Players open and shut it by hand** (owner, 2026-12-12, 0.5.2), to try its direction and walk through; it stays
  open until shut; animal rules still apply while it's open.
- **Opens only for allowed animals** (its age, and its frames' animals if any hold an item): swings open when one is
  near, shuts behind it. Players and other animals are always blocked (collision is per entity).
- Frames on its faces filter, as on troughs. Fences connect (it's built on the fence gate).
- Recipes (owner, 2026-12-13; 0.9.6; were shapeless, 2 fence gates + iron ingot, + milk bucket for the Baby Gate:
  "lazy", gave no impression of the gate; the iron meant nothing): shaped to look like the gate. Adult `SGS`/`SGS`
  (S stick, G fence gate) makes 2; Baby `SSS`/`SGS` (bar over posts and flap) makes 1.
- Making it work: a per-mob path rating (mixin) so only allowed animals route through; an open gate has no
  context-free collision (vanilla's move control asks that to decide on jumping); troughs give animals a
  "go to the trough" goal at priority 3 (vanilla's follow-parent goal holds no movement flag, so it's also paused for
  a young animal a trough is calling); the Nursery keeps calling young animals until they're grown.

## 4. Age gate (owner, 2026-12-12)

**Two separate gates** (owner, 2026-12-12): an **adult gate** lets only adults past, a **baby gate** only babies. With a grow feeder behind a babies-only gate, babies born in
the breeding pen walk through to the nursery; an adults-only gate out of the nursery lets them leave once grown.

- Idea: the block's collision depends on the entity trying to pass (Minecraft passes the entity to the collision check,
  as scaffolding does): empty for allowed animals, solid for the rest.
- **Path-finding (checked in 26.3, 2026-12-12):** the level-wide path cache rates a block the same for every mob, but
  `WalkNodeEvaluator` asks per mob (`getPathTypeOfMob(context, x, y, z, mob)`, with a per-mob cache). A small mixin
  there can rate the gate open for allowed animals and blocked for the rest, so allowed animals plan routes through it
  and the others don't try. Risk resolved, pending a test.

## 4d. Names (owner, 2026-12-12; 0.9.2)

Display names: **Breeding Trough**, **Nursery Trough**, **Aquatic Breeding Trough**, **Aquatic Nursery Trough**
(were Breeder / Nursery / Aquatic Breeder / Aquatic Nursery). Block ids unchanged (`breeder`, `nursery`,
`aquatic_breeder`, `aquatic_nursery`) so placed troughs keep working. The mod stays Animal Breeder.

## 4c. Gate timber and the baby flap (owner, 2026-12-12; 0.8.0)

- Gates come in **any wood** (the fence gate they're made from); the timber is block-entity data, drawn by the
  renderer (no per-wood blocks or states). Names follow the wood.
- **Baby Gate = a flap in a run**: 1 wide, reserves 2 blocks, looks 1.5 high; two posts, top bar, flap hanging from
  the bar that lifts up and out for allowed young animals, one way. Frames on the flap. Adult Gate unchanged.
- Lures: **empty frames amplify** every item group (+8 each).

## 4b. Lure (moved to its own mod, `mods/lures`, on 2026-12-12; Animal Breeder 0.9.0) (owner, 2026-12-12; built in 0.6.0)

- Problem: troughs only draw animals within 8 blocks, so animals in another paddock never come to a gate.
- A **Lure** block holds one item (as a frame: key item or food). **Periodically** (every 30 s, so animals don't swarm
  it) it calls **one** matching animal, the **furthest within 32 blocks**, so it can pull animals back from other
  paddocks (owner: "otherwise the closer animals will stay where they are").
- An animal making no headway for 20 s is skipped for 5 min and the next furthest is called.
- Recipe (0.6.1): lead + 2 wooden fences = 2 lure posts.
- **Adjustable (owner, 2026-12-12; 0.6.1)**: posts stack like fences, the top block wears a cap (so frames look
  sensible). **1 high = young animals, 2 high = grown ones.** A frame on any side of any block; each frame with an item
  picks the animals and adds **8 blocks** of reach each way (a chunk across), **max 32** (four frames). Items group:
  wheat x2 = cows within 16; potato x1 = pigs within 8. Groups take turns, one call per 30 s.

- **Head block** (owner, 2026-12-12; 0.7.0): the top of the stack is a block just big enough (8 px) for frames to hang
  flat on its four sides without overhanging; frames only on the head; stacking moves the head (and frames) up.
- **Hostile mobs** (owner, 2026-12-12; 0.7.0), by what they drop, for mob farms and traps: gunpowder creeper; rotten
  flesh zombie (husk, drowned, zombie villager); arrow / bone skeleton (stray, bogged); string spider; ender pearl
  enderman; blaze rod; magma cream; phantom membrane. Animal key items win (slime ball = frog, spider eye = armadillo).
  A mob with a target ignores the lure.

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

## 7c. Frames per face (owner, 2026-12-12)

- **Each frame is its own filter**: a frame per face (both long sides, and an end while it isn't joined); several
  frames let several kinds of animal use the trough. Empty frames don't restrict.
- **Every frame is the same fitted size** (8 x 8 px), drawn by the renderer from block-entity data (no block states).
- **Fitting a frame is sneak + right-click** with an item frame; vanilla item frame entities can't hang on a trough.

## 7b. Revised again 2026-12-12 (owner): frames fit any trough

- No Filtered Breeder block: **right-click a Breeder or Nursery's long side with an item frame** to fit a frame; the
  frame filters as in 7a. Sneak with an empty hand on an empty frame to take it off.
- Troughs are **10 px wide, 16 long** so their direction is clear; they join **end to end** (owner: "the end to end is
  probably ok"). Sneak-place to stop a join.
- Opening a trough shows a **status line** (nearby / ready / resting / young per animal, or at the limit), because
  cooldowns and the cap were otherwise invisible.

## 7a. Revised 2026-12-12 (owner): one Breeder plus a Filtered Breeder (replaces the per-animal Breeders below)

- **Breeder** (standard, universal): attracts any animal it has food for. **No golden apple**: planks in a U with
  slabs along the bottom (`P P / P P / SSS`).
- **Filtered Breeder**: a Breeder **plus an item frame** (shapeless). It has a **frame built into its side** that
  takes an item to filter it: an animal's key item (table below) means that animal only; any other item means the
  animals that breed on it (carrots: pigs and rabbits). Empty frame: any animal. Right-click the frame with an item to
  put one in (it uses one, like an item frame); right-click it with an empty hand to take it out. A joined pair of
  Filtered Breeders accepts what either frame allows.
- The 25 per-animal Breeder recipes are dropped. The key table stays: it's what the frames and gates read.

## 7. Breeder kinds and animal keys (owner, 2026-12-12)

- **Universal Breeder:** golden apple in the recipe's centre; breeds any animal (with that animal's own food in the
  reservoir).
- **Animal Breeder:** the animal's **key item** in the centre; breeds only that animal. The same key goes in a gate's
  slot to let only that animal through. Each animal gets a **unique** key: its own breeding food where one is unique to
  it, otherwise something that fits the animal (owner: "wool for a sheep").
- **Nursery:** milk bucket in the centre (the bucket comes back, as with a cake).
- **Gates:** each has a slot; an empty slot means age only (adult gate / baby gate), a key item means that animal only.
- **Tamed rule:** animals that must be tamed to breed in vanilla (horse, donkey, llama, wolf, cat, nautilus) must be
  tamed for the Breeder too.

Proposed keys (to confirm):

| Animal | Key | Why |
|---|---|---|
| Cow | wheat | its food |
| Mooshroom | red mushroom | the mushrooms on its back |
| Sheep | wool (any colour) | owner's idea |
| Goat | goat horn | dropped by goats |
| Pig | potato | food only pigs eat |
| Rabbit | dandelion | its food (bees have their own key) |
| Chicken | wheat seeds | its food |
| Horse | golden carrot | its food |
| Donkey | chest | donkeys carry chests |
| Llama | hay bale | its food |
| Wolf | bone | used to tame wolves |
| Cat | cod | its food |
| Ocelot | salmon | its food |
| Camel | cactus | its food |
| Sniffer | torchflower seeds | its food |
| Turtle | seagrass | its food |
| Frog | slime ball | its food |
| Axolotl | bucket of tropical fish | its food |
| Bee | honeycomb | made by bees |
| Fox | sweet berries | its food |
| Panda | bamboo | its food |
| Strider | warped fungus | its food |
| Hoglin | crimson fungus | its food |
| Armadillo | spider eye | its food |
| Nautilus | nautilus shell | (tamed; eats fish) |

Sulfur cube (26.3): a cube mob, not an `Animal`, that breeds on slime balls; to look at later.

## 8. Open questions

- Recipes and looks of the Breeder, Nursery and the two gates.
- Whether players pass the gates (open like a fence gate?).
- Which animals: all `Animal` subclasses with a breeding item, or a list.
