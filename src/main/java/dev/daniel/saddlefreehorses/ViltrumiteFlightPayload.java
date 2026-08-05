package dev.daniel.saddlefreehorses;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ViltrumiteFlightPayload(
	boolean sprintHeld,
	boolean thrusting,
	double eyeX,
	double eyeY,
	double eyeZ,
	double lookX,
	double lookY,
	double lookZ,
	boolean hasTarget,
	long targetPos
) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ViltrumiteFlightPayload> TYPE = new CustomPacketPayload.Type<>(
		ResourceLocation.fromNamespaceAndPath(SaddlefreeHorses.MOD_ID, "viltrumite_flight")
	);
	public static final StreamCodec<FriendlyByteBuf, ViltrumiteFlightPayload> STREAM_CODEC = StreamCodec.of(
		(buffer, payload) -> {
			buffer.writeBoolean(payload.sprintHeld());
			buffer.writeBoolean(payload.thrusting());
			buffer.writeDouble(payload.eyeX());
			buffer.writeDouble(payload.eyeY());
			buffer.writeDouble(payload.eyeZ());
			buffer.writeDouble(payload.lookX());
			buffer.writeDouble(payload.lookY());
			buffer.writeDouble(payload.lookZ());
			buffer.writeBoolean(payload.hasTarget());
			buffer.writeLong(payload.targetPos());
		},
		buffer -> new ViltrumiteFlightPayload(
			buffer.readBoolean(),
			buffer.readBoolean(),
			buffer.readDouble(),
			buffer.readDouble(),
			buffer.readDouble(),
			buffer.readDouble(),
			buffer.readDouble(),
			buffer.readDouble(),
			buffer.readBoolean(),
			buffer.readLong()
		)
	);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
