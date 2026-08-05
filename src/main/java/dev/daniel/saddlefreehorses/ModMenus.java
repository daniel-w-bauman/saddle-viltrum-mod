package dev.daniel.saddlefreehorses;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
	public static final MenuType<AnimalChestMenu> ANIMAL_CHEST = new MenuType<>(AnimalChestMenu::new, FeatureFlags.VANILLA_SET);

	private ModMenus() {
	}

	public static void register() {
		Registry.register(
			BuiltInRegistries.MENU,
			ResourceLocation.fromNamespaceAndPath(SaddlefreeHorses.MOD_ID, "animal_chest"),
			ANIMAL_CHEST
		);
	}
}
