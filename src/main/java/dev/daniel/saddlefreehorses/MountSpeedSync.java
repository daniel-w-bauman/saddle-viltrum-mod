package dev.daniel.saddlefreehorses;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Keeps {@link MountSpeed} in step with the world's saved value on the server, and mirrors it to
 * every connected client.
 */
public final class MountSpeedSync {
	private MountSpeedSync() {
	}

	public static void register() {
		PayloadTypeRegistry.playS2C().register(MountSpeedPayload.TYPE, MountSpeedPayload.STREAM_CODEC);

		ServerLifecycleEvents.SERVER_STARTED.register(server -> MountSpeed.setMultiplier(MountSpeedStore.get(server).getMultiplier()));
		// Singleplayer keeps the JVM alive between worlds, so drop back to the default on shutdown.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> MountSpeed.reset());
		ServerPlayerEvents.JOIN.register(player -> sendTo(player, MountSpeed.getMultiplier()));
	}

	/**
	 * Applies a new multiplier world-wide: persists it, updates this side, and tells every client.
	 */
	public static void broadcast(MinecraftServer server, float multiplier) {
		MountSpeedStore.get(server).setMultiplier(multiplier);
		float applied = MountSpeed.clamp(multiplier);
		MountSpeed.setMultiplier(applied);

		for (ServerPlayer player : PlayerLookup.all(server)) {
			sendTo(player, applied);
		}
	}

	private static void sendTo(ServerPlayer player, float multiplier) {
		if (ServerPlayNetworking.canSend(player, MountSpeedPayload.TYPE)) {
			ServerPlayNetworking.send(player, new MountSpeedPayload(multiplier));
		}
	}
}
