package dev.daniel.saddlefreehorses;

import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.LodestoneTracker;

public final class CompassTargeting {
	private static final String MANAGED_TAG = SaddlefreeHorses.MOD_ID + "_managed_compass";

	private CompassTargeting() {
	}

	public static void updateCompass(ItemStack stack, ServerPlayer player) {
		if (!stack.is(Items.COMPASS)) {
			return;
		}

		Optional<GlobalPos> activeLocation = CompassLocationStore.get(player.level().getServer()).getActiveLocation(player);
		if (activeLocation.isPresent()) {
			stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(activeLocation, false));
			markManaged(stack);
			return;
		}

		if (isManaged(stack)) {
			stack.remove(DataComponents.LODESTONE_TRACKER);
			unmarkManaged(stack);
		}
	}

	private static boolean isManaged(ItemStack stack) {
		CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
		return customData != null && customData.copyTag().getBooleanOr(MANAGED_TAG, false);
	}

	private static void markManaged(ItemStack stack) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(MANAGED_TAG, true));
	}

	private static void unmarkManaged(ItemStack stack) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(MANAGED_TAG));
	}
}
