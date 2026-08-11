package dev.daniel.saddlefreehorses.mixin;

import dev.daniel.saddlefreehorses.RideableAnimals;
import dev.daniel.saddlefreehorses.SaddlefreeMount;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camel.class)
public abstract class CamelMixin {
	@Inject(method = "tickRidden", at = @At("HEAD"))
	private void saddlefreeHorses$tickRiddenCommonMount(Player player, Vec3 input, CallbackInfo ci) {
		Camel camel = (Camel)(Object)this;
		if (RideableAnimals.canMountCommonAnimal(camel)) {
			RideableAnimals.tickRiddenCommonMount(camel, player, input);
		}
	}

	@Inject(method = "getRiddenInput", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$getRiddenInput(Player player, Vec3 input, CallbackInfoReturnable<Vec3> cir) {
		if (RideableAnimals.canMountCommonAnimal((Camel)(Object)this)) {
			cir.setReturnValue(RideableAnimals.getHorseStyleInput(player));
		}
	}

	@Inject(method = "getRiddenSpeed", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$getRiddenSpeed(Player player, CallbackInfoReturnable<Float> cir) {
		if (RideableAnimals.canMountCommonAnimal((Camel)(Object)this)) {
			cir.setReturnValue(RideableAnimals.applyMultiplier(RideableAnimals.COMMON_MOUNT_SPEED));
		}
	}

	@Inject(method = "canJump", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$canJump(CallbackInfoReturnable<Boolean> cir) {
		if (RideableAnimals.canMountCommonAnimal((Camel)(Object)this)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "onPlayerJump", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$onPlayerJump(int strength, CallbackInfo ci) {
		Camel camel = (Camel)(Object)this;
		if (RideableAnimals.canMountCommonAnimal(camel) && camel instanceof SaddlefreeMount saddlefreeMount) {
			saddlefreeMount.saddlefreeHorses$setPendingJumpScale(RideableAnimals.getPendingJumpScale(strength));
			ci.cancel();
		}
	}
}
