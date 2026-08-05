package dev.daniel.saddlefreehorses;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client sync of the active mount speed multiplier.
 */
public record MountSpeedPayload(float multiplier) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<MountSpeedPayload> TYPE = new CustomPacketPayload.Type<>(
		ResourceLocation.fromNamespaceAndPath(SaddlefreeHorses.MOD_ID, "mount_speed")
	);
	public static final StreamCodec<FriendlyByteBuf, MountSpeedPayload> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.FLOAT,
		MountSpeedPayload::multiplier,
		MountSpeedPayload::new
	);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
