package dev.daniel.saddlefreehorses.client;

import dev.daniel.saddlefreehorses.ModMenus;
import dev.daniel.saddlefreehorses.ModEntities;
import dev.daniel.saddlefreehorses.MountSpeed;
import dev.daniel.saddlefreehorses.MountSpeedPayload;
import dev.daniel.saddlefreehorses.ViltrumiteFlightPayload;
import dev.daniel.saddlefreehorses.ViltrumiteWallDestructionPayload;
import dev.daniel.saddlefreehorses.mixin.EntityAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class SaddlefreeHorsesClient implements ClientModInitializer {
	private static final double MIN_BOOST_SPEED = 0.9D;
	private static final double MAX_BOOST_SPEED = 2.4D;
	private static final int BOOST_RAMP_TICKS = 200;
	private static final int FALL_FLYING_SHARED_FLAG = 7;
	private static final int DEBUG_LOG_INTERVAL_TICKS = 10;
	private static final double STUCK_DISTANCE_EPSILON = 0.03D;
	private static boolean lastSprintHeld;
	private static boolean lastThrusting;
	private static int localBoostTicks;
	private static int boostRefreshTicks;
	private static int localStuckTicks;
	private static Vec3 lastBoostPosition = Vec3.ZERO;
	private static boolean localWallDestructionEnabled = true;

	@Override
	public void onInitializeClient() {
		MenuScreens.register(ModMenus.ANIMAL_CHEST, AnimalChestScreen::new);
		EntityModelLayerRegistry.registerModelLayer(PrimevalTyrantModel.LAYER_LOCATION, PrimevalTyrantModel::createBodyLayer);
		EntityRendererRegistry.register(ModEntities.IRON_COLOSSUS_ABERRATION, IronColossusAberrationRenderer::new);
		EntityRendererRegistry.register(ModEntities.PRIMEVAL_TYRANT, PrimevalTyrantRenderer::new);

		// The rider's client simulates the mount, so it needs the same multiplier as the server.
		ClientPlayNetworking.registerGlobalReceiver(
			MountSpeedPayload.TYPE,
			(payload, context) -> context.client().execute(() -> MountSpeed.setMultiplier(payload.multiplier()))
		);
		ClientPlayNetworking.registerGlobalReceiver(
			ViltrumiteWallDestructionPayload.TYPE,
			(payload, context) -> context.client().execute(() -> {
				localWallDestructionEnabled = payload.enabled();
				if (!localWallDestructionEnabled && context.client().player != null) {
					context.client().player.noPhysics = false;
				}
			})
		);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) {
				return;
			}

			boolean sprintHeld = client.options.keySprint.isDown();
			boolean thrusting = sprintHeld
				&& client.options.keyUp.isDown()
				&& !client.player.isCreative()
				&& !client.player.isSpectator()
				&& (client.player.getAbilities().flying || client.player.isFallFlying());
			if (thrusting) {
				applyLocalViltrumiteBoost(client.player);
			} else if (lastThrusting || client.player.noPhysics) {
				client.player.noPhysics = false;
				if (lastThrusting) {
					((EntityAccessor)client.player).saddlefreeHorses$setSharedFlag(FALL_FLYING_SHARED_FLAG, false);
					client.player.setDeltaMovement(Vec3.ZERO);
					localBoostTicks = 0;
					localStuckTicks = 0;
					lastBoostPosition = Vec3.ZERO;
					dev.daniel.saddlefreehorses.SaddlefreeHorses.LOGGER.info(
						"[viltrumite-debug][client] boost stop pos={} delta={} noPhysics={} hCollision={} vCollision={} flying={} fallFlying={}",
						formatVec(client.player.position()),
						formatVec(client.player.getDeltaMovement()),
						client.player.noPhysics,
						client.player.horizontalCollision,
						client.player.verticalCollision,
						client.player.getAbilities().flying,
						client.player.isFallFlying()
					);
				}
			}

			if (thrusting || sprintHeld != lastSprintHeld || lastThrusting || (sprintHeld && ++boostRefreshTicks >= 10)) {
				sendViltrumiteFlightInput(sprintHeld, thrusting);
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			MountSpeed.reset();
			localWallDestructionEnabled = true;
			lastSprintHeld = false;
			lastThrusting = false;
			localBoostTicks = 0;
			boostRefreshTicks = 0;
			if (client.player != null) {
				client.player.noPhysics = false;
			}
		});
	}

	private static void sendViltrumiteFlightInput(boolean sprintHeld, boolean thrusting) {
		if (!ClientPlayNetworking.canSend(ViltrumiteFlightPayload.TYPE)) {
			return;
		}

		net.minecraft.client.player.LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
		Vec3 eye = player == null ? Vec3.ZERO : player.getEyePosition();
		Vec3 look = player == null ? Vec3.ZERO : player.getLookAngle().normalize();
		BlockPos target = getTargetBlock();
		boolean hasTarget = target != null;
		ClientPlayNetworking.send(new ViltrumiteFlightPayload(
			sprintHeld,
			thrusting,
			eye.x,
			eye.y,
			eye.z,
			look.x,
			look.y,
			look.z,
			hasTarget,
			hasTarget ? target.asLong() : 0L
		));
		lastSprintHeld = sprintHeld;
		lastThrusting = thrusting;
		boostRefreshTicks = 0;
	}

	private static BlockPos getTargetBlock() {
		HitResult hitResult = net.minecraft.client.Minecraft.getInstance().hitResult;
		if (hitResult instanceof BlockHitResult blockHitResult && hitResult.getType() == HitResult.Type.BLOCK) {
			return blockHitResult.getBlockPos();
		}

		return null;
	}

	private static void applyLocalViltrumiteBoost(net.minecraft.client.player.LocalPlayer player) {
		localBoostTicks++;
		Vec3 velocity = player.getLookAngle().normalize().scale(getBoostSpeed(localBoostTicks));
		player.noPhysics = localWallDestructionEnabled;
		((EntityAccessor)player).saddlefreeHorses$setSharedFlag(FALL_FLYING_SHARED_FLAG, true);
		player.setDeltaMovement(velocity);
		player.move(MoverType.SELF, velocity);
		player.resetFallDistance();
		logLocalBoost(player, velocity);
	}

	private static double getBoostSpeed(int boostTicks) {
		double progress = Math.min(1.0D, boostTicks / (double)BOOST_RAMP_TICKS);
		return MIN_BOOST_SPEED + (MAX_BOOST_SPEED - MIN_BOOST_SPEED) * progress;
	}

	private static void logLocalBoost(net.minecraft.client.player.LocalPlayer player, Vec3 requestedVelocity) {
		Vec3 position = player.position();
		double moved = localBoostTicks == 1 ? Double.MAX_VALUE : position.distanceTo(lastBoostPosition);
		if (moved < STUCK_DISTANCE_EPSILON) {
			localStuckTicks++;
		} else {
			localStuckTicks = 0;
		}
		lastBoostPosition = position;

		if (localBoostTicks == 1 || localBoostTicks % DEBUG_LOG_INTERVAL_TICKS == 0 || localStuckTicks >= 3) {
			BlockPos target = getTargetBlock();
			dev.daniel.saddlefreehorses.SaddlefreeHorses.LOGGER.info(
				"[viltrumite-debug][client] tick={} stuckTicks={} pos={} moved={} requested={} delta={} look={} noPhysics={} hCollision={} vCollision={} flying={} fallFlying={} target={}",
				localBoostTicks,
				localStuckTicks,
				formatVec(position),
				formatDouble(moved == Double.MAX_VALUE ? 0.0D : moved),
				formatVec(requestedVelocity),
				formatVec(player.getDeltaMovement()),
				formatVec(player.getLookAngle()),
				player.noPhysics,
				player.horizontalCollision,
				player.verticalCollision,
				player.getAbilities().flying,
				player.isFallFlying(),
				target == null ? "none" : target.toShortString()
			);
		}
	}

	private static String formatVec(Vec3 value) {
		return "(" + formatDouble(value.x) + "," + formatDouble(value.y) + "," + formatDouble(value.z) + ")";
	}

	private static String formatDouble(double value) {
		return String.format(java.util.Locale.ROOT, "%.3f", value);
	}
}
