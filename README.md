# Mob Breeder

Automatic animal farming that still feels like Minecraft. Fill a trough and the animals around it come over, eat and breed. Raise the young in a nursery, and sort everyone with one-way gates that only let the right animals through.

Minecraft 26.4 (26.3 on the mc-26.3 branch) · Fabric · requires Fabric API · install on the server **and** every client.

---

## The blocks

| Block | What it does | Recipe |
|---|---|---|
| **Breeding Trough** | Grown animals within 8 blocks that are ready to breed walk over, eat and fall in love. | Two planks with a gap between them, over a row of wooden slabs (like a boat). |
| **Nursery Trough** | Young animals within 8 blocks eat and grow up faster, and are kept close by until they're grown. | The Breeding Trough shape with a **milk bucket** in the gap (you get the bucket back). |
| **Aquatic Breeding Trough** | The same, built for underwater animals (prismarine, lattice top). | Prismarine shard, **kelp or a sea pickle**, prismarine shard, over a row of prismarine slabs. |
| **Aquatic Nursery Trough** | The nursery, for underwater young. | Prismarine shard, **milk bucket**, prismarine shard, over a row of prismarine slabs. |
| **Adult Gate** | A farm gate that only grown animals can pass, one way only. | Two fence gates stacked between sticks, like a fence gate's own recipe, make **two**. |
| **Baby Gate** | A flap in a run that only young animals can push through, one way only. | A fence gate between two sticks, under a bar of three sticks: posts, bar and flap. |

All recipes appear in the recipe book once you have one of their ingredients. Pictures of each recipe are in [Recipes](#recipes) at the end.

---

## Troughs

- **27 slots of food**, like a barrel. Fill them by hand, with hoppers or with pipes (e.g. Sorting Pipes).
- **Join two troughs end to end** to make one long trough: opening either half shows both, **54 slots**. Sneak while placing to stop a join. Troughs only join their own kind.
- **Food shows in the trough** in four steps as it fills.
- **Every trough can be waterlogged**: placed underwater it keeps the water in the block, with no air pocket.
- **Open a trough to see how it's going**: for each kind of animal nearby that eats its food, how many are nearby, ready, resting and young, or that the limit is reached. It also tells you if it's empty or if nothing nearby eats its food.
- Animals walk around (and through gates that let them) to reach a trough; following a parent or wandering won't pull them away.

### Breeding Trough rules

- It feeds an animal only when it is **grown, not cooling down from breeding, and not already in love**.
- It feeds only when **two of a kind can pair up** (one already in love counts), so food isn't wasted on an animal with no partner.
- It stops breeding a kind once there are **16 of it within 8 blocks** (counting young), so a farm can't overrun the server.
- Animals that must be **tamed** to breed in vanilla (horses, donkeys, llamas, wolves, cats, nautiluses) must be tamed here too. A pet you've **told to sit** is left alone.

### Nursery Trough rules

- Each young animal eats **at most once every 5 seconds**, and only until it is **about half grown** (each feed takes 10% off the time left, as in vanilla); the rest of its growing is natural. A calf eats about 7 items.
- It keeps calling young animals within 8 blocks until they're grown, so they stay by the nursery instead of following their mother away.

---

## Frames: choosing which animals

Fit an **item frame** to a trough or a gate: **sneak + right-click** a face with an item frame. Then:

- **right-click the frame with an item** to put it in (it uses one);
- **right-click with an empty hand** to take the item back;
- **hit the frame** (left-click) to knock the item out, then the frame off;
- **sneak + right-click an empty frame** with an empty hand to take it off.

| Where | Which faces |
|---|---|
| Trough | Both long sides, and each end that isn't joined to another trough |
| Gate | Its two faces (the ones you look through); on the Baby Gate, on the flap |

**What a framed item means:**

1. An animal's **key item** (table below) means **just that animal**.
2. **Any other item** means **the animals that breed on it** (carrots: pigs and rabbits).
3. **An empty frame** doesn't restrict anything.

**Each frame is its own filter**, so several frames let several kinds through (wheat and potato: cows and pigs). On a joined trough or a pair of gates, the frames of both halves count. With no item in any frame, the block serves every animal.

---

## Animals, key items and food

| Animal | Key item (in a frame) | Food in the trough | Notes |
|---|---|---|---|
| Cow | Wheat | Wheat | |
| Mooshroom | Red Mushroom | Wheat | |
| Sheep | Any Wool | Wheat | |
| Goat | Goat Horn | Wheat | |
| Pig | Potato | Carrot, Potato, Beetroot | |
| Rabbit | Dandelion | Carrot, Golden Carrot, Dandelion | |
| Chicken | Wheat Seeds | Wheat, Melon, Pumpkin, Beetroot or Torchflower Seeds, Pitcher Pod | |
| Horse | Golden Carrot | Golden Apple, Golden Carrot | Must be tamed |
| Donkey | Chest | Golden Apple, Golden Carrot | Must be tamed |
| Llama (and trader llama) | Hay Bale | Hay Bale | Must be tamed |
| Wolf | Bone | Any meat | Must be tamed |
| Cat | Raw Cod | Raw Cod, Raw Salmon | Must be tamed |
| Ocelot | Raw Salmon | Raw Cod, Raw Salmon | |
| Camel | Cactus | Cactus | |
| Sniffer | Torchflower Seeds | Torchflower Seeds | Lays an egg instead of a baby |
| Turtle | Seagrass | Seagrass | Lays eggs on sand |
| Frog | Slime Ball | Slime Ball | Lays frogspawn in water |
| Axolotl | Bucket of Tropical Fish | Bucket of Tropical Fish | The empty water bucket goes back into the trough |
| Bee | Honeycomb | Any flower | |
| Fox | Sweet Berries | Sweet Berries, Glow Berries | |
| Panda | Bamboo | Bamboo | Vanilla pandas need bamboo growing nearby to breed |
| Strider | Warped Fungus | Warped Fungus | |
| Hoglin | Crimson Fungus | Crimson Fungus | |
| Armadillo | Spider Eye | Spider Eye | |
| Nautilus | Nautilus Shell | Fish | Must be tamed |

Every key item is unique to its animal. Where an animal has a food no other animal breeds on, that food is its key; otherwise the key is something that suits the animal (wool for sheep, a chest for donkeys).

---

## Gates

- **One way.** A gate opens the way you're facing when you place it, and animals can only cross **in that direction**. Stand in the pen the animals should leave, face out, and place it. An animal that has started across may finish.
- **Only the right animals.** The Adult Gate lets grown animals through, the Baby Gate young ones, and frames on the gate narrow it to certain kinds. **Players and every other animal are always blocked**, open or shut; chickens and rabbits can't hop it.
- **It opens for them.** The gate swings open when an animal it lets through comes near, and shuts behind it.
- **Players can open it by hand**: right-click with an empty hand to swing it open (to see its direction, or to walk through) and again to shut it. It stays open until a player shuts it; animals still follow the gate's rules while it's open.
- **Any wood.** A gate takes the timber of the fence gates it was crafted from (oak, spruce, birch, jungle, acacia, dark oak, mangrove, cherry, pale oak, bamboo, crimson, warped) and is named for it ("Spruce Adult Gate").

### Adult Gate

A one-block farm gate hung from a post, placed like a door: the side of the block you click sets which side the post is on. Place a second gate beside it, facing the same way, and it hangs from the other side so the two meet in the middle; **two side by side open together**.

### Baby Gate

A flap in a run: one block wide, two blocks of space, 1.5 blocks tall to look at. Two posts, a bar across the top and a flap hanging from it. A young animal pushes the flap up and through.

---

## Putting it together

A self-sorting farm:

1. A **breeding pen** with a **Breeding Trough** (framed to the animals you want).
2. A **Baby Gate** from the breeding pen into a **nursery pen**, facing into the nursery: newborns go through.
3. A **Nursery Trough** in the nursery: the young eat, stay close, and grow up.
4. An **Adult Gate** out of the nursery, facing out: once grown, they leave, and can't come back in.

Add **Lures** (a separate mod) to call animals from further away, for example to draw grown animals back from a field into the breeding pen.

---

## Recipes

| Result | Recipe | Picture |
|---|---|---|
| **Breeding Trough** | Two planks with a gap between them, over a row of wooden slabs: two rows, like a boat. Any wood. | ![Breeding Trough recipe](https://raw.githubusercontent.com/games-division/animal-breeder/main/docs/recipes/breeder-bd924e58.png) |
| **Nursery Trough** | The Breeding Trough with a **milk bucket** in the gap (you get the bucket back). | ![Nursery Trough recipe](https://raw.githubusercontent.com/games-division/animal-breeder/main/docs/recipes/nursery-82f2686a.png) |
| **Aquatic Breeding Trough** | Prismarine shard, **kelp or a sea pickle**, prismarine shard, over a row of prismarine slabs. | ![Aquatic Breeding Trough recipe](https://raw.githubusercontent.com/games-division/animal-breeder/main/docs/recipes/aquatic_breeder-29285a6b.png) |
| **Aquatic Nursery Trough** | The same with a **milk bucket** instead (you get the bucket back). | ![Aquatic Nursery Trough recipe](https://raw.githubusercontent.com/games-division/animal-breeder/main/docs/recipes/aquatic_nursery-2a0079f9.png) |
| **Adult Gate** ×2 | Stick, fence gate, stick on two rows (two fence gates of the same wood). Any wood; the gates take its look and name. | ![Adult Gate recipe](https://raw.githubusercontent.com/games-division/animal-breeder/main/docs/recipes/adult_gate-165dd140.png) |
| **Baby Gate** | Three sticks across the top; stick, fence gate, stick below. Any wood; the gate takes its look and name. | ![Baby Gate recipe](https://raw.githubusercontent.com/games-division/animal-breeder/main/docs/recipes/baby_gate-6cfe8b85.png) |

The pictures show oak; any wood works.

---

## Better together

**Sorting Pipes**, **Mob Breeder** and **Lures** are made to work as one farm. Each stands on its own; together they run the whole job, from the field to the storage chest.

- **Lures + Mob Breeder**: lures call animals in from up to 64 blocks away and walk them through Mob Breeder's one-way gates to the troughs, so grown animals come back from the fields to the breeding pen by themselves. Both read the same key items from their frames.
- **Sorting Pipes + Mob Breeder**: troughs are containers, so pipes keep them fed. Run a line from your farm's storage and give the exit into each trough an Allow filter of that animal's food.
- **Lures + Sorting Pipes**: put a monster's drop in a lure's frame to pull that monster into your trap, catch the loot with a hopper, and pipe it off to sorted chests.

**A farm that runs itself**: lures bring the animals in, pipes fill the troughs, the troughs breed them, and the gates sort the young from the grown.

Licence: MPL-2.0.
