package dev.daniel.saddlefreehorses.mixin;

import dev.daniel.saddlefreehorses.RideableAnimals;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Pig.class)
public abstract class PigMixin {
	@Inject(method = "getControllingPassenger", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$getControllingPassenger(CallbackInfoReturnable<LivingEntity> cir) {
		Pig pig = (Pig)(Object)this;
		if (RideableAnimals.canMountCommonAnimal(pig) && pig.getFirstPassenger() instanceof Player player) {
			cir.setReturnValue(player);
		}
	}

	@Inject(method = "tickRidden", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$tickRidden(Player player, Vec3 input, CallbackInfo ci) {
		Pig pig = (Pig)(Object)this;
		if (RideableAnimals.canMountCommonAnimal(pig)) {
			RideableAnimals.tickRiddenCommonMount(pig, player, input);
			ci.cancel();
		}
	}

	@Inject(method = "getRiddenInput", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$getRiddenInput(Player player, Vec3 input, CallbackInfoReturnable<Vec3> cir) {
		if (RideableAnimals.canMountCommonAnimal((Pig)(Object)this)) {
			cir.setReturnValue(RideableAnimals.getHorseStyleInput(player));
		}
	}

	@Inject(method = "getRiddenSpeed", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$getRiddenSpeed(Player player, CallbackInfoReturnable<Float> cir) {
		if (RideableAnimals.canMountCommonAnimal((Pig)(Object)this)) {
			cir.setReturnValue(RideableAnimals.applyMultiplier(RideableAnimals.COMMON_MOUNT_SPEED));
		}
	}
}
