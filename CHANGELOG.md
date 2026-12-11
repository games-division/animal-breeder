# Changelog

Animal Breeder for Minecraft 26.3 (Fabric). Requires Fabric Loader 0.20.1+, Fabric API and Java 25.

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
