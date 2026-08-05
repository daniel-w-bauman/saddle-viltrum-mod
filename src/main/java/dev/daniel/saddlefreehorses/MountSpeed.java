package dev.daniel.saddlefreehorses;

import net.minecraft.util.Mth;

/**
 * Holds the active mount speed/jump multiplier for this side of the game.
 * <p>
 * Ridden mounts are simulated on the controlling player's client, so both the server and every
 * connected client need the same value or the rider rubber-bands. The server is authoritative
 * (see {@link MountSpeedStore}) and pushes changes to clients via {@link MountSpeedSync}.
 */
public final class MountSpeed {
	public static final float DEFAULT_MULTIPLIER = 1.0F;
	public static final float MIN_MULTIPLIER = 0.1F;
	public static final float MAX_MULTIPLIER = 10.0F;

	private static volatile float multiplier = DEFAULT_MULTIPLIER;

	private MountSpeed() {
	}

	public static float getMultiplier() {
		return multiplier;
	}

	public static void setMultiplier(float value) {
		multiplier = clamp(value);
	}

	public static void reset() {
		multiplier = DEFAULT_MULTIPLIER;
	}

	public static float clamp(float value) {
		return Mth.clamp(value, MIN_MULTIPLIER, MAX_MULTIPLIER);
	}
}
