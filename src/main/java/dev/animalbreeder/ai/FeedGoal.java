// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.ai;

import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;

/**
 * "Walk to the trough that wants me": added to goal-driven animals at the same priority as following someone holding
 * food (3), so it beats following a parent (4) and wandering (5) but not panicking or breeding. A feeder sets the
 * target ({@link #want}) about once a second while it would feed the animal; the target lapses if it stops.
 * (Brain-driven animals, like goats, are steered by a walk target instead.) Lures also call some hostile mobs, at
 * {@link #MONSTER_PRIORITY}; a mob with a target ignores the call.
 */
public final class FeedGoal extends Goal {
	public static final int PRIORITY = 3;
	/**
	 * Tamed pets (wolves, cats...) whose owner isn't near hold still through vanilla's sit goal (priority 2), so for them
	 * the goal runs at 1. A pet ordered to sit is never called (see FeederBlockEntity.readyToBreed).
	 */
	public static final int PET_PRIORITY = 1;
	/** Hostile mobs called by a Lure: above wandering (zombies 7, skeletons 5), below attacking a player they see. */
	public static final int MONSTER_PRIORITY = 4;

	private record Want(BlockPos pos, long until) {}

	private static final Map<Mob, Want> WANTS = new WeakHashMap<>();

	/** A feeder at {@code pos} wants this animal for the next {@code ticks} ticks. */
	public static void want(Mob a, BlockPos pos, int ticks) {
		WANTS.put(a, new Want(pos.immutable(), a.level().getGameTime() + ticks));
	}

	/** Stop calling this mob (it may go where it likes). */
	public static void release(Mob a) {
		WANTS.remove(a);
		if (a.getBrain().checkMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET,
				net.minecraft.world.entity.ai.memory.MemoryStatus.REGISTERED)) {
			a.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
		}
		a.getNavigation().stop();
	}

	/** Is a feeder calling this animal right now? */
	public static boolean isWanted(Mob a) {
		Want w = WANTS.get(a);
		return w != null && a.level().getGameTime() <= w.until;
	}

	private final Mob animal;
	private BlockPos target;
	private int repath;

	public FeedGoal(Mob animal) {
		this.animal = animal;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	private BlockPos wanted() {
		if (animal instanceof net.minecraft.world.entity.TamableAnimal t && t.isOrderedToSit()) {
			return null;
		}
		if (animal.getTarget() != null) {
			return null; // a monster after a player (or anything) goes after it, lure or not
		}
		Want w = WANTS.get(animal);
		if (w == null || animal.level().getGameTime() > w.until) {
			return null;
		}
		return w.pos.distSqr(animal.blockPosition()) > 2 ? w.pos : null; // close enough: the feeder does the rest
	}

	@Override
	public boolean canUse() {
		target = wanted();
		return target != null;
	}

	@Override
	public boolean canContinueToUse() {
		BlockPos w = wanted();
		if (w != null) {
			target = w;
		}
		return w != null;
	}

	@Override
	public void start() {
		repath = 0;
	}

	@Override
	public void stop() {
		animal.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (--repath <= 0) {
			repath = 10;
			Path path = animal.getNavigation().createPath(target, 1);
			if (path != null) {
				animal.getNavigation().moveTo(path, 1.0);
			}
		}
	}
}
