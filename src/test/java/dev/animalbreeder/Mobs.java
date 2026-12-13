// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

import java.util.UUID;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.level.Level;
import org.mockito.Answers;

/**
 * Stand-in animals for unit tests: the real class (so its vanilla food rules apply), with the state the mod reads
 * (age, love, taming, position) set by the test instead of a running world.
 */
public final class Mobs {
	private Mobs() {}

	/** An animal of this class and type with no state yet (only its food rules are real). */
	public static <T extends Animal> T of(Class<T> cls, EntityType<?> type) {
		T a = mock(cls, withSettings().defaultAnswer(Answers.CALLS_REAL_METHODS));
		doReturn(type).when(a).getType();
		doReturn(true).when(a).isAlive();
		doReturn(UUID.randomUUID()).when(a).getUUID();
		doReturn(mock(PathNavigation.class)).when(a).getNavigation();
		doNothing().when(a).setInLove(any());
		doNothing().when(a).ageUp(anyInt(), anyBoolean());
		return a;
	}

	/** A grown animal ready to breed: not cooling down, not in love, tamed (and not sitting) if it can be. */
	public static <T extends Animal> T adult(Class<T> cls, EntityType<?> type, Level level) {
		T a = of(cls, type);
		doReturn(level).when(a).level();
		doReturn(false).when(a).isBaby();
		doReturn(0).when(a).getAge();
		doReturn(false).when(a).isInLove();
		doReturn(true).when(a).canFallInLove();
		if (a instanceof TamableAnimal t) {
			doReturn(true).when(t).isTame();
			doReturn(false).when(t).isOrderedToSit();
		}
		if (a instanceof AbstractHorse h) {
			doReturn(true).when(h).isTamed();
		}
		return at(a, 0.5, 64, 0.5);
	}

	/** A newborn (vanilla babies start at age -24000). */
	public static <T extends Animal> T baby(Class<T> cls, EntityType<?> type, Level level) {
		T a = adult(cls, type, level);
		doReturn(true).when(a).isBaby();
		doReturn(-24000).when(a).getAge();
		return a;
	}

	public static <T extends Animal> T at(T a, double x, double y, double z) {
		doReturn(x).when(a).getX();
		doReturn(y).when(a).getY();
		doReturn(z).when(a).getZ();
		return a;
	}

	public static <T extends Animal> T age(T a, int age) {
		doReturn(age).when(a).getAge();
		return a;
	}

	public static <T extends Animal> T inLove(T a) {
		doReturn(true).when(a).isInLove();
		doReturn(false).when(a).canFallInLove();
		return a;
	}
}
