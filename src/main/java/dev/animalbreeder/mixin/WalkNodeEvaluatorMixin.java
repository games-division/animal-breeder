// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.mixin;

import dev.animalbreeder.block.GateBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Route planning through Animal Breeder gates. The level-wide path cache rates a block the same for every mob, so a
 * gate would look like a closed fence gate to all of them. This walker belongs to one mob: rate the gate walkable for
 * a mob that may pass it, and a fence for the rest.
 */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorMixin extends NodeEvaluator {
	@Inject(method = "getPathType(Lnet/minecraft/world/level/pathfinder/PathfindingContext;III)Lnet/minecraft/world/level/pathfinder/PathType;",
			at = @At("HEAD"), cancellable = true)
	private void animalBreeder$gate(PathfindingContext ctx, int x, int y, int z, CallbackInfoReturnable<PathType> cir) {
		BlockPos pos = new BlockPos(x, y, z);
		BlockState state = ctx.getBlockState(pos);
		if (state.getBlock() instanceof GateBlock gate && this.mob != null) {
			cir.setReturnValue(gate.allows(ctx.level(), pos, this.mob) ? PathType.WALKABLE : PathType.FENCE);
		}
	}
}
