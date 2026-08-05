package dev.daniel.saddlefreehorses;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ViltrumiteWallDestructionPayload(boolean enabled) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ViltrumiteWallDestructionPayload> TYPE = new CustomPacketPayload.Type<>(
		ResourceLocation.fromNamespaceAndPath(SaddlefreeHorses.MOD_ID, "viltrumite_wall_destruction")
	);
	public static final StreamCodec<FriendlyByteBuf, ViltrumiteWallDestructionPayload> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.BOOL,
		ViltrumiteWallDestructionPayload::enabled,
		ViltrumiteWallDestructionPayload::new
	);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
