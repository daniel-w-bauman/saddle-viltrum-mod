package dev.daniel.saddlefreehorses.mixin;

import dev.daniel.saddlefreehorses.RideableAnimals;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobMixin {
	@Inject(method = "getControllingPassenger", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$getControllingPassenger(CallbackInfoReturnable<LivingEntity> cir) {
		Mob mob = (Mob)(Object)this;
		if (RideableAnimals.canMountCommonAnimal(mob) && mob.getFirstPassenger() instanceof Player player) {
			cir.setReturnValue(player);
		}
	}
}
