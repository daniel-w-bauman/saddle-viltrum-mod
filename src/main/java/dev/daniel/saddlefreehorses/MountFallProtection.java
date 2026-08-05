package dev.daniel.saddlefreehorses;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;

/**
 * Cancels fall damage for a supported mount carrying a player, and for the rider it is carrying.
 * <p>
 * Handled as a damage event rather than a {@code causeFallDamage} mixin because both
 * {@code AbstractHorse} and {@code Player} override that method, so a single injection point does
 * not exist. Dismounting mid-air is deliberately not protected.
 */
public final class MountFallProtection {
	private MountFallProtection() {
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (!source.is(DamageTypeTags.IS_FALL)) {
				return true;
			}

			return !isProtected(entity);
		});
	}

	private static boolean isProtected(LivingEntity entity) {
		if (RideableAnimals.isPlayerRiddenMount(entity)) {
			return true;
		}

		return entity.getVehicle() != null && RideableAnimals.isPlayerRiddenMount(entity.getVehicle());
	}
}
