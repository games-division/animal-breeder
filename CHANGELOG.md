# Changelog

Mob Breeder (was Animal Breeder) for Minecraft 26.4 and 26.3 (Fabric). Requires Fabric Loader 0.20.1+, Fabric API and Java 25.

## 0.9.6 (2026-12-13)
- **Trough recipes are two rows high, like a boat**: planks (or prismarine shards) with the gap or centre item between them, over a row of slabs. Two fewer planks or shards each.
- **New gate recipes, shaped like the gates** (no more iron ingot or milk bucket): the Adult Gate is stick, fence gate, stick on two rows (makes two); the Baby Gate is three sticks over stick, fence gate, stick (makes one).

## 0.9.5 (2026-12-12)
- **Renamed to Mob Breeder** (it may take in monsters later). Only the name changes: blocks, items, recipes and worlds are unaffected. The jar is now `mob-breeder-<version>.jar`.

## 0.9.4 (2026-12-12)
- **Icon touch-up**: the pig's head is now properly blocky.

## 0.9.3 (2026-12-12)
- **New icon**: a pig and a sheep eating at framed troughs, with love hearts above (512 px).

## 0.9.2 (2026-12-12)
- **Renamed the troughs**: Breeder is now the Breeding Trough, Nursery the Nursery Trough, and the aquatic ones the Aquatic Breeding Trough and Aquatic Nursery Trough. Only the names changed: troughs already placed keep working.

## 0.9.1 (2026-12-12)
- **Mod icon**: the Breeder trough in pixel art on a patch of grass under a blue sky, with love hearts floating above it (shows in the mod list and launchers).

## 0.9.0 (2026-12-12)
- **The Lure has moved to its own mod, Lures**, so it can be used without Animal Breeder (and for monsters). The two work together: install both to draw animals through the gates to the troughs. Lures placed with Animal Breeder 0.6 to 0.8 are removed; place them again from the Lures mod.

## 0.8.0 (2026-12-12)
- **Gates in any wood**: Adult and Baby Gates are made from any fence gate (oak, spruce, birch, jungle, acacia, dark oak, mangrove, cherry, pale oak, bamboo, crimson, warped) and take its timber, named to match ("Spruce Adult Gate"). Each wood has its own recipe in the recipe book, unlocked by holding that fence gate.
- **The Baby Gate is now a flap in a run**: one block wide, two blocks of space but 1.5 blocks to look at: two posts, a bar across their tops and a flap hanging from it. A young animal it lets through pushes the flap up and out of the way, one way only. Frames go on the flap. (The Adult Gate keeps its hinged, pairing design.) Baby Gates placed before 0.8.0 need placing again.
- **Empty frames amplify lures**: every empty frame on a lure adds its 8 blocks to each item group, so wheat plus three empty frames calls cows from 32 blocks.

## 0.7.3 (2026-12-12)
- **Hitting a frame knocks the frame, not the block**: left-clicking a frame on a trough, gate or lure takes its item out (then the frame on the next hit), like a vanilla item frame, instead of breaking the whole block. Nothing drops in creative.
- **Redstone boost for lures**: a lit redstone torch on top of a lure's head doubles the reach of every frame (16 blocks each, up to 64). Power the block under the torch to put it out and switch the boost off.

## 0.7.2 (2026-12-12)
- **No sneaking needed on lures**: click a lure with a lure post to stack it (the click used to be taken by the status message), and right-click the head with an item frame to fit a frame. Sneaking still works too.

## 0.7.1 (2026-12-12)
- **A mob that reaches a lure is let go** at once and can wander off. It can be called again later like any other, but since the lure always calls the furthest, it won't be picked while others further away are in range.

## 0.7.0 (2026-12-12)
- **Lure head**: the top of a lure is now a small block just wide enough for a frame to hang flat on each side; frames go only on the head. Stack another post on top and the head moves up, taking its frames with it. (Replaces 0.6.2's collar and cap.)
- **Lures call hostile mobs too**, by what they drop: gunpowder (creepers), rotten flesh (zombies, husks, drowned, zombie villagers), arrows or bones (skeletons, strays, bogged), string (spiders, cave spiders), ender pearls (endermen), blaze rods (blazes), magma cream (magma cubes), phantom membranes (phantoms). A mob that has a target (a player it's after) ignores the lure. They can't pass Animal Breeder gates.

## 0.6.2 (2026-12-12)
- **Lure frames hang properly**: every lure block now has a wide collar near its top (the top block a bigger cap), and its frames hang beneath it, standing out from the post, so frames on neighbouring sides no longer overlap.

## 0.6.1 (2026-12-12)
- **Lures stack and take frames**: a Lure is now a post that stacks like a fence post, with a cap on the top block. One block high it calls young animals; two high it calls grown ones. Sneak + right-click with an item frame to fit a frame on any side of any lure block, and put an item in it: each frame picks which animals to call and adds 8 blocks of reach in every direction (a chunk across), up to 32 blocks with four frames of the same item. Wheat in two frames calls cows from 16 blocks; a potato in another frame also calls pigs from 8. Different kinds take turns, one call every 30 seconds. Right-click a lure with an empty hand to see what it calls and how far. Recipe: a lead and two wooden fences make two lure posts. (The tray from 0.6.0 is gone; put items in frames instead.)

## 0.6.0 (2026-12-12)
- **Lure**: a post with a tray (lead + wooden fence + item frame). Put an item on the tray (right-click) to choose what it calls: an animal's key item, or any item for the animals that eat it. Every 30 seconds it calls one of them, the furthest within 32 blocks, to walk to it, through gates that let it pass; so animals can be drawn back from other paddocks. An animal that can't get there (a gate that won't let it through) is given up on for 5 minutes and the next furthest is called. Animals on leads, ridden or told to sit are left alone. Right-clicking with an empty hand takes the item back and shows what it's doing.

## 0.5.3 (2026-12-12)
- **Gates are easier to click and break**: a shut gate's outline is now as thick as a vanilla fence gate's across its whole width (it was a thin strip), and an open gate's covers its post and the swung panel (it was only the post).

## 0.5.2 (2026-12-12)
- **Players can open and shut gates**: right-click a gate with an empty hand to swing it open (both of a pair) and walk through; right-click again to shut it. A gate a player opens stays open until a player shuts it. Animals still only pass as the gate allows (age, frames, one way), even while it's held open. Clicking a frame still works the frame.

## 0.5.1 (2026-12-12)
- **Gates are placed like doors and work one way**: a gate opens the way you face when you place it, and its hinge post goes on the side of the block you click. Animals only cross the way it opens, so grown animals can't wander back through an Adult Gate and young ones can't go back through a Baby Gate. Place one beside a gate facing the same way and it takes the other hinge so the two meet in the middle; two side by side like that open together. A single gate works on its own.

## 0.5.0 (2026-12-12)
- **Gates are single blocks that pair up**: an Adult or Baby Gate is one block and works on its own as a one-wide gate. Place a second matching gate beside it, facing the same way, and the two join into the double farm gate (like chests); sneak to place one without joining. Breaking one half leaves the other as a single gate. A recipe now makes two gates. Gates placed before 0.5.0 come back as single gates.

## 0.4.1 (2026-12-12)
- **Fixed the gates having no model** (no icon in the inventory, the missing-texture block in the world): their model files were malformed.
- **Troughs are placed across your view**, so you see a new trough's long side rather than its end. Placing one against the end of another still continues that trough.

## 0.4.0 (2026-12-12)
- **Aquatic Breeder and Aquatic Nursery**: prismarine troughs with a dark prismarine lattice over the top, made for underwater animals (axolotls, nautiluses, and turtles and frogs at the water's edge). Recipes: prismarine shards in a U over prismarine slabs, with a sea pickle or kelp (Aquatic Breeder) or a milk bucket (Aquatic Nursery) in the centre. Mined with a pickaxe.
- **Every trough can be waterlogged**: placed in water it keeps the water in its block, so there's no air pocket. Tested: axolotls and nautiluses bred at an Aquatic Breeder on the bottom of a pool.
- An axolotl's empty water bucket now goes into a free slot of the trough instead of floating away.

## 0.3.1 (2026-12-12)
- **Tamed pets breed at a trough** (wolves, cats): a pet whose owner is away holds still in vanilla, so it never came to the trough or walked to its partner. A trough now calls tamed pets too, and pairs two in love near it. A pet you've told to sit is left alone.
- Tested every breedable animal with a Breeder: cow, mooshroom, sheep, goat, pig, rabbit, chicken, horse, donkey, llama, wolf, cat, ocelot, camel, axolotl, bee, fox, strider and armadillo all bred.

## 0.3.0 (2026-12-12)
- **Adult Gate and Baby Gate**: double farm gates, two blocks wide, each half hung on its own post. A gate swings open only for the animals it lets through (grown ones, or young ones) and shuts behind them; players and every other animal are blocked even while it's open. Fences join its posts. Frames fit on its faces (sneak + right-click with an item frame) to let only certain animals through, as on troughs. Recipes: two fence gates and an iron ingot (Adult Gate); the same plus a milk bucket (Baby Gate).
- **Animals walk to troughs reliably**: a trough now gives the animals it wants a proper "go to the trough" behaviour, stronger than wandering or following a parent, so they take routes through gates and aren't pulled away. Young animals a Nursery is calling no longer follow their mother back out.
- **The Nursery keeps young animals by it until they're grown** (it still feeds them only to about half grown), so a Nursery behind a Baby Gate holds them until an Adult Gate lets them out.

## 0.2.4 (2026-12-12)
- **Room for end frames**: a trough's closed ends now stop 1 pixel short of the block edge, so a frame on an end stands off the end wall like the side frames instead of cutting into the sides. Joined ends still run to the edge, so a pair meets with no gap.

## 0.2.3 (2026-12-12)
- **One frame per face, each its own filter**: sneak + right-click a trough's side or end with an item frame to fit a frame on that face (ends only while not joined). Each frame filters on its own, so several frames let several kinds of animal feed (wheat and carrots: cows, pigs and rabbits). An empty frame doesn't restrict anything. Every frame is the same fitted size, on sides and ends alike. Right-click a frame with an item to fill it, with an empty hand to take the item out; sneak with an empty hand on an empty frame to take it off. Vanilla item frames can no longer be hung on a trough. Joining a framed end to another trough drops that end's frame.

## 0.2.2 (2026-12-12)
- **Troughs show how full they are**: feed fills the inside of a trough in four steps (a few items, a quarter, half, nearly full), like a composter. Its own mixed-grain texture, so it can't be mistaken for compost. A joined pair shows the fill of both halves together.

## 0.2.1 (2026-12-12)
- **Frames fit any trough**: the Filtered Breeder is gone. Right-click a long side of a Breeder or Nursery with an item frame to fit a frame; right-click the frame with an item to filter, with an empty hand to take the item out, and sneak with an empty hand on an empty frame to take the frame off. Breaking a framed trough drops the frame and its item.
- **Narrower troughs** (10 pixels wide, 16 long), so it's easy to see which way one runs. Troughs still join end to end; sneak to place one without joining.
- **Feeding status**: opening a trough says how feeding is going for each kind of animal nearby that eats its food (how many are nearby, ready, resting and young, or that the limit of 16 is reached), or that it's empty or no animal nearby eats its food.

## 0.2.0 (2026-12-12)
- **One Breeder for every animal**: the Breeder feeds any animal it has food for, and its recipe no longer needs a golden apple (planks in a U with slabs along the bottom).
- **Filtered Breeder** (a Breeder plus an item frame): it has a frame built into both long sides. Right-click a frame with an item to put one in, and with an empty hand to take it out. An animal's key item (wheat for cows, wool for sheep...) means that animal only; any other item means the animals that breed on it (carrots: pigs and rabbits). An empty frame feeds any animal. A joined pair feeds what either frame allows. Breaking it drops the frame's item.
- The per-animal Breeders and their recipes are gone (the Filtered Breeder replaces them). Old ones from 0.1.x work as plain Breeders.

## 0.1.3 (2026-12-12)
- **Joined troughs share one inventory**, like a double chest: troughs now join in pairs, and opening either half shows both (54 slots). The pair feeds as one trough, using food from either half. A trough that is already joined takes no third; Breeders only join Breeders for the same animal. Hoppers and pipes still fill each half.

## 0.1.2 (2026-12-12)
- **Troughs join**: troughs of the same kind placed end to end join into one longer trough (the end walls between them go). Placing one against the end of another continues it in the same direction, like a second chest. Breeders and Nurseries don't join each other. Each piece keeps its own 27 slots.
- **Animals can't climb over a trough**: it blocks like a fence (1.5 blocks high), so it can sit in a fence line without animals escaping over it.
- **Animal sign**: a Breeder made for one animal shows its key item on both long sides (wheat on a Cow Breeder, wool on a Sheep Breeder). The Universal Breeder has none.

## 0.1.1 (2026-12-12)
- **Nursery slowed down**: each baby eats at most once every 5 seconds, and only until it's about half grown; it grows the rest of the way on its own. A calf now eats about 7 items instead of about 25.

## 0.1.0 (2026-12-12)
- **Breeder**: a trough with 27 slots of food. Grown animals within 8 blocks that are ready to breed walk to it, eat, and go into love mode. It only feeds when at least two of a kind can pair up, and stops once there are 16 of that kind in the area. Animals that must be tamed to breed (horse, donkey, llama, wolf, cat, nautilus) must be tamed.
- **Universal Breeder** (golden apple in the recipe) breeds any animal; a Breeder made with an animal's key item breeds only that animal.
- **Nursery**: a trough that feeds babies so they grow up faster (milk bucket in the recipe).
