package dev.daniel.saddlefreehorses;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public class CompassLocationStore extends SavedData {
	private static final Codec<PlayerCompassData> PLAYER_DATA_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.unboundedMap(Codec.STRING, GlobalPos.CODEC).optionalFieldOf("locations", Map.of()).forGetter(PlayerCompassData::locations),
			Codec.STRING.optionalFieldOf("active").forGetter(PlayerCompassData::active),
			Codec.BOOL.optionalFieldOf("receivedStarterCompass", false).forGetter(PlayerCompassData::receivedStarterCompass)
		).apply(instance, PlayerCompassData::new));
	private static final Codec<CompassLocationStore> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.unboundedMap(UUIDUtil.STRING_CODEC, PLAYER_DATA_CODEC).optionalFieldOf("players", Map.of()).forGetter(store -> store.players)
		).apply(instance, CompassLocationStore::new));
	private static final SavedDataType<CompassLocationStore> TYPE = new SavedDataType<>(
		SaddlefreeHorses.MOD_ID + "_compass_locations",
		CompassLocationStore::new,
		CODEC,
		DataFixTypes.SAVED_DATA_COMMAND_STORAGE
	);

	private final Map<UUID, PlayerCompassData> players;

	public CompassLocationStore() {
		this(new HashMap<>());
	}

	private CompassLocationStore(Map<UUID, PlayerCompassData> players) {
		this.players = new HashMap<>(players);
	}

	public static CompassLocationStore get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	public void saveLocation(ServerPlayer player, String name, GlobalPos pos) {
		PlayerCompassData data = this.getOrCreatePlayerData(player.getUUID());
		data.locations().put(normalizeName(name), pos);
		this.setDirty();
	}

	public boolean deleteLocation(ServerPlayer player, String name) {
		String normalizedName = normalizeName(name);
		PlayerCompassData data = this.getOrCreatePlayerData(player.getUUID());
		if (data.locations().remove(normalizedName) == null) {
			return false;
		}

		if (data.active().filter(normalizedName::equals).isPresent()) {
			data.setActive(Optional.empty());
		}

		this.setDirty();
		return true;
	}

	public boolean setActiveLocation(ServerPlayer player, String name) {
		String normalizedName = normalizeName(name);
		PlayerCompassData data = this.getOrCreatePlayerData(player.getUUID());
		if (!data.locations().containsKey(normalizedName)) {
			return false;
		}

		data.setActive(Optional.of(normalizedName));
		this.setDirty();
		return true;
	}

	public Optional<GlobalPos> getLocation(ServerPlayer player, String name) {
		return Optional.ofNullable(this.getOrCreatePlayerData(player.getUUID()).locations().get(normalizeName(name)));
	}

	public Optional<GlobalPos> getActiveLocation(ServerPlayer player) {
		PlayerCompassData data = this.getOrCreatePlayerData(player.getUUID());
		return data.active().map(data.locations()::get);
	}

	public Map<String, GlobalPos> getLocations(ServerPlayer player) {
		return Map.copyOf(this.getOrCreatePlayerData(player.getUUID()).locations());
	}

	public Optional<String> getActiveName(ServerPlayer player) {
		return this.getOrCreatePlayerData(player.getUUID()).active();
	}

	public boolean markStarterCompassReceived(ServerPlayer player) {
		PlayerCompassData data = this.getOrCreatePlayerData(player.getUUID());
		if (data.receivedStarterCompass()) {
			return false;
		}

		data.setReceivedStarterCompass(true);
		this.setDirty();
		return true;
	}

	public static String normalizeName(String name) {
		return name.toLowerCase();
	}

	private PlayerCompassData getOrCreatePlayerData(UUID playerId) {
		return this.players.computeIfAbsent(playerId, uuid -> new PlayerCompassData(new HashMap<>(), Optional.empty(), false));
	}

	private static final class PlayerCompassData {
		private final Map<String, GlobalPos> locations;
		private Optional<String> active;
		private boolean receivedStarterCompass;

		private PlayerCompassData(Map<String, GlobalPos> locations, Optional<String> active, boolean receivedStarterCompass) {
			this.locations = new HashMap<>(locations);
			this.active = active;
			this.receivedStarterCompass = receivedStarterCompass;
		}

		private Map<String, GlobalPos> locations() {
			return this.locations;
		}

		private Optional<String> active() {
			return this.active;
		}

		private boolean receivedStarterCompass() {
			return this.receivedStarterCompass;
		}

		private void setActive(Optional<String> active) {
			this.active = active;
		}

		private void setReceivedStarterCompass(boolean receivedStarterCompass) {
			this.receivedStarterCompass = receivedStarterCompass;
		}
	}
}
