package dev.daniel.saddlefreehorses.mixin;

import dev.daniel.saddlefreehorses.MountSpeed;
import net.minecraft.world.entity.vehicle.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Scales the per-tick paddle/thrust a boat adds to its velocity by the {@code /setspeed} multiplier,
 * so boats respond to the same world speed setting as ridden mounts. Terminal boat speed scales
 * roughly linearly with this acceleration. The multiplier is synced to every client
 * ({@link dev.daniel.saddlefreehorses.MountSpeedSync}), and boats are simulated on the controlling
 * rider's client, so both sides agree and the boat doesn't rubber-band.
 */
@Mixin(AbstractBoat.class)
public abstract class AbstractBoatMixin {
	@ModifyArgs(
		method = "controlBoat",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;")
	)
	private void saddlefreeHorses$scaleBoatThrust(Args args) {
		float multiplier = MountSpeed.getMultiplier();
		if (multiplier == 1.0F) {
			return;
		}

		args.set(0, (double) args.get(0) * multiplier);
		args.set(2, (double) args.get(2) * multiplier);
	}
}
