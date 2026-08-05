package dev.daniel.saddlefreehorses.mixin;

import dev.daniel.saddlefreehorses.ViltrumiteMode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
	@Shadow
	protected ServerLevel level;

	@Shadow
	protected ServerPlayer player;

	@Inject(method = "incrementDestroyProgress", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$instantViltrumiteBreak(BlockState state, BlockPos pos, int startTick, CallbackInfoReturnable<Float> cir) {
		if (ViltrumiteMode.canSuperBreak(this.player, state)) {
			cir.setReturnValue(1.0F);
		}
	}

	@Inject(method = "destroyBlock", at = @At("RETURN"))
	private void saddlefreeHorses$breakViltrumiteImpactBlocks(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue()) {
			ViltrumiteMode.breakImpactBlocks(this.player, this.level, pos);
		}
	}
}
