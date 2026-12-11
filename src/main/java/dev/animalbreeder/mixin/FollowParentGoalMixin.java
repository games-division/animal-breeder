// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.mixin;

import dev.animalbreeder.ai.FeedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A young animal a trough is calling doesn't follow its parent. Vanilla's follow-parent goal claims no movement flag,
 * so it runs alongside {@link FeedGoal} and keeps steering the young one back to its mother (through a Baby Gate).
 */
@Mixin(FollowParentGoal.class)
public abstract class FollowParentGoalMixin {
	@Shadow
	@Final
	private Animal animal;

	@Inject(method = {"canUse", "canContinueToUse"}, at = @At("HEAD"), cancellable = true)
	private void animalBreeder$notWhileCalled(CallbackInfoReturnable<Boolean> cir) {
		if (FeedGoal.isWanted(animal)) {
			cir.setReturnValue(false);
		}
	}
}
