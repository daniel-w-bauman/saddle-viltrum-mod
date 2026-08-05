package dev.daniel.saddlefreehorses;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CompassStarterItems {
	private CompassStarterItems() {
	}

	public static void register() {
		ServerPlayerEvents.JOIN.register(player -> {
			if (CompassLocationStore.get(player.level().getServer()).markStarterCompassReceived(player)) {
				giveCompass(player);
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (!alive) {
				giveCompass(newPlayer);
			}
		});
	}

	private static void giveCompass(ServerPlayer player) {
		ItemStack compass = new ItemStack(Items.COMPASS);
		if (!player.getInventory().add(compass)) {
			player.drop(compass, false);
		}
	}
}
