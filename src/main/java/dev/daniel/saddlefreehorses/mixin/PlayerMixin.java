package dev.daniel.saddlefreehorses.mixin;

import dev.daniel.saddlefreehorses.ViltrumiteMode;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$viltrumiteAttack(Entity target, CallbackInfo ci) {
		if ((Player)(Object)this instanceof ServerPlayer player && ViltrumiteMode.trySuperAttack(player, target)) {
			ci.cancel();
		}
	}

	@Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$getViltrumiteDestroySpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
		if ((Player)(Object)this instanceof ServerPlayer player && ViltrumiteMode.canSuperBreak(player, state)) {
			cir.setReturnValue(1000.0F);
		}
	}

	@Inject(method = "hasCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$hasViltrumiteToolForDrops(BlockState state, CallbackInfoReturnable<Boolean> cir) {
		if ((Player)(Object)this instanceof ServerPlayer player && ViltrumiteMode.canSuperBreak(player, state)) {
			cir.setReturnValue(true);
		}
	}
}
