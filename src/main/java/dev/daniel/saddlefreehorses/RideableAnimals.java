package dev.daniel.saddlefreehorses;

import java.util.Set;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class RideableAnimals {
	public static final float COMMON_MOUNT_SPEED = 0.18F;
	public static final float COMMON_MOUNT_JUMP_STRENGTH = 0.49F;
	private static final Set<EntityType<?>> COMMON_MOUNT_TYPES = Set.of(
		EntityType.PIG,
		EntityType.COW,
		EntityType.MOOSHROOM,
		EntityType.SHEEP,
		EntityType.GOAT,
		EntityType.CAMEL,
		EntityType.LLAMA,
		EntityType.TRADER_LLAMA,
		EntityType.PANDA,
		EntityType.POLAR_BEAR,
		EntityType.SNIFFER
	);

	private RideableAnimals() {
	}

	public static boolean canControlHorseWithoutSaddle(AbstractHorse horse) {
		EntityType<?> type = horse.getType();
		if (type == EntityType.CAMEL || type == EntityType.LLAMA || type == EntityType.TRADER_LLAMA) {
			return horse.isAlive() && !horse.isBaby();
		}

		return horse.isTamed() && (type == EntityType.HORSE || type == EntityType.DONKEY || type == EntityType.MULE);
	}

	public static boolean usesCommonMountStats(Entity entity) {
		return COMMON_MOUNT_TYPES.contains(entity.getType());
	}

	public static boolean canMountCommonAnimal(Entity entity) {
		return entity instanceof Animal animal && usesCommonMountStats(entity) && animal.isAlive() && !animal.isBaby();
	}

	/**
	 * Any animal this mod lets a player ride, whether it uses horse or common mount stats.
	 */
	public static boolean isSupportedMount(Entity entity) {
		if (entity instanceof AbstractHorse horse) {
			return canControlHorseWithoutSaddle(horse);
		}

		return canMountCommonAnimal(entity);
	}

	public static boolean isPlayerRiddenMount(Entity entity) {
		return isSupportedMount(entity) && entity.getFirstPassenger() instanceof Player;
	}

	/**
	 * Scales a mount speed or jump value by the multiplier set with {@code /setspeed}.
	 */
	public static float applyMultiplier(float value) {
		return value * MountSpeed.getMultiplier();
	}

	public static Vec3 getHorseStyleInput(Player player) {
		float sideways = player.xxa * 0.5F;
		float forward = player.zza;
		if (forward <= 0.0F) {
			forward *= 0.25F;
		}

		return new Vec3(sideways, 0.0, forward);
	}

	public static float getPendingJumpScale(int strength) {
		if (strength >= 90) {
			return 1.0F;
		}

		return 0.4F + 0.4F * Mth.clamp(strength, 0, 90) / 90.0F;
	}

	public static void tickRiddenCommonMount(LivingEntity mount, Player player, Vec3 input) {
		mount.setYRot(player.getYRot());
		mount.setXRot(player.getXRot() * 0.5F);
		mount.yRotO = mount.getYRot();
		mount.setYBodyRot(mount.getYRot());
		mount.setYHeadRot(mount.getYRot());

		if (mount instanceof SaddlefreeMount saddlefreeMount && mount.onGround()) {
			float pendingJumpScale = saddlefreeMount.saddlefreeHorses$getPendingJumpScale();
			if (pendingJumpScale > 0.0F && !mount.isJumping()) {
				executeJump(mount, pendingJumpScale, input);
			}

			saddlefreeMount.saddlefreeHorses$setPendingJumpScale(0.0F);
		}
	}

	private static void executeJump(LivingEntity mount, float scale, Vec3 input) {
		Vec3 movement = mount.getDeltaMovement();
		mount.setDeltaMovement(movement.x, applyMultiplier(COMMON_MOUNT_JUMP_STRENGTH) * scale, movement.z);
		mount.hasImpulse = true;
		if (input.z > 0.0) {
			float sin = Mth.sin(mount.getYRot() * (float) (Math.PI / 180.0));
			float cos = Mth.cos(mount.getYRot() * (float) (Math.PI / 180.0));
			mount.setDeltaMovement(mount.getDeltaMovement().add(-0.4F * sin * scale, 0.0, 0.4F * cos * scale));
		}
	}
}
