package dev.daniel.saddlefreehorses;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;

/**
 * Makes tamed wolves (dogs) immune to death from ordinary damage.
 * <p>
 * Cancels damage outright via {@link ServerLivingEntityEvents#ALLOW_DAMAGE}, so protected dogs show
 * no hurt animation, knockback, or health loss at all. Damage sources tagged
 * {@link DamageTypeTags#BYPASSES_INVULNERABILITY} (the {@code /kill} command and the void) are
 * deliberately left alone so a dog can still be removed on purpose. Wild wolves are unaffected.
 */
public final class DogInvincibility {
	private DogInvincibility() {
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (!isProtectedDog(entity)) {
				return true;
			}

			// /kill and the void bypass invulnerability; let those through, block everything else.
			return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
		});
	}

	private static boolean isProtectedDog(LivingEntity entity) {
		return entity instanceof Wolf wolf && wolf.isTame();
	}
}
