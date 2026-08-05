package dev.daniel.saddlefreehorses;

import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DogPortalTeleport {
	public static final double SEARCH_RADIUS = 48.0D;

	private DogPortalTeleport() {
	}

	public static boolean isNetherPortalTrip(ServerLevel origin, ServerLevel destination) {
		return (origin.dimension() == Level.OVERWORLD && destination.dimension() == Level.NETHER)
			|| (origin.dimension() == Level.NETHER && destination.dimension() == Level.OVERWORLD);
	}

	public static List<Wolf> collectNearbyStandingOwnedDogs(ServerPlayer player, ServerLevel origin) {
		AABB searchBox = AABB.ofSize(player.position(), SEARCH_RADIUS * 2.0D, SEARCH_RADIUS * 2.0D, SEARCH_RADIUS * 2.0D);
		return origin.getEntities(EntityType.WOLF, searchBox, wolf -> isStandingOwnedDog(wolf, player));
	}

	public static void teleportDogsToPlayer(List<Wolf> dogs, ServerPlayer player, ServerLevel destination) {
		for (Wolf dog : dogs) {
			if (!isStandingOwnedDog(dog, player)) {
				continue;
			}

			Vec3 target = player.position();
			Entity teleportedDog = dog.teleport(new TeleportTransition(
				destination,
				target,
				Vec3.ZERO,
				dog.getYRot(),
				dog.getXRot(),
				TeleportTransition.PLACE_PORTAL_TICKET
			));

			if (teleportedDog != null) {
				teleportedDog.setPortalCooldown();
			}
		}
	}

	private static boolean isStandingOwnedDog(Wolf wolf, ServerPlayer player) {
		return wolf.isAlive()
			&& !wolf.isRemoved()
			&& wolf.isTame()
			&& wolf.isOwnedBy(player)
			&& !wolf.isInSittingPose();
	}
}
