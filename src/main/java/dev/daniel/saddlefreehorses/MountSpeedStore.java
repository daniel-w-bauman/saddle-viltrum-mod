package dev.daniel.saddlefreehorses;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Persists the world-wide mount speed multiplier set with {@code /setspeed}.
 */
public class MountSpeedStore extends SavedData {
	private static final Codec<MountSpeedStore> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.FLOAT.optionalFieldOf("multiplier", MountSpeed.DEFAULT_MULTIPLIER).forGetter(store -> store.multiplier)
		).apply(instance, MountSpeedStore::new));
	private static final SavedDataType<MountSpeedStore> TYPE = new SavedDataType<>(
		SaddlefreeHorses.MOD_ID + "_mount_speed",
		MountSpeedStore::new,
		CODEC,
		DataFixTypes.SAVED_DATA_COMMAND_STORAGE
	);

	private float multiplier;

	public MountSpeedStore() {
		this(MountSpeed.DEFAULT_MULTIPLIER);
	}

	private MountSpeedStore(float multiplier) {
		this.multiplier = MountSpeed.clamp(multiplier);
	}

	public static MountSpeedStore get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	public float getMultiplier() {
		return this.multiplier;
	}

	public void setMultiplier(float value) {
		this.multiplier = MountSpeed.clamp(value);
		this.setDirty();
	}
}
