package dev.daniel.saddlefreehorses;

import net.fabricmc.api.ModInitializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SaddlefreeHorses implements ModInitializer {
	public static final String MOD_ID = "saddlefree_horses";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModEntities.register();
		ModMenus.register();
		CompassCommands.register();
		CompassStarterItems.register();
		MountSpeedSync.register();
		MountSpeedCommands.register();
		MountFallProtection.register();
		DogInvincibility.register();
		ViltrumiteMode.register();
		ViltrumiteCommands.register();
		LOGGER.info("Saddlefree Horses loaded.");
	}
}
