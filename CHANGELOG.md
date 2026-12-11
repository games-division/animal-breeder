# Changelog

Animal Breeder for Minecraft 26.3 (Fabric). Requires Fabric Loader 0.20.1+, Fabric API and Java 25.

## 0.1.1 (2026-12-12)
- **Nursery slowed down**: each baby eats at most once every 5 seconds, and only until it's about half grown; it grows the rest of the way on its own. A calf now eats about 7 items instead of about 25.

## 0.1.0 (2026-12-12)
- **Breeder**: a trough with 27 slots of food. Grown animals within 8 blocks that are ready to breed walk to it, eat, and go into love mode. It only feeds when at least two of a kind can pair up, and stops once there are 16 of that kind in the area. Animals that must be tamed to breed (horse, donkey, llama, wolf, cat, nautilus) must be tamed.
- **Universal Breeder** (golden apple in the recipe) breeds any animal; a Breeder made with an animal's key item breeds only that animal.
- **Nursery**: a trough that feeds babies so they grow up faster (milk bucket in the recipe).
